package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.local.CustomerEntity
import com.example.data.local.InventoryItemEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun cleanDocId(raw: String): String {
        val normalized = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
        return normalized.ifBlank { "doc_${System.currentTimeMillis()}" }
    }

    fun observeBranches(userId: String): Flow<List<CafeBranch>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/branches"
        emitAll(
            db.collection("users").document(userId).collection("branches")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CafeBranch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCloudOrders(userId: String): Flow<List<CloudOrderRecord>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/cloud_orders"
        emitAll(
            db.collection("users").document(userId).collection("cloud_orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudOrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCloudCustomers(userId: String): Flow<List<CloudCustomerProfile>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/cloud_customers"
        emitAll(
            db.collection("users").document(userId).collection("cloud_customers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudCustomerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureDefaultBranch(): Result<Unit> {
        var docPath = "users/unauthenticated/branches/main_branch"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("branches").document("main_branch")
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to "الفرع الرئيسي",
                        "city" to "طرابلس",
                        "activeFlag" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createBranch(name: String, city: String): Result<String> {
        val branchId = cleanDocId("branch_${System.currentTimeMillis()}")
        var docPath = "users/unauthenticated/branches/$branchId"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanCity = city.trim().ifBlank { "طرابلس" }.take(60)
            require(cleanName.isNotBlank()) { "اسم الفرع مطلوب" }
            val docRef = db.collection("users").document(uid).collection("branches").document(branchId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "city" to cleanCity,
                    "activeFlag" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(branchId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncOrder(
        branchId: String,
        branchName: String,
        localOrderId: Long,
        itemsSummary: String,
        totalLyd: Int,
        paymentMethod: String,
        orderType: String,
        kdsStatus: String,
        staffName: String
    ): Result<Unit> {
        val docId = cleanDocId("${branchId}_$localOrderId")
        var docPath = "users/unauthenticated/cloud_orders/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("cloud_orders").document(docId)
            docPath = docRef.path
            val safePay = if (paymentMethod in listOf("CASH", "CARD", "CREDIT", "SPLIT")) paymentMethod else "CASH"
            val safeType = if (orderType in listOf("TAKEAWAY", "DINE_IN", "DELIVERY")) orderType else "TAKEAWAY"
            val safeKds = if (kdsStatus in listOf("PENDING", "PREPARING", "READY", "SERVED")) kdsStatus else "PENDING"

            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "branchId" to branchId.take(80),
                        "branchName" to branchName.ifBlank { "الفرع الرئيسي" }.take(80),
                        "localOrderId" to localOrderId.coerceAtLeast(0L),
                        "itemsSummary" to itemsSummary.ifBlank { "طلب" }.take(500),
                        "totalLyd" to totalLyd.coerceIn(0, 1_000_000).toLong(),
                        "paymentMethod" to safePay,
                        "orderType" to safeType,
                        "kdsStatus" to safeKds,
                        "staffName" to staffName.ifBlank { "المالك" }.take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "kdsStatus" to safeKds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncInventorySnapshot(
        branchId: String,
        items: List<InventoryItemEntity>
    ): Result<Unit> {
        var docPath = "users/unauthenticated/cloud_inventory"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("cloud_inventory")
            items.forEach { item ->
                val docId = cleanDocId("${branchId}_${item.key}")
                val docRef = col.document(docId)
                docPath = docRef.path
                val snap = docRef.get().await()
                if (!snap.exists()) {
                    docRef.set(
                        mapOf(
                            "userId" to uid,
                            "branchId" to branchId.take(80),
                            "itemKey" to item.key.take(64),
                            "arabicName" to item.arabicName.take(80),
                            "currentQuantity" to item.currentQuantity.coerceIn(0.0, 10_000_000.0),
                            "unitLabel" to item.displayUnit.take(30),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.update(
                        mapOf(
                            "currentQuantity" to item.currentQuantity.coerceIn(0.0, 10_000_000.0),
                            "arabicName" to item.arabicName.take(80),
                            "unitLabel" to item.displayUnit.take(30),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncCustomer(customer: CustomerEntity): Result<Unit> {
        val docId = cleanDocId("cust_${customer.id}")
        var docPath = "users/unauthenticated/cloud_customers/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("cloud_customers").document(docId)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to customer.name.ifBlank { "عميل" }.take(80),
                        "phone" to customer.phone.take(30),
                        "debtBalanceLyd" to customer.debtBalanceLyd.coerceIn(0.0, 1_000_000.0),
                        "loyaltyPoints" to customer.loyaltyPoints.coerceAtLeast(0).toLong(),
                        "totalSpentLyd" to customer.totalSpentLyd.coerceAtLeast(0).toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to customer.name.ifBlank { "عميل" }.take(80),
                        "phone" to customer.phone.take(30),
                        "debtBalanceLyd" to customer.debtBalanceLyd.coerceIn(0.0, 1_000_000.0),
                        "loyaltyPoints" to customer.loyaltyPoints.coerceAtLeast(0).toLong(),
                        "totalSpentLyd" to customer.totalSpentLyd.coerceAtLeast(0).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
