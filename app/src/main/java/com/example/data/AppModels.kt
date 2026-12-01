package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Irmão em Cristo",
    val churchName: String = "Comunidade Atos 2",
    val rnsIdentityHash: String = "<e4a91f0b7c2d8831a05f4c92b1e73d08>",
    val testimonyScore: Long = 68L,
    val zkpCommitmentHash: String = "zkp:0x8a1c9e44f492",
    val crpBalance: Double = 142.50,
    val uusdBalance: Double = 250.00,
    val brzBalance: Double = 320.00,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorBadge: String = "Perfil Comum",
    val category: String = "Testemunho",
    val content: String = "",
    val verse: String = "",
    val amens: Long = 0L,
    val praying: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommunityEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entityType: String = "PERFIL", // PERFIL | PAGINA | GRUPO
    val name: String = "",
    val category: String = "",
    val description: String = "",
    val memberCount: Long = 1L,
    val joined: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BarterListing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sellerName: String = "",
    val sellerRnsHash: String = "<e4a91f0b>",
    val title: String = "",
    val seeking: String = "",
    val category: String = "Bens",
    val valueUusd: Double = 25.0,
    val escrowAsset: String = "UUSD / CRP",
    val pureBarter: Boolean = true,
    val status: String = "ACTIVE", // ACTIVE | ESCROW_LOCKED | COMPLETED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DreamEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val title: String = "",
    val description: String = "",
    val goalUusd: Double = 100.0,
    val raisedUusd: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CaravanRoute(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val antennaLabel: String = "RNode-01",
    val worshipPoint: String = "",
    val logisticsSummary: String = "",
    val seatsAvailable: Long = 3L,
    val joined: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RnsChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val peerId: String = "",
    val senderRole: String = "ME", // ME | PEER
    val content: String = "",
    val deliveryMode: String = "Link Direto",
    val packetMeta: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

// Domain models for Map (Worship Points, Reticulum Antennas) & RNS Peers
data class WorshipPoint(
    val id: String,
    val name: String,
    val schedule: String,
    val relX: Float, // -1f..1f relative offset from map center
    val relY: Float,
    val latOffset: Double,
    val lonOffset: Double,
)

data class ReticulumAntenna(
    val id: String,
    val label: String,
    val frequency: String,
    val snrDb: String,
    val coverageRadiusFraction: Float,
    val relX: Float,
    val relY: Float,
    val latOffset: Double,
    val lonOffset: Double,
)

data class RnsPeer(
    val id: String,
    val name: String,
    val identityHash: String,
    val hops: Int,
    val interfaceName: String,
    val statusText: String,
    val tag: String, // "lora", "caravan", "barter"
    val unreadCount: Int = 0,
)
