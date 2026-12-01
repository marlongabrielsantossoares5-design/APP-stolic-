package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppstolicRepository
import com.example.data.BarterListing
import com.example.data.CaravanRoute
import com.example.data.CommunityEntity
import com.example.data.CommunityPost
import com.example.data.DreamEntry
import com.example.data.ReticulumAntenna
import com.example.data.RnsChatMessage
import com.example.data.RnsPeer
import com.example.data.SeedData
import com.example.data.UserAccount
import com.example.data.WorshipPoint
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.MessageDigest

enum class MainTab(val label: String) {
    FEED("Comunhão"),
    COMMUNITIES("Grupos"),
    BARTER("Barter"),
    MAP("Mapa"),
    ZAP("RNS Zap"),
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class LocalOverridesState(
    val selectedTab: MainTab = MainTab.FEED,
    val activePostingIdentity: String = "Perfil Pessoal",
    val seedAmens: Map<String, Long> = emptyMap(),
    val seedPraying: Map<String, Long> = emptyMap(),
    val seedEntityJoins: Map<String, Boolean> = emptyMap(),
    val seedDreamRaisedDelta: Map<String, Double> = emptyMap(),
    val seedCaravanJoins: Map<String, Boolean> = emptyMap(),
    val activeZapPeerId: String? = null,
    val wireLogs: List<String> = listOf(
        "[RNS] Transport initialized • MTU=500B • LXMF Stamp 8-bit",
        "[RNS] RNode LoRa 915MHz ONLINE (SF9, +9.2dB)",
        "[RNS] AutoInterface & TCP Backbone active",
    ),
    val userLat: Double? = null,
    val userLon: Double? = null,
    val locationPermissionDenied: Boolean = false,
    val snackMessage: String? = null,
)

data class AppstolicUiData(
    val account: UserAccount,
    val posts: List<CommunityPost>,
    val entities: List<CommunityEntity>,
    val barterItems: List<BarterListing>,
    val dreams: List<DreamEntry>,
    val caravans: List<CaravanRoute>,
    val worshipPoints: List<WorshipPoint>,
    val antennas: List<ReticulumAntenna>,
    val peers: List<RnsPeer>,
    val messagesByPeer: Map<String, List<RnsChatMessage>>,
    val local: LocalOverridesState,
) {
    val allowedScrollPostsCount: Int
        get() {
            val s = account.testimonyScore.toInt()
            return when {
                s >= 95 -> posts.size
                s >= 80 -> minOf(posts.size, 6)
                s >= 65 -> minOf(posts.size, 4)
                s >= 45 -> minOf(posts.size, 3)
                else -> minOf(posts.size, 2)
            }
        }
}

class AppstolicViewModel(
    private val repository: AppstolicRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
) : ViewModel() {

    private val _local = MutableStateFlow(LocalOverridesState())
    val localState: StateFlow<LocalOverridesState> = _local.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserAccountInitialized(currentUserId, initialDisplayName)
        }
    }

    private fun <T> Flow<T>.unwrapFirestoreErrors(fallback: T): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("AppstolicVM", "Firestore stream fallback: ${rootError.message}", rootError)
        emit(fallback)
    }

    private val accountFlow = repository.observeUserAccount(currentUserId)
        .unwrapFirestoreErrors(null)

    private val postsFlow = repository.observePosts(currentUserId)
        .unwrapFirestoreErrors(emptyList())

    private val entitiesFlow = repository.observeEntities(currentUserId)
        .unwrapFirestoreErrors(emptyList())

    private val barterFlow = repository.observeBarterItems(currentUserId)
        .unwrapFirestoreErrors(emptyList())

    private val dreamsFlow = repository.observeDreams(currentUserId)
        .unwrapFirestoreErrors(emptyList())

    private val caravansFlow = repository.observeCaravans(currentUserId)
        .unwrapFirestoreErrors(emptyList())

    private val rnsMessagesFlow = repository.observeRnsMessages(currentUserId)
        .unwrapFirestoreErrors(emptyList())

    private val coreCollectionsFlow = combine(
        accountFlow,
        postsFlow,
        entitiesFlow,
        barterFlow,
    ) { account, posts, entities, barter ->
        CoreBundle(account, posts, entities, barter)
    }

    private val extendedCollectionsFlow = combine(
        dreamsFlow,
        caravansFlow,
        rnsMessagesFlow,
        _local,
    ) { dreams, caravans, messages, local ->
        ExtendedBundle(dreams, caravans, messages, local)
    }

    val uiState: StateFlow<UiState<AppstolicUiData>> = combine(
        coreCollectionsFlow,
        extendedCollectionsFlow,
    ) { core, ext ->
        val account = core.account ?: UserAccount(
            userId = currentUserId,
            displayName = initialDisplayName.ifBlank { "Irmão APP'stolic" },
            rnsIdentityHash = "<${currentUserId.take(16).lowercase()}>",
        )
        val local = ext.local

        val mergedPosts = core.posts + SeedData.communityPosts.map { seed ->
            seed.copy(
                amens = seed.amens + (local.seedAmens[seed.id] ?: 0L),
                praying = seed.praying + (local.seedPraying[seed.id] ?: 0L),
            )
        }

        val personalSelfEntity = CommunityEntity(
            id = "self_profile",
            entityType = "PERFIL",
            name = account.displayName,
            category = account.churchName,
            description = "Perfil pessoal na APP'stolic • Nó RNS ${account.rnsIdentityHash}",
            memberCount = 148L,
            joined = true,
        )

        val mergedEntities = listOf(personalSelfEntity) + core.entities + SeedData.communityEntities.map { seed ->
            val joined = local.seedEntityJoins[seed.id] ?: seed.joined
            val delta = if (joined != seed.joined) (if (joined) 1L else -1L) else 0L
            seed.copy(joined = joined, memberCount = (seed.memberCount + delta).coerceAtLeast(0L))
        }

        val mergedBarter = core.barter + SeedData.barterListings

        val mergedDreams = ext.dreams + SeedData.dreams.map { seed ->
            seed.copy(raisedUusd = seed.raisedUusd + (local.seedDreamRaisedDelta[seed.id] ?: 0.0))
        }

        val mergedCaravans = ext.caravans + SeedData.caravans.map { seed ->
            val joined = local.seedCaravanJoins[seed.id] ?: seed.joined
            val delta = if (joined != seed.joined) (if (joined) -1L else 1L) else 0L
            seed.copy(joined = joined, seatsAvailable = (seed.seatsAvailable + delta).coerceAtLeast(0L))
        }

        val groupedMessages = mutableMapOf<String, List<RnsChatMessage>>()
        SeedData.rnsPeers.forEach { peer ->
            val seedList = SeedData.seedRnsMessages[peer.id].orEmpty()
            val userMsgs = ext.messages.filter { it.peerId == peer.id }
            groupedMessages[peer.id] = seedList + userMsgs
        }

        val state: UiState<AppstolicUiData> = UiState.Success(
            AppstolicUiData(
                account = account,
                posts = mergedPosts,
                entities = mergedEntities,
                barterItems = mergedBarter,
                dreams = mergedDreams,
                caravans = mergedCaravans,
                worshipPoints = SeedData.worshipPoints,
                antennas = SeedData.antennas,
                peers = SeedData.rnsPeers,
                messagesByPeer = groupedMessages,
                local = local,
            )
        )
        state
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(UiState.Error(rootError.message ?: "Erro ao carregar dados."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
    )

    private data class CoreBundle(
        val account: UserAccount?,
        val posts: List<CommunityPost>,
        val entities: List<CommunityEntity>,
        val barter: List<BarterListing>,
    )

    private data class ExtendedBundle(
        val dreams: List<DreamEntry>,
        val caravans: List<CaravanRoute>,
        val messages: List<RnsChatMessage>,
        val local: LocalOverridesState,
    )

    fun selectTab(tab: MainTab) {
        _local.update { it.copy(selectedTab = tab) }
    }

    fun setActivePostingIdentity(identity: String) {
        _local.update { it.copy(activePostingIdentity = identity) }
    }

    fun clearSnackMessage() {
        _local.update { it.copy(snackMessage = null) }
    }

    fun showSnack(msg: String) {
        _local.update { it.copy(snackMessage = msg) }
    }

    fun createPost(content: String, category: String, verse: String) {
        if (content.trim().isEmpty()) {
            showSnack("Escreva uma palavra ou testemunho antes de publicar.")
            return
        }
        val current = (uiState.value as? UiState.Success)?.data ?: return
        val identityLabel = current.local.activePostingIdentity
        val authorName = if (identityLabel == "Perfil Pessoal") current.account.displayName else identityLabel
        viewModelScope.launch {
            val res = repository.createPost(
                authorName = authorName,
                authorBadge = identityLabel,
                category = category,
                content = content,
                verse = verse,
            )
            if (res.isSuccess) {
                val nextScore = (current.account.testimonyScore + 2L).coerceAtMost(100L)
                repository.updateScoreAndWallet(testimonyScore = nextScore)
                showSnack("Publicação enviada! +2 no Score de Testemunho.")
            } else {
                showSnack("Não foi possível publicar agora.")
            }
        }
    }

    fun toggleAmen(post: CommunityPost) {
        if (post.id.startsWith("seed_")) {
            _local.update { state ->
                val cur = state.seedAmens[post.id] ?: 0L
                val next = if (cur > 0L) 0L else 1L
                state.copy(seedAmens = state.seedAmens + (post.id to next))
            }
        } else {
            viewModelScope.launch {
                repository.reactToPost(post.id, post.amens + 1L, post.praying)
            }
        }
    }

    fun togglePraying(post: CommunityPost) {
        if (post.id.startsWith("seed_")) {
            _local.update { state ->
                val cur = state.seedPraying[post.id] ?: 0L
                val next = if (cur > 0L) 0L else 1L
                state.copy(seedPraying = state.seedPraying + (post.id to next))
            }
        } else {
            viewModelScope.launch {
                repository.reactToPost(post.id, post.amens, post.praying + 1L)
            }
        }
        showSnack("Intercessão registrada em oração.")
    }

    fun runEncryptedZkpScan(bonusPoints: Long = 14L) {
        val current = (uiState.value as? UiState.Success)?.data ?: return
        val nextScore = (current.account.testimonyScore + bonusPoints).coerceIn(0L, 100L)
        val rawSignal = "${currentUserId}:${nextScore}:${System.currentTimeMillis()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(rawSignal.toByteArray())
        val zkpHex = "zkp:0x" + digest.take(8).joinToString("") { "%02x".format(it) }
        viewModelScope.launch {
            val res = repository.updateScoreAndWallet(
                testimonyScore = nextScore,
                zkpHash = zkpHex,
            )
            if (res.isSuccess) {
                showSnack("Varredura ZKP concluída! Score $nextScore/100 (sem expor dados privados).")
            }
        }
    }

    fun simulateDiscreteSlip() {
        val current = (uiState.value as? UiState.Success)?.data ?: return
        val nextScore = (current.account.testimonyScore - 15L).coerceIn(20L, 100L)
        viewModelScope.launch {
            repository.updateScoreAndWallet(testimonyScore = nextScore)
            showSnack("Modo temperança ativado discretamente (sem exposição pública). Score: $nextScore")
        }
    }

    fun createCommunityEntity(type: String, name: String, category: String, description: String) {
        if (name.trim().length < 2 || category.trim().length < 2 || description.trim().length < 2) {
            showSnack("Preencha nome, categoria e descrição (mín. 2 caracteres).")
            return
        }
        viewModelScope.launch {
            val res = repository.createEntity(type, name, category, description)
            if (res.isSuccess) {
                showSnack("$name criado e ativo na APP'stolic!")
            }
        }
    }

    fun toggleEntityJoin(entity: CommunityEntity) {
        if (entity.id == "self_profile") return
        val nextJoined = !entity.joined
        if (entity.id.startsWith("seed_")) {
            _local.update { state ->
                state.copy(seedEntityJoins = state.seedEntityJoins + (entity.id to nextJoined))
            }
        } else {
            val nextCount = if (nextJoined) entity.memberCount + 1L else (entity.memberCount - 1L).coerceAtLeast(0L)
            viewModelScope.launch {
                repository.toggleEntityJoin(entity.id, nextJoined, nextCount)
            }
        }
    }

    fun swapUusdToCrp(amountUusd: Double) {
        val current = (uiState.value as? UiState.Success)?.data ?: return
        if (amountUusd <= 0.0 || amountUusd > current.account.uusdBalance) {
            showSnack("Saldo UUSD insuficiente para conversão.")
            return
        }
        val gainedCrp = amountUusd / 0.14
        val newUusd = current.account.uusdBalance - amountUusd
        val newCrp = current.account.crpBalance + gainedCrp
        viewModelScope.launch {
            val res = repository.updateScoreAndWallet(crpBalance = newCrp, uusdBalance = newUusd)
            if (res.isSuccess) {
                showSnack("Swap concluído: +${"%.1f".format(gainedCrp)} CRP na uWallet!")
            }
        }
    }

    fun createBarterItem(title: String, seeking: String, category: String, valueUusd: Double) {
        if (title.trim().length < 2 || seeking.trim().length < 2) {
            showSnack("Informe o item e o que busca na troca.")
            return
        }
        val current = (uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = repository.createBarterItem(
                sellerName = current.account.displayName,
                sellerRnsHash = current.account.rnsIdentityHash,
                title = title,
                seeking = seeking,
                category = category,
                valueUusd = valueUusd,
                escrowAsset = "UUSD / CRP",
            )
            if (res.isSuccess) {
                showSnack("Oferta publicada na Comunidade Barter!")
            }
        }
    }

    fun submitBarterProposal(
        listing: BarterListing,
        offerItem: String,
        offerValueUusd: Double,
        settlementAsset: String,
    ) {
        val current = (uiState.value as? UiState.Success)?.data ?: return
        val diffUusd = (listing.valueUusd - offerValueUusd).coerceAtLeast(0.0)
        viewModelScope.launch {
            if (diffUusd > 0.0) {
                if (settlementAsset == "CRP") {
                    val neededCrp = diffUusd / 0.14
                    if (current.account.crpBalance < neededCrp) {
                        showSnack("Saldo Crypton (CRP) insuficiente para Escrow.")
                        return@launch
                    }
                    repository.updateScoreAndWallet(crpBalance = current.account.crpBalance - neededCrp)
                } else {
                    if (current.account.uusdBalance < diffUusd) {
                        showSnack("Saldo Stablecoin UUSD insuficiente para Escrow.")
                        return@launch
                    }
                    repository.updateScoreAndWallet(uusdBalance = current.account.uusdBalance - diffUusd)
                }
            }
            val msg = "[BARTER ESCROW] Proposta para \"${listing.title}\": Ofereço \"$offerItem\" ($${"%.0f".format(offerValueUusd)} UUSD) + Garantia $${"%.2f".format(diffUusd)} via $settlementAsset."
            sendRnsMessageInternal("daniel", msg, "Link Direto")
            _local.update { it.copy(selectedTab = MainTab.ZAP, activeZapPeerId = "daniel") }
            showSnack("Proposta Barter & Escrow enviada via Reticulum Zap!")
        }
    }

    fun createDream(title: String, description: String, goalUusd: Double) {
        if (title.trim().length < 2 || description.trim().length < 2) {
            showSnack("Descreva o sonho e seu propósito.")
            return
        }
        val current = (uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = repository.createDream(
                authorName = current.account.displayName,
                title = title,
                description = description,
                goalUusd = goalUusd,
            )
            if (res.isSuccess) {
                showSnack("Sonho publicado no Mural da Comunidade!")
            }
        }
    }

    fun supportDream(dream: DreamEntry, amountUusd: Double, mode: String) {
        val current = (uiState.value as? UiState.Success)?.data ?: return
        if (amountUusd <= 0.0) return
        viewModelScope.launch {
            if (mode == "CRP") {
                val neededCrp = amountUusd / 0.14
                if (current.account.crpBalance < neededCrp) {
                    showSnack("Saldo CRP insuficiente.")
                    return@launch
                }
                repository.updateScoreAndWallet(
                    crpBalance = current.account.crpBalance - neededCrp,
                    testimonyScore = (current.account.testimonyScore + 5L).coerceAtMost(100L),
                )
            } else if (mode == "UUSD") {
                if (current.account.uusdBalance < amountUusd) {
                    showSnack("Saldo UUSD insuficiente.")
                    return@launch
                }
                repository.updateScoreAndWallet(
                    uusdBalance = current.account.uusdBalance - amountUusd,
                    testimonyScore = (current.account.testimonyScore + 5L).coerceAtMost(100L),
                )
            } else {
                repository.updateScoreAndWallet(
                    testimonyScore = (current.account.testimonyScore + 5L).coerceAtMost(100L),
                )
            }

            if (dream.id.startsWith("seed_")) {
                _local.update { state ->
                    val prev = state.seedDreamRaisedDelta[dream.id] ?: 0.0
                    state.copy(seedDreamRaisedDelta = state.seedDreamRaisedDelta + (dream.id to (prev + amountUusd)))
                }
            } else {
                repository.updateDreamRaised(dream.id, dream.raisedUusd + amountUusd)
            }
            showSnack("Você semeou $${"%.0f".format(amountUusd)} no sonho! +5 no Score de Testemunho.")
        }
    }

    fun updateUserLocation(lat: Double?, lon: Double?, denied: Boolean = false) {
        _local.update {
            it.copy(
                userLat = lat,
                userLon = lon,
                locationPermissionDenied = denied,
                snackMessage = if (lat != null) "GPS ativo! Antenas Reticulum e cultos mapeados ao seu redor." else it.snackMessage,
            )
        }
    }

    fun createCaravan(name: String, antennaLabel: String, worshipPoint: String, logistics: String) {
        if (name.trim().length < 2 || logistics.trim().length < 2) {
            showSnack("Informe o nome e a logística da caravana.")
            return
        }
        viewModelScope.launch {
            val res = repository.createCaravan(
                name = name,
                antennaLabel = antennaLabel,
                worshipPoint = worshipPoint,
                logisticsSummary = logistics,
                seatsAvailable = 4L,
            )
            if (res.isSuccess) {
                showSnack("Caravana logística ativada ao redor da antena $antennaLabel!")
            }
        }
    }

    fun toggleCaravanJoin(caravan: CaravanRoute) {
        val nextJoined = !caravan.joined
        if (caravan.id.startsWith("seed_")) {
            _local.update { state ->
                state.copy(seedCaravanJoins = state.seedCaravanJoins + (caravan.id to nextJoined))
            }
        } else {
            val nextSeats = if (nextJoined) (caravan.seatsAvailable - 1L).coerceAtLeast(0L) else caravan.seatsAvailable + 1L
            viewModelScope.launch {
                repository.toggleCaravanJoin(caravan.id, nextJoined, nextSeats)
            }
        }
        showSnack(if (nextJoined) "Vaga confirmada na caravana!" else "Você saiu da caravana.")
    }

    fun openZapPeer(peerId: String?) {
        _local.update { it.copy(activeZapPeerId = peerId) }
    }

    fun openCaravanInZap() {
        _local.update { it.copy(selectedTab = MainTab.ZAP, activeZapPeerId = "caravana_emaus") }
    }

    fun broadcastRnsAnnounce() {
        val current = (uiState.value as? UiState.Success)?.data ?: return
        val line = "[ANNOUNCE] Identity ${current.account.rnsIdentityHash} -> RNode(915MHz) + AutoInterface + TCP"
        _local.update {
            it.copy(
                wireLogs = (it.wireLogs + line).takeLast(12),
                snackMessage = "Announce criptográfico emitido na malha Reticulum!",
            )
        }
    }

    fun sendRnsMessage(peerId: String, content: String, deliveryMode: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            sendRnsMessageInternal(peerId, content, deliveryMode)
        }
    }

    private suspend fun sendRnsMessageInternal(peerId: String, content: String, deliveryMode: String) {
        val peer = SeedData.rnsPeers.firstOrNull { it.id == peerId }
        val meta = "Curve25519 • ${peer?.hops ?: 1}h • $deliveryMode"
        repository.sendRnsMessage(
            peerId = peerId,
            senderRole = "ME",
            content = content,
            deliveryMode = deliveryMode,
            packetMeta = meta,
        )
        val txLog = "[LXMF] TX ${content.length + 96}B -> ${peer?.identityHash ?: "<mesh>"} ($deliveryMode) [ACK]"
        _local.update { it.copy(wireLogs = (it.wireLogs + txLog).takeLast(12)) }

        delay(850)
        val replyText = when (peerId) {
            "caravana_emaus" -> "RNode-01 ACK: Caravana confirmada no ponto de encontro! Deus abençoe a logística."
            "daniel" -> "Pacote LXMF recebido! Escrow & Barter anotados na rede."
            else -> "Recebido via malha Reticulum! A paz do Senhor esteja com você."
        }
        repository.sendRnsMessage(
            peerId = peerId,
            senderRole = "PEER",
            content = replyText,
            deliveryMode = deliveryMode,
            packetMeta = "Ratchet OK • ${peer?.interfaceName ?: "RNode"}",
        )
        val rxLog = "[RNS] RX Inbound Packet from ${peer?.identityHash ?: "<mesh>"} • Stamp Valid"
        _local.update { it.copy(wireLogs = (it.wireLogs + rxLog).takeLast(12)) }
    }
}
