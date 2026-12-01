package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RnsChatMessage
import com.example.data.RnsPeer
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldRoyal
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLiturgical
import com.example.ui.theme.IvoryBackground
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WineRed
import com.example.ui.theme.ZapOutgoingBubble
import com.example.ui.theme.ZapWallpaper
import com.example.ui.theme.ZapWireTerminalBg
import com.example.ui.theme.ZapWireTerminalText
import com.example.ui.viewmodel.AppstolicUiData

@Composable
fun ReticulumZapScreen(
    data: AppstolicUiData,
    onSelectPeer: (String?) -> Unit,
    onSendMessage: (peerId: String, content: String, deliveryMode: String) -> Unit,
    onBroadcastAnnounce: () -> Unit,
) {
    val activePeerId = data.local.activeZapPeerId

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        if (isWide) {
            val resolvedPeer = data.peers.firstOrNull { it.id == activePeerId } ?: data.peers.first()
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight(),
                ) {
                    ZapContactListPane(
                        data = data,
                        selectedPeerId = resolvedPeer.id,
                        onSelectPeer = { onSelectPeer(it) },
                        onBroadcastAnnounce = onBroadcastAnnounce,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(0.62f)
                        .fillMaxHeight(),
                ) {
                    ZapConversationPane(
                        peer = resolvedPeer,
                        messages = data.messagesByPeer[resolvedPeer.id].orEmpty(),
                        wireLogs = data.local.wireLogs,
                        showBack = false,
                        onBack = {},
                        onSendMessage = { text, mode -> onSendMessage(resolvedPeer.id, text, mode) },
                    )
                }
            }
        } else {
            val activePeer = data.peers.firstOrNull { it.id == activePeerId }
            if (activePeer == null) {
                ZapContactListPane(
                    data = data,
                    selectedPeerId = null,
                    onSelectPeer = { onSelectPeer(it) },
                    onBroadcastAnnounce = onBroadcastAnnounce,
                )
            } else {
                BackHandler { onSelectPeer(null) }
                ZapConversationPane(
                    peer = activePeer,
                    messages = data.messagesByPeer[activePeer.id].orEmpty(),
                    wireLogs = data.local.wireLogs,
                    showBack = true,
                    onBack = { onSelectPeer(null) },
                    onSendMessage = { text, mode -> onSendMessage(activePeer.id, text, mode) },
                )
            }
        }
    }
}

