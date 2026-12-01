package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AppstolicRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa entrar com Google para acessar o Firestore.")
    }

    fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logAndRethrowIfNeeded(error, OperationType.GET, path, userId)
                }
        )
    }

    fun observePosts(userId: String): Flow<List<CommunityPost>> = flow {
        val path = "users/$userId/posts"
        emitAll(
            db.collection("users").document(userId).collection("posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CommunityPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeEntities(userId: String): Flow<List<CommunityEntity>> = flow {
        val path = "users/$userId/entities"
        emitAll(
            db.collection("users").document(userId).collection("entities")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CommunityEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeBarterItems(userId: String): Flow<List<BarterListing>> = flow {
        val path = "users/$userId/barter_items"
        emitAll(
            db.collection("users").document(userId).collection("barter_items")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        BarterListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeDreams(userId: String): Flow<List<DreamEntry>> = flow {
        val path = "users/$userId/dreams"
        emitAll(
            db.collection("users").document(userId).collection("dreams")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DreamEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeCaravans(userId: String): Flow<List<CaravanRoute>> = flow {
        val path = "users/$userId/caravans"
        emitAll(
            db.collection("users").document(userId).collection("caravans")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CaravanRoute::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeRnsMessages(userId: String): Flow<List<RnsChatMessage>> = flow {
        val path = "users/$userId/rns_messages"
        emitAll(
            db.collection("users").document(userId).collection("rns_messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        RnsChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun ensureUserAccountInitialized(
        userId: String,
        displayName: String,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Usuário autenticado divergente." }
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Irmão APP'stolic" }.take(80)
                val rnsHash = "<${uid.take(16).lowercase()}>"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "churchName" to "Comunidade Atos 2",
                    "rnsIdentityHash" to rnsHash,
                    "testimonyScore" to 68L,
                    "zkpCommitmentHash" to "zkp:0x8a1c9e44f492",
                    "crpBalance" to 142.50,
                    "uusdBalance" to 250.00,
                    "brzBalance" to 320.00,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateScoreAndWallet(
        testimonyScore: Long? = null,
        zkpHash: String? = null,
        crpBalance: Double? = null,
        uusdBalance: Double? = null,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "users/$uid"
        return try {
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            testimonyScore?.let { updates["testimonyScore"] = it.coerceIn(0L, 100L) }
            zkpHash?.let { updates["zkpCommitmentHash"] = it.take(128) }
            crpBalance?.let { updates["crpBalance"] = it.coerceAtLeast(0.0) }
            uusdBalance?.let { updates["uusdBalance"] = it.coerceAtLeast(0.0) }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createPost(
        authorName: String,
        authorBadge: String,
        category: String,
        content: String,
        verse: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val docRef = db.collection("users").document(uid).collection("posts").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "authorName" to authorName.trim().ifBlank { "Irmão" }.take(80),
                "authorBadge" to authorBadge.trim().take(60),
                "category" to category.trim().ifBlank { "Testemunho" }.take(40),
                "content" to content.trim().take(1500),
                "verse" to verse.trim().take(300),
                "amens" to 1L,
                "praying" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun reactToPost(postId: String, amens: Long, praying: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val docRef = db.collection("users").document(uid).collection("posts").document(postId)
        return try {
            docRef.update(
                mapOf(
                    "amens" to amens.coerceAtLeast(0L),
                    "praying" to praying.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createEntity(
        entityType: String,
        name: String,
        category: String,
        description: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val docRef = db.collection("users").document(uid).collection("entities").document()
        return try {
            val validType = if (entityType in listOf("PERFIL", "PAGINA", "GRUPO")) entityType else "GRUPO"
            val payload = mapOf(
                "userId" to uid,
                "entityType" to validType,
                "name" to name.trim().take(80),
                "category" to category.trim().take(80),
                "description" to description.trim().take(400),
                "memberCount" to 1L,
                "joined" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleEntityJoin(entityId: String, joined: Boolean, memberCount: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val docRef = db.collection("users").document(uid).collection("entities").document(entityId)
        return try {
            docRef.update(
                mapOf(
                    "joined" to joined,
                    "memberCount" to memberCount.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createBarterItem(
        sellerName: String,
        sellerRnsHash: String,
        title: String,
        seeking: String,
        category: String,
        valueUusd: Double,
        escrowAsset: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val docRef = db.collection("users").document(uid).collection("barter_items").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "sellerName" to sellerName.trim().take(80),
                "sellerRnsHash" to sellerRnsHash.take(80),
                "title" to title.trim().take(120),
                "seeking" to seeking.trim().take(200),
                "category" to category.trim().take(40),
                "valueUusd" to valueUusd.coerceIn(1.0, 1000000.0),
                "escrowAsset" to escrowAsset.take(40),
                "pureBarter" to true,
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createDream(
        authorName: String,
        title: String,
        description: String,
        goalUusd: Double,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val docRef = db.collection("users").document(uid).collection("dreams").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "authorName" to authorName.trim().take(80),
                "title" to title.trim().take(120),
                "description" to description.trim().take(400),
                "goalUusd" to goalUusd.coerceIn(1.0, 1000000.0),
                "raisedUusd" to 0.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateDreamRaised(dreamId: String, newRaised: Double): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val docRef = db.collection("users").document(uid).collection("dreams").document(dreamId)
        return try {
            docRef.update(
                mapOf(
                    "raisedUusd" to newRaised.coerceIn(0.0, 1000000.0),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createCaravan(
        name: String,
        antennaLabel: String,
        worshipPoint: String,
        logisticsSummary: String,
        seatsAvailable: Long,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val docRef = db.collection("users").document(uid).collection("caravans").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "name" to name.trim().take(100),
                "antennaLabel" to antennaLabel.trim().take(80),
                "worshipPoint" to worshipPoint.trim().take(100),
                "logisticsSummary" to logisticsSummary.trim().take(250),
                "seatsAvailable" to seatsAvailable.coerceIn(0L, 100L),
                "joined" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleCaravanJoin(caravanId: String, joined: Boolean, seatsAvailable: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val docRef = db.collection("users").document(uid).collection("caravans").document(caravanId)
        return try {
            docRef.update(
                mapOf(
                    "joined" to joined,
                    "seatsAvailable" to seatsAvailable.coerceIn(0L, 100L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendRnsMessage(
        peerId: String,
        senderRole: String,
        content: String,
        deliveryMode: String,
        packetMeta: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val docRef = db.collection("users").document(uid).collection("rns_messages").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "peerId" to peerId.trim().take(80),
                "senderRole" to if (senderRole == "PEER") "PEER" else "ME",
                "content" to content.trim().take(1000),
                "deliveryMode" to deliveryMode.trim().take(50),
                "packetMeta" to packetMeta.trim().take(150),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    private fun logAndRethrowIfNeeded(
        error: Throwable,
        operationType: OperationType,
        path: String,
        userId: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }
}
