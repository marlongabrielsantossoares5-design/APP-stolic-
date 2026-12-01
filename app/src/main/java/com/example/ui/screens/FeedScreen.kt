package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CommunityPost
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldRoyal
import com.example.ui.theme.EmeraldSoftTint
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLiturgical
import com.example.ui.theme.GoldSoftTint
import com.example.ui.theme.IvoryBackground
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WineDeep
import com.example.ui.theme.WineRed
import com.example.ui.theme.WineSoftTint
import com.example.ui.viewmodel.AppstolicUiData

@Composable
fun FeedScreen(
    data: AppstolicUiData,
    showZkpDialog: Boolean,
    onDismissZkpDialog: () -> Unit,
    onOpenZkpDialog: () -> Unit,
    onCreatePost: (String, String, String) -> Unit,
    onToggleAmen: (CommunityPost) -> Unit,
    onTogglePraying: (CommunityPost) -> Unit,
    onSelectPostingIdentity: (String) -> Unit,
    onRunZkpScan: (Long) -> Unit,
    onSimulateSlip: () -> Unit,
) {
    var postContent by remember { mutableStateOf("") }
    var postCategory by remember { mutableStateOf("Testemunho") }
    var identityMenuExpanded by remember { mutableStateOf(false) }

    val allowedCount = data.allowedScrollPostsCount
    val unlockedPosts = data.posts.take(allowedCount)
    val lockedRemaining = (data.posts.size - unlockedPosts.size).coerceAtLeast(0)

    val identityOptions = remember(data.entities) {
        listOf("Perfil Pessoal") + data.entities.filter { it.id != "self_profile" }.map { it.name }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IvoryBackground),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Banner Palavra + Vitral Litúrgico
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, GoldLiturgical, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_koinonia_banner),
                        contentDescription = "Vitral Koinonia",
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(20.dp)),
                        contentScale = ContentScale.Crop,
                        alpha = 0.28f,
                    )
                    Column(modifier = Modifier.padding(16.dp)) {
                        Surface(
                            color = GoldLiturgical,
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Text(
                                text = "PALAVRA & TEMPERANÇA ZKP",
                                color = EmeraldDeep,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "\"O que encobre a transgressão busca a amizade, mas o que renova a questão separa os maiores amigos.\"",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontStyle = FontStyle.Italic,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Provérbios 17:9 • Base do Score Criptografado Sem Escândalo",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldBright,
                        )
                    }
                }
            }
        }

        // Card Resumo Score de Testemunho & Cota de Scroll
        item {
            val score = data.account.testimonyScore.toInt()
            Card(
                onClick = onOpenZkpDialog,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldLiturgical.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .testTag("zkp_score_card"),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(WineRed),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = "Score ZKP", tint = GoldBright, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("Score de Testemunho (ZKP)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EmeraldDeep)
                                Text("Varredura criptografada • Sem exposição pública", fontSize = 11.sp, color = MutedSlate)
                            }
                        }
                        Text(
                            text = "$score/100",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = EmeraldRoyal,
                        )
                    }

                    LinearProgressIndicator(
                        progress = { score / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = EmeraldRoyal,
                        trackColor = EmeraldSoftTint,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Scroll liberado: $allowedCount de ${data.posts.size} posts",
                            style = MaterialTheme.typography.labelMedium,
                            color = WineRed,
                        )
                        Text(
                            text = "Toque para auditar ZKP →",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldRoyal,
                        )
                    }
                }
            }
        }

        // Composer de Publicação (com seletor de Perfil / Página / Grupo)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderWarm, RoundedCornerShape(18.dp)),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Publicar na Comunhão", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EmeraldDeep)
                        Box {
                            TextButton(onClick = { identityMenuExpanded = true }) {
                                Text("Como: ${data.local.activePostingIdentity}", fontSize = 11.sp, color = WineRed)
                            }
                            DropdownMenu(
                                expanded = identityMenuExpanded,
                                onDismissRequest = { identityMenuExpanded = false },
                            ) {
                                identityOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option, fontSize = 13.sp) },
                                        onClick = {
                                            onSelectPostingIdentity(option)
                                            identityMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = postContent,
                        onValueChange = { postContent = it },
                        placeholder = { Text("Compartilhe um testemunho, pedido de oração ou palavra...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feed_post_input"),
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Testemunho", "Oração", "Palavra").forEach { cat ->
                                val fullCat = if (cat == "Oração") "Pedido de Oração" else cat
                                val selected = postCategory == fullCat
                                Surface(
                                    onClick = { postCategory = fullCat },
                                    shape = RoundedCornerShape(99.dp),
                                    color = if (selected) EmeraldRoyal else IvoryBackground,
                                    modifier = Modifier.border(1.dp, if (selected) EmeraldRoyal else BorderWarm, RoundedCornerShape(99.dp)),
                                ) {
                                    Text(
                                        text = cat,
                                        color = if (selected) GoldBright else MutedSlate,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (postContent.isNotBlank()) {
                                    onCreatePost(postContent, postCategory, "")
                                    postContent = ""
                                }
                            },
                            modifier = Modifier.testTag("publish_post_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldRoyal, contentColor = GoldBright),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("Publicar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Lista de Posts Desbloqueados por Merecimento
        items(unlockedPosts, key = { it.id }) { post ->
            PostCard(
                post = post,
                onAmen = { onToggleAmen(post) },
                onPray = { onTogglePraying(post) },
            )
        }

        // Barreira de Scroll Limitado por Merecimento
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, GoldLiturgical, RoundedCornerShape(20.dp))
                    .testTag("merit_scroll_gate"),
                colors = CardDefaults.cardColors(containerColor = GoldSoftTint),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(WineRed),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = GoldBright)
                    }
                    Text(
                        text = if (lockedRemaining > 0)
                            "Scroll Limitado por Merecimento ($lockedRemaining posts bloqueados)"
                        else
                            "Scroll Total Liberado por Testemunho Aprovado!",
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDeep,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (lockedRemaining > 0)
                            "Para evitar vício de rolagem e preservar a temperança, novos blocos do feed são liberados conforme seu Score ZKP."
                        else
                            "Seu Score de Testemunho (${data.account.testimonyScore}/100) atingiu nível pleno sem expor dados privados.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate,
                        textAlign = TextAlign.Center,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onRunZkpScan(12L) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldRoyal, contentColor = GoldBright),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("unlock_scroll_zkp_button"),
                        ) {
                            Text("Varredura ZKP (+12)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenZkpDialog,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Detalhes ZKP", fontSize = 12.sp, color = WineRed)
                        }
                    }
                }
            }
        }
    }

    if (showZkpDialog) {
        ZkpScoreModal(
            score = data.account.testimonyScore.toInt(),
            zkpHash = data.account.zkpCommitmentHash,
            allowedCount = allowedCount,
            totalPosts = data.posts.size,
            onDismiss = onDismissZkpDialog,
            onRunScan = { onRunZkpScan(14L) },
            onSimulateSlip = onSimulateSlip,
        )
    }
}