@Composable
private fun ZapContactListPane(
    data: AppstolicUiData,
    selectedPeerId: String?,
    onSelectPeer: (String) -> Unit,
    onBroadcastAnnounce: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filterTag by remember { mutableStateOf("all") }

    val filteredPeers = remember(data.peers, query, filterTag) {
        data.peers.filter { peer ->
            val matchFilter = when (filterTag) {
                "unread" -> peer.unreadCount > 0
                "caravan" -> peer.tag == "caravan"
                "lora" -> peer.tag == "lora"
                else -> true
            }
            val matchQuery = query.isBlank() ||
                peer.name.contains(query, ignoreCase = true) ||
                peer.identityHash.contains(query, ignoreCase = true)
            matchFilter && matchQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite),
    ) {
        // Header WhatsApp Esmeralda + Announce RNS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EmeraldDeep)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Reticulum Zap", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(
                    text = "${data.account.rnsIdentityHash} • RNode ON",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldBright,
                )
            }
            IconButton(
                onClick = onBroadcastAnnounce,
                modifier = Modifier.testTag("rns_announce_button"),
            ) {
                Icon(Icons.Default.CellTower, contentDescription = "Emitir Announce RNS", tint = GoldBright)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(IvoryBackground)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar irmão, caravana ou hash RNS...", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(99.dp),
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val tabs = listOf(
                    "all" to "Todas",
                    "unread" to "Não lidas",
                    "caravan" to "Caravanas",
                    "lora" to "LoRa Off-grid",
                )
                items(tabs) { (key, label) ->
                    FilterChip(
                        selected = filterTag == key,
                        onClick = { filterTag = key },
                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldRoyal,
                            selectedLabelColor = GoldBright,
                        ),
                    )
                }
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(filteredPeers, key = { it.id }) { peer ->
                val lastMsg = data.messagesByPeer[peer.id]?.lastOrNull()?.content ?: peer.statusText
                val isSelected = peer.id == selectedPeerId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSelected) IvoryBackground else PureWhite)
                        .clickable { onSelectPeer(peer.id) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("zap_peer_${peer.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (peer.tag == "caravan") WineRed else EmeraldRoyal),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = peer.name.take(2).uppercase(),
                                color = GoldBright,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(if (peer.hops <= 2) EmeraldVibrant else GoldLiturgical)
                                .border(2.dp, PureWhite, CircleShape)
                                .align(Alignment.BottomEnd),
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = peer.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = EmeraldDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(color = IvoryBackground, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "${peer.hops}h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WineRed,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = lastMsg,
                                fontSize = 12.sp,
                                color = MutedSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (peer.unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldVibrant),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("${peer.unreadCount}", color = PureWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = BorderWarm.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun ZapConversationPane(
    peer: RnsPeer,
    messages: List<RnsChatMessage>,
    wireLogs: List<String>,
    showBack: Boolean,
    onBack: () -> Unit,
    onSendMessage: (String, String) -> Unit,
) {
    var inputText by remember { mutableStateOf("") }
    var deliveryMode by remember { mutableStateOf("Link Direto") }
    var showWireInspector by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZapWallpaper),
    ) {
        // Header Conversa Estilo WhatsApp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EmeraldRoyal)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                if (showBack) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = PureWhite)
                    }
                }
                Column(modifier = Modifier.padding(start = if (showBack) 0.dp else 8.dp)) {
                    Text(
                        text = peer.name,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = peer.statusText,
                        color = GoldBright,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = {
                        deliveryMode = if (deliveryMode == "Link Direto") "Propagation Node" else "Link Direto"
                    },
                ) {
                    Text(
                        text = if (deliveryMode == "Link Direto") "Direto" else "Prop.",
                        color = GoldBright,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                IconButton(onClick = { showWireInspector = !showWireInspector }) {
                    Icon(Icons.Default.Terminal, contentDescription = "Pacotes RNS", tint = PureWhite)
                }
            }
        }

        // Drawer Técnico Reticulum Packet Inspector
        if (showWireInspector) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ZapWireTerminalBg)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "RNS Wire Log • Peer ${peer.identityHash}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldBright,
                )
                wireLogs.takeLast(5).forEach { logLine ->
                    Text(
                        text = logLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZapWireTerminalText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Mensagens
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(color = PureWhite.copy(alpha = 0.85f), shape = RoundedCornerShape(99.dp)) {
                        Text(
                            text = "Criptografia Reticulum E2EE • ${peer.interfaceName}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldDeep,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isMe = msg.senderRole == "ME"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        color = if (isMe) ZapOutgoingBubble else PureWhite,
                        shape = RoundedCornerShape(
                            topStart = 14.dp,
                            topEnd = 14.dp,
                            bottomStart = if (isMe) 14.dp else 4.dp,
                            bottomEnd = if (isMe) 4.dp else 14.dp,
                        ),
                        shadowElevation = 1.dp,
                        modifier = Modifier.widthIn(max = 290.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(msg.content, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(3.dp))
                            Row(
                                modifier = Modifier.align(Alignment.End),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = msg.packetMeta.ifBlank { msg.deliveryMode },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = MutedSlate,
                                )
                                if (isMe) {
                                    Icon(
                                        imageVector = Icons.Default.DoneAll,
                                        contentDescription = "Entregue LXMF",
                                        tint = EmeraldRoyal,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Barra inferior estilo WhatsApp brasileiro
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PureWhite)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = { onSendMessage("📖 \"Porque onde estiverem dois ou três reunidos em meu nome, aí estou eu.\" — Mt 18:20", deliveryMode) },
                modifier = Modifier.size(38.dp),
            ) {
                Icon(Icons.Default.Book, contentDescription = "Enviar Versículo", tint = WineRed, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = { onSendMessage("📍 Ponto de encontro RNode-01 / Caravana Logística confirmado!", deliveryMode) },
                modifier = Modifier.size(38.dp),
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = "Enviar Local RNS", tint = EmeraldRoyal, modifier = Modifier.size(20.dp))
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Mensagem LXMF...", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("zap_message_input"),
                shape = RoundedCornerShape(99.dp),
            )

            if (inputText.isBlank()) {
                IconButton(
                    onClick = { onSendMessage("🎙️ [Áudio cifrado RNS • 0:09 — Codec2 LoRa]", deliveryMode) },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(WineRed),
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Enviar Áudio RNS", tint = GoldBright)
                }
            } else {
                IconButton(
                    onClick = {
                        val msg = inputText.trim()
                        if (msg.isNotEmpty()) {
                            onSendMessage(msg, deliveryMode)
                            inputText = ""
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(EmeraldRoyal)
                        .testTag("zap_send_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = GoldBright)
                }
            }
        }
    }
}
