package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.CustomerEntity
import com.example.data.local.InventoryItemEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.OrderEntity
import com.example.data.repository.ShiftSummaryStats
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.min

private const val TAG = "CafeAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class VisionDetectedItem(
    val inventoryKey: String,
    val arabicName: String,
    val detectedDescription: String,
    val quantityInBaseUnit: Double,
    val displayAmountText: String,
    val mode: String // "ADD" or "SET"
)

data class VisionScanResult(
    val sourceType: String, // "INVOICE" or "SHELF"
    val summaryArabic: String,
    val items: List<VisionDetectedItem>
)

data class VoiceOrderLine(
    val menuItemName: String,
    val quantity: Int
)

data class VoiceCommandResult(
    val action: String, // CREATE_ORDER, ADD_EXPENSE, RECORD_PAYMENT, QUERY_STATUS, UNKNOWN
    val orderLines: List<VoiceOrderLine>,
    val paymentMethod: String, // CASH or CREDIT
    val customerName: String?,
    val expenseTitle: String?,
    val expenseAmountLyd: Int,
    val paymentAmountLyd: Int,
    val spokenReplyArabic: String
)

data class AdvisorInsight(
    val hudAlertArabic: String,
    val milkHoursRemaining: String,
    val beansHoursRemaining: String,
    val wasteAnomalyAlertArabic: String,
    val dynamicPromoSuggestionArabic: String,
    val tips: List<String>
)

class CafeAiService {