@Composable
private fun PostCard(
    post: CommunityPost,
    onAmen: () -> Unit,
    onPray: () -> Unit,
) {
    val badgeBg = when (post.category) {
        "Pedido de Oração" -> WineRed
        "Barter" -> GoldLiturgical
        else -> EmeraldSoftTint
    }
    val badgeFg = when (post.category) {
        "Pedido de Oração" -> PureWhite
        "Barter" -> EmeraldDeep
        else -> EmeraldDeep
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderWarm, RoundedCornerShape(18.dp)),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(EmeraldRoyal, WineRed))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = post.authorName.take(2).uppercase(),
                            color = GoldBright,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                    Column {
                        Text(post.authorName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EmeraldDeep)
                        Text(post.authorBadge, fontSize = 11.sp, color = MutedSlate)
                    }
                }
                Surface(color = badgeBg, shape = RoundedCornerShape(99.dp)) {
                    Text(
                        text = post.category,
                        color = badgeFg,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            Text(post.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)

            if (post.verse.isNotBlank()) {
                Surface(
                    color = IvoryBackground,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GoldLiturgical.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                ) {
                    Text(
                        text = post.verse,
                        style = MaterialTheme.typography.labelMedium,
                        fontStyle = FontStyle.Italic,
                        color = WineDeep,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            HorizontalDivider(color = BorderWarm.copy(alpha = 0.7f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TextButton(onClick = onAmen) {
                    Icon(Icons.Default.Favorite, contentDescription = "Amém", tint = EmeraldRoyal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Amém (${post.amens})", color = EmeraldRoyal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                TextButton(onClick = onPray) {
                    Icon(Icons.Default.VolunteerActivism, contentDescription = "Orando", tint = WineRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Orando (${post.praying})", color = WineRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ZkpScoreModal(
    score: Int,
    zkpHash: String,
    allowedCount: Int,
    totalPosts: Int,
    onDismiss: () -> Unit,
    onRunScan: () -> Unit,
    onSimulateSlip: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Text(
                text = "Varredura Criptografada ZKP",
                fontWeight = FontWeight.Bold,
                color = EmeraldDeep,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = GoldSoftTint,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, GoldLiturgical, RoundedCornerShape(12.dp)),
                ) {
                    Text(
                        text = "Privacidade Anti-Escândalo: sinais de conduta online e presencial são processados localmente via Provas de Conhecimento Zero. Nenhum erro privado é exposto a terceiros.",
                        fontSize = 12.sp,
                        color = WineDeep,
                        modifier = Modifier.padding(10.dp),
                    )
                }

                Text("Score Atual: $score / 100  •  Scroll: $allowedCount/$totalPosts posts", fontWeight = FontWeight.Bold, color = EmeraldRoyal)
                Text("Digest ZKP: $zkpHash", style = MaterialTheme.typography.labelSmall, color = MutedSlate)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ZkpPillarRow("Conduta Digital (Edificação)", "Sem contenda")
                    ZkpPillarRow("Vida Real (Check-in Cultos)", "Beacon RNS")
                    ZkpPillarRow("Honra no Barter & Sonhos", "Escrow limpo")
                }

                TextButton(onClick = onSimulateSlip) {
                    Text("Simular queda discreta de temperança (-15)", color = WineRed, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onRunScan()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRoyal, contentColor = GoldBright),
            ) {
                Text("Rodar Varredura (+14)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar", color = MutedSlate)
            }
        },
    )
}

@Composable
private fun ZkpPillarRow(label: String, status: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(IvoryBackground, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Text(status, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EmeraldRoyal)
    }
}