    private val visionSchema = Schema.obj(
        properties = mapOf(
            "sourceType" to Schema.enumeration(
                values = listOf("INVOICE", "SHELF"),
                description = "Whether the image shows a paper invoice/receipt or physical storage shelf/items"
            ),
            "summaryArabic" to Schema.string(
                description = "Concise Arabic summary of recognized stock items or supplier invoice"
            ),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "inventoryKey" to Schema.enumeration(
                            values = listOf(
                                "coffee_beans",
                                "milk",
                                "paper_cups",
                                "ice",
                                "chocolate_syrup",
                                "condensed_milk",
                                "mojito_mix",
                                "croissant_stock"
                            )
                        ),
                        "arabicName" to Schema.string(),
                        "detectedDescription" to Schema.string(
                            description = "What was visually seen, e.g., 12 علبة حليب 1 لتر"
                        ),
                        "quantityInBaseUnit" to Schema.double(
                            description = "Quantity converted to base unit: grams for coffee_beans/ice, ml for milk/syrups, count for paper_cups/croissant_stock"
                        ),
                        "displayAmountText" to Schema.string(
                            description = "Readable Arabic quantity e.g. 12 لتر or 2 كجم"
                        ),
                        "mode" to Schema.enumeration(
                            values = listOf("ADD", "SET"),
                            description = "Use ADD for supplier invoices/deliveries and SET for physical shelf count"
                        )
                    )
                )
            )
        )
    )

    private val voiceSchema = Schema.obj(
        properties = mapOf(
            "action" to Schema.enumeration(
                values = listOf(
                    "CREATE_ORDER",
                    "ADD_EXPENSE",
                    "ADD_WITHDRAWAL",
                    "RECORD_PAYMENT",
                    "QUERY_STATUS",
                    "UNKNOWN"
                )
            ),
            "orderLines" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "menuItemName" to Schema.string(
                            description = "Exact Arabic menu item name from the provided menu list"
                        ),
                        "quantity" to Schema.integer()
                    )
                )
            ),
            "paymentMethod" to Schema.enumeration(
                values = listOf("CASH", "CREDIT")
            ),
            "customerName" to Schema.string(nullable = true),
            "expenseTitle" to Schema.string(nullable = true),
            "expenseAmountLyd" to Schema.integer(),
            "paymentAmountLyd" to Schema.integer(),
            "spokenReplyArabic" to Schema.string(
                description = "Natural, concise spoken Arabic reply confirming action or answering the question in Libyan-friendly Arabic with whole numbers and د.ل"
            )
        ),
        optionalProperties = listOf("customerName", "expenseTitle")
    )

    private val advisorSchema = Schema.obj(
        properties = mapOf(
            "hudAlertArabic" to Schema.string(
                description = "One short high-impact Arabic alert for the top HUD bar (max 75 chars)"
            ),
            "milkHoursRemaining" to Schema.string(
                description = "Estimated hours until milk runs out, e.g. 14 ساعة"
            ),
            "beansHoursRemaining" to Schema.string(
                description = "Estimated hours until coffee beans run out, e.g. 22 ساعة"
            ),
            "wasteAnomalyAlertArabic" to Schema.string(
                description = "AI Waste & Anomaly Guard insight monitoring discounts, stock loss, or drawer risk"
            ),
            "dynamicPromoSuggestionArabic" to Schema.string(
                description = "Smart dynamic pricing / Happy Hour combo suggestion for the current hour"
            ),
            "tips" to Schema.array(
                items = Schema.string(),
                description = "3 actionable Arabic business tips covering stock depletion, time-of-day upsell, and profit optimization"
            )
        )
    )

    private fun jsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryVisionModel by lazy {
        jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, visionSchema, maxTokens = 4096)
    }
    private val fallbackVisionModel by lazy {
        jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, visionSchema, maxTokens = 4096)
    }

    private val primaryVoiceModel by lazy {
        jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, voiceSchema, maxTokens = 4096)
    }
    private val fallbackVoiceModel by lazy {
        jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, voiceSchema, maxTokens = 4096)
    }

    private val primaryAdvisorModel by lazy {
        jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, advisorSchema, maxTokens = 4096)
    }
    private val fallbackAdvisorModel by lazy {
        jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, advisorSchema, maxTokens = 4096)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzeInventoryOrInvoice(
        bitmap: Bitmap,
        currentInventory: List<InventoryItemEntity>
    ): VisionScanResult {
        val scaledBitmap = scaleBitmapForAi(bitmap, maxSide = 1280)
        val stockContext = currentInventory.joinToString("\n") {
            "- key=${it.key} | name=${it.arabicName} | baseUnit=${it.unit} | current=${it.currentQuantity}"
        }
        val prompt = content {
            image(scaledBitmap)
            text(
                """
                أنت نظام الرؤية الذكية لإدارة مخزون مقهى "كافيه المستقبل" في ليبيا.
                افحص الصورة بدقة:
                1. إذا كانت فاتورة ورقية من مورد: استخرج المواد والكميات المشتراة واختر mode="ADD".
                2. إذا كانت صورة لرفوف المخزن أو علب الحليب أو أكياس البن أو الأكواب الورقية أو الكرواسون: عدّ الكميات الظاهرة واختر mode="SET" (أو ADD إذا كانت شحنة جديدة).
                حول الكميات دائماً إلى الوحدة الأساسية في النظام:
                - coffee_beans: بالجرام (1 كجم = 1000 جم)
                - milk: بالملليلتر (1 لتر = 1000 مل)
                - paper_cups: بالعدد (كوب)
                - ice: بالجرام (1 كجم = 1000 جم)
                - chocolate_syrup / condensed_milk / mojito_mix: بالملليلتر
                - croissant_stock: بالعدد (قطعة)

                المخزون الحالي في النظام:
                $stockContext
                """.trimIndent()
            )
        }

        val jsonText = runWithFallback(primaryVisionModel, fallbackVisionModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("لم يُرجع الذكاء الاصطناعي بيانات من الصورة.")
        }

        val json = JSONObject(jsonText)
        val sourceType = json.optString("sourceType", "SHELF")
        val summaryArabic = json.optString("summaryArabic", "تم فحص الصورة بنجاح")
        val itemsArr = json.optJSONArray("items")
        val items = mutableListOf<VisionDetectedItem>()
        if (itemsArr != null) {
            for (i in 0 until itemsArr.length()) {
                val obj = itemsArr.getJSONObject(i)
                items += VisionDetectedItem(
                    inventoryKey = obj.getString("inventoryKey"),
                    arabicName = obj.getString("arabicName"),
                    detectedDescription = obj.optString("detectedDescription", ""),
                    quantityInBaseUnit = obj.optDouble("quantityInBaseUnit", 0.0),
                    displayAmountText = obj.optString("displayAmountText", ""),
                    mode = obj.optString("mode", if (sourceType == "INVOICE") "ADD" else "SET")
                )
            }
        }
        return VisionScanResult(
            sourceType = sourceType,
            summaryArabic = summaryArabic,
            items = items
        )
    }

    suspend fun processVoiceCommand(
        transcript: String,
        menu: List<MenuItemEntity>,
        inventory: List<InventoryItemEntity>,
        customers: List<CustomerEntity>,
        todaySalesLyd: Int,
        todayProfitLyd: Int,
        todayExpensesLyd: Int,
        todayWithdrawalsLyd: Int,
        totalDebtLyd: Double
    ): VoiceCommandResult {
        val menuText = menu.joinToString("\n") { "- ${it.name}: ${it.priceLyd} د.ل" }
        val invText = inventory.joinToString("\n") {
            val formatted = if (it.displayDivisor > 1.0) {
                String.format("%.1f %s", it.currentQuantity / it.displayDivisor, it.displayUnit)
            } else {
                "${it.currentQuantity.toInt()} ${it.displayUnit}"
            }
            "- ${it.arabicName}: $formatted"
        }
        val custText = if (customers.isEmpty()) "لا يوجد عملاء مسجلون بعد" else {
            customers.joinToString("\n") { "- ${it.name}: رصيد آجل ${it.debtBalanceLyd.toInt()} د.ل" }
        }

        val promptText = """
            أنت المدير الصوتي الذكي لمقهى "كافيه المستقبل" في ليبيا. تفهم العربية الفصحى واللهجة الليبية بطلاقة تامة (مثل: زوز=2، تلاتة=3، على حساب/قيد على=CREDIT، كاش/خلص=CASH، قداش=كم، جنيه/دينار=د.ل، بن/قهوة=بن قهوة إسبريسو، دبل=إسبريسو دبل، سنجل=إسبريسو سنجل).
            أمر المستخدم الصوتي: "$transcript"

            قائمة المنيو المتاحة (يجب مطابقة menuItemName بدقة مع هذه الأسماء):
            $menuText

            المخزون الحالي:
            $invText

            العملاء والديون:
            $custText

            ملخص اليوم:
            - مبيعات اليوم: $todaySalesLyd د.ل
            - المصروفات التشغيلية اليوم: $todayExpensesLyd د.ل
            - المسحوبات الشخصية اليوم: $todayWithdrawalsLyd د.ل
            - صافي ربح المقهى اليوم: $todayProfitLyd د.ل
            - إجمالي الديون (الآجل): ${totalDebtLyd.toInt()} د.ل

            القواعد:
            1. إذا طلب تسجيل مشروبات/أصناف -> action="CREATE_ORDER"، املأ orderLines، وحدد paymentMethod="CREDIT" إذا ذكر اسم شخص/على حساب/آجل، وإلا "CASH".
            2. إذا طلب إضافة مصروف تشغيل للمقهى (مثل: أضف مصروف 30 دينار ثلج) -> action="ADD_EXPENSE"، املأ expenseTitle و expenseAmountLyd.
            3. إذا ذكر سحب شخصي / مسحوبات شخصية للمالك أو الشريك (مثل: سجل مسحوب شخصي 50 دينار أو سحبت 100 دينار لي) -> action="ADD_WITHDRAWAL"، املأ expenseTitle (سبب السحب) و customerName (اسم الساحب إن وُجد) و expenseAmountLyd (المبلغ).
            4. إذا ذكر تسديد دين عميل (مثل: أحمد دفع 20 دينار) -> action="RECORD_PAYMENT"، املأ customerName و paymentAmountLyd.
            5. إذا سأل عن المخزون أو الربح أو المبيعات أو المسحوبات أو الديون -> action="QUERY_STATUS" وأجب بوضوح في spokenReplyArabic مستخدماً الأرقام الدقيقة أعلاه والدينار الليبي (د.ل).
            6. اجعل spokenReplyArabic طبيعياً ومختصراً ومناسباً للنطق الصوتي بالعربية.
        """.trimIndent()

        val jsonText = runWithFallback(primaryVoiceModel, fallbackVoiceModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("لم أتمكن من فهم الأمر الصوتي.")
        }

        val json = JSONObject(jsonText)
        val linesArr = json.optJSONArray("orderLines")
        val lines = mutableListOf<VoiceOrderLine>()
        if (linesArr != null) {
            for (i in 0 until linesArr.length()) {
                val obj = linesArr.getJSONObject(i)
                val name = obj.optString("menuItemName", "").trim()
                val qty = obj.optInt("quantity", 1).coerceAtLeast(1)
                if (name.isNotEmpty()) lines += VoiceOrderLine(name, qty)
            }
        }

        val rawCustomer = if (json.isNull("customerName")) null else json.optString("customerName").takeIf { it.isNotBlank() && it != "null" }
        val rawExpenseTitle = if (json.isNull("expenseTitle")) null else json.optString("expenseTitle").takeIf { it.isNotBlank() && it != "null" }

        return VoiceCommandResult(
            action = json.optString("action", "UNKNOWN"),
            orderLines = lines,
            paymentMethod = json.optString("paymentMethod", "CASH"),
            customerName = rawCustomer,
            expenseTitle = rawExpenseTitle,
            expenseAmountLyd = json.optInt("expenseAmountLyd", 0),
            paymentAmountLyd = json.optInt("paymentAmountLyd", 0),
            spokenReplyArabic = json.optString("spokenReplyArabic", "تم تنفيذ طلبك")
        )
    }

    suspend fun generateProactiveAdvice(
        inventory: List<InventoryItemEntity>,
        todayOrders: List<OrderEntity>,
        todaySalesLyd: Int,
        todayProfitLyd: Int,
        todayExpensesLyd: Int
    ): AdvisorInsight {
        val hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val invSummary = inventory.joinToString("\n") {
            val displayVal = if (it.displayDivisor > 1.0) {
                String.format("%.1f %s", it.currentQuantity / it.displayDivisor, it.displayUnit)
            } else {
                "${it.currentQuantity.toInt()} ${it.displayUnit}"
            }
            val pct = if (it.capacityQuantity > 0) ((it.currentQuantity / it.capacityQuantity) * 100).toInt() else 100
            "- ${it.arabicName}: $displayVal ($pct%)"
        }
        val recentOrdersSummary = if (todayOrders.isEmpty()) {
            "لم تسجل طلبات اليوم بعد (بداية الوردية)"
        } else {
            todayOrders.take(10).joinToString(" | ") { "${it.summaryText} (${it.totalLyd} د.ل)" }
        }

        val prompt = """
            أنت مستشار الأعمال الذكي الاستباقي لـ "كافيه المستقبل" (العملة: د.ل، أرقام صحيحة).
            الوقت الحالي: الساعة $hourOfDay:00.
            إجمالي مبيعات اليوم: $todaySalesLyd د.ل | عدد الطلبات: ${todayOrders.size}
            المصروفات اليوم: $todayExpensesLyd د.ل | صافي الربح اليوم: $todayProfitLyd د.ل

            حالة المخزون:
            $invSummary

            أحدث الطلبات:
            $recentOrdersSummary

            قدّم تحليلاً استباقياً دقيقاً باللغة العربية:
            - تنبيه مختصر جداً للشريط العلوي (hudAlertArabic) يركز على أهم أولوية الآن (نفاد مخزون متوقع أو اقتراح بيع إضافي حسب الوقت أو تنبيه ربح).
            - تقدير الساعات المتبقية لنفاد الحليب والبن بناءً على الكمية الحالية ومعدل الاستهلاك اليومي للمقهى (مثلاً إذا كان المخزون ممتلئاً ولم يبدأ السحب بعد أو حسب وتيرة الطلبات).
            - 3 نصائح عملية محددة وقابلة للتنفيذ فوراً.
        """.trimIndent()

        val jsonText = runWithFallback(primaryAdvisorModel, fallbackAdvisorModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("تعذر تحديث نصائح المستشار الذكي.")
        }

        val json = JSONObject(jsonText)
        val tipsArr = json.optJSONArray("tips")
        val tips = mutableListOf<String>()
        if (tipsArr != null) {
            for (i in 0 until tipsArr.length()) {
                tips += tipsArr.getString(i)
            }
        }
        return AdvisorInsight(
            hudAlertArabic = json.optString("hudAlertArabic", "المقهى جاهز للتشغيل الذكي"),
            milkHoursRemaining = json.optString("milkHoursRemaining", "غير محدد"),
            beansHoursRemaining = json.optString("beansHoursRemaining", "غير محدد"),
            wasteAnomalyAlertArabic = json.optString(
                "wasteAnomalyAlertArabic",
                "حارس الهدر الذكي: لا توجد انحرافات غير طبيعية في الخصومات أو المخزون"
            ),
            dynamicPromoSuggestionArabic = json.optString(
                "dynamicPromoSuggestionArabic",
                "عرض الساعة الذهبية: خصم 1 د.ل عند طلب كابتشينو + كرواسون"
            ),
            tips = tips
        )
    }

    suspend fun generateShiftHandoverBriefing(
        stats: ShiftSummaryStats,
        actualCashLyd: Int
    ): String {
        val variance = actualCashLyd - stats.expectedDrawerCashLyd
        val varianceDesc = when {
            variance == 0 -> "مطابق تماماً (صفر عجز)"
            variance > 0 -> "فائض +$variance د.ل"
            else -> "عجز $variance د.ل"
        }
        val handoverModelPrimary by lazy {
            Firebase.ai.generativeModel(
                modelName = "gemini-4-hydrogen",
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                    maxOutputTokens = 1024
                }
            )
        }
        val handoverModelFallback by lazy {
            Firebase.ai.generativeModel(
                modelName = "gemini-3.5-flash-lite",
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                    maxOutputTokens = 1024
                }
            )
        }
        val prompt = """
            اكتب ملخص تسليم وردية تنفيذي باللغة العربية لمالك مقهى "كافيه المستقبل" في 3 أسطر واضحة فقط:
            - الموظف المسؤول: ${stats.shift.staffName}
            - عدد الطلبات: ${stats.orderCount}
            - المبيعات: نقدي ${stats.cashSalesLyd} د.ل | بطاقة ${stats.cardSalesLyd} د.ل | آجل ${stats.creditSalesLyd} د.ل
            - المصروفات: ${stats.expensesLyd} د.ل | المسحوبات الشخصية: ${stats.withdrawalsLyd} د.ل
            - النقد المتوقع بالدرج: ${stats.expectedDrawerCashLyd} د.ل | الجرد الفعلي: $actualCashLyd د.ل ($varianceDesc)
            أضف توصية سريعة للوردية القادمة ونبّه فوراً إذا كان هناك عجز في الدرج.
        """.trimIndent()

        return runWithFallback(handoverModelPrimary, handoverModelFallback) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }.ifBlank {
            "إغلاق وردية ${stats.shift.staffName}: ${stats.orderCount} طلبات، جرد الدرج $actualCashLyd د.ل ($varianceDesc)."
        }
    }

    private fun scaleBitmapForAi(bitmap: Bitmap, maxSide: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxSide && height <= maxSide) return bitmap
        val ratio = min(maxSide.toFloat() / width, maxSide.toFloat() / height)
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
