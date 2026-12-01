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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BarterListing
import com.example.data.DreamEntry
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
import com.example.ui.viewmodel.AppstolicUiData

@Composable
fun BarterDreamsScreen(
    data: AppstolicUiData,
    onSwapUusdToCrp: (Double) -> Unit,
    onCreateBarterItem: (String, String, String, Double) -> Unit,
    onSubmitBarterProposal: (BarterListing, String, Double, String) -> Unit,
    onCreateDream: (String, String, Double) -> Unit,
    onSupportDream: (DreamEntry, Double, String) -> Unit,
) {
    var activeSubTab by remember { mutableStateOf("BARTER") } // BARTER | DREAMS
    var showSwapDialog by remember { mutableStateOf(false) }
    var showNewBarterDialog by remember { mutableStateOf(false) }
    var showNewDreamDialog by remember { mutableStateOf(false) }
    var selectedListingForProposal by remember { mutableStateOf<BarterListing?>(null) }
    var selectedDreamForSupport by remember { mutableStateOf<DreamEntry?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IvoryBackground),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header + uWallet Crypton / Stablecoins
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, GoldLiturgical, RoundedCornerShape(22.dp)),
                colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_barter_dreams),
                        contentDescription = "Barter e Mural de Sonhos",
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(22.dp)),
                        contentScale = ContentScale.Crop,
                        alpha = 0.22f,
                    )
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.verticalGradient(
                                    listOf(EmeraldDeep.copy(alpha = 0.85f), WineDeep.copy(alpha = 0.90f))
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Comunidade Barter & Mural de Sonhos",
                            style = MaterialTheme.typography.headlineSmall,
                            color = PureWhite,
                        )
                        Text(
                            text = "Escambo direto entre irmãos com lastro em Stablecoins (UUSD/USDT/BRZ) e compatível com Crypton (CRP).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GoldBright,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                color = PureWhite.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Crypton (CRP)", fontSize = 10.sp, color = GoldBright, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${"%.2f".format(data.account.crpBalance)} CRP",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = PureWhite,
                                    )
                                    Text("1 CRP ≈ $0.14 UUSD", fontSize = 10.sp, color = EmeraldSoftTint)
                                }
                            }
                            Surface(
                                color = PureWhite.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Lastro Stablecoins", fontSize = 10.sp, color = GoldBright, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "$${"%.2f".format(data.account.uusdBalance)} UUSD",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = PureWhite,
                                    )
                                    Text("USDT / BRZ Escrow", fontSize = 10.sp, color = EmeraldSoftTint)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showNewBarterDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_barter_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = GoldLiturgical, contentColor = EmeraldDeep),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(" Barter", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Button(
                                onClick = { showNewDreamDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_dream_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = WineRed, contentColor = GoldBright),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(" Sonho", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { showSwapDialog = true },
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = "Swap", tint = GoldBright, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Sub-abas: Mercado Barter | Mural de Sonhos
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = activeSubTab == "BARTER",
                    onClick = { activeSubTab = "BARTER" },
                    leadingIcon = { Icon(Icons.Default.Balance, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Escambo Barter (${data.barterItems.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldRoyal,
                        selectedLabelColor = GoldBright,
                        selectedLeadingIconColor = GoldBright,
                    ),
                    modifier = Modifier.testTag("tab_barter_market"),
                )
                FilterChip(
                    selected = activeSubTab == "DREAMS",
                    onClick = { activeSubTab = "DREAMS" },
                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Mural de Sonhos (${data.dreams.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = WineRed,
                        selectedLabelColor = GoldBright,
                        selectedLeadingIconColor = GoldBright,
                    ),
                    modifier = Modifier.testTag("tab_dream_wall"),
                )
            }
        }

        if (activeSubTab == "BARTER") {
            items(data.barterItems, key = { it.id }) { listing ->
                BarterCard(
                    listing = listing,
                    onPropose = { selectedListingForProposal = listing },
                )
            }
        } else {
            items(data.dreams, key = { it.id }) { dream ->
                DreamCard(
                    dream = dream,
                    onSupport = { selectedDreamForSupport = dream },
                )
            }
        }
    }

    if (showSwapDialog) {
        SwapCrpDialog(
            uusdBalance = data.account.uusdBalance,
            onDismiss = { showSwapDialog = false },
            onSwap = { amount ->
                onSwapUusdToCrp(amount)
                showSwapDialog = false
            },
        )
    }

    if (showNewBarterDialog) {
        NewBarterDialog(
            onDismiss = { showNewBarterDialog = false },
            onCreate = { title, seeking, cat, valUusd ->
                onCreateBarterItem(title, seeking, cat, valUusd)
                showNewBarterDialog = false
            },
        )
    }

    if (showNewDreamDialog) {
        NewDreamDialog(
            onDismiss = { showNewDreamDialog = false },
            onCreate = { title, desc, goal ->
                onCreateDream(title, desc, goal)
                showNewDreamDialog = false
            },
        )
    }

    selectedListingForProposal?.let { listing ->
        BarterProposalDialog(
            listing = listing,
            onDismiss = { selectedListingForProposal = null },
            onSubmit = { offerItem, offerVal, asset ->
                onSubmitBarterProposal(listing, offerItem, offerVal, asset)
                selectedListingForProposal = null
            },
        )
    }

    selectedDreamForSupport?.let { dream ->
        SupportDreamDialog(
            dream = dream,
            onDismiss = { selectedDreamForSupport = null },
            onConfirm = { amount, mode ->
                onSupportDream(dream, amount, mode)
                selectedDreamForSupport = null
            },
        )
    }
}

@Composable
private fun BarterCard(
    listing: BarterListing,
    onPropose: () -> Unit,
) {
    val crpEquiv = listing.valueUusd / 0.14
    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GoldLiturgical.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmeraldRoyal)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(listing.category, color = PureWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Lastro: $${"%.2f".format(listing.valueUusd)} UUSD (≈ ${"%.0f".format(crpEquiv)} CRP)",
                    color = GoldBright,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(listing.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = EmeraldDeep)
                Text("Por ${listing.sellerName} • ${listing.sellerRnsHash}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)

                Surface(
                    color = IvoryBackground,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderWarm, RoundedCornerShape(10.dp)),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Busca no Escambo:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = WineRed)
                        Text(listing.seeking, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagBadge("Escambo Direto", EmeraldSoftTint, EmeraldDeep)
                    TagBadge("Escrow ${listing.escrowAsset}", GoldSoftTint, WineDeep)
                }

                Button(
                    onClick = onPropose,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = WineRed, contentColor = GoldBright),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Propor Troca (Barter + Escrow RNS)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun DreamCard(
    dream: DreamEntry,
    onSupport: () -> Unit,
) {
    val progress = (dream.raisedUusd / dream.goalUusd.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GoldLiturgical, RoundedCornerShape(18.dp)),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TagBadge("Mural de Sonhos", WineRed, GoldBright)
                Text(dream.authorName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MutedSlate)
            }
            Text(dream.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = EmeraldDeep)
            Text(dream.description, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = GoldLiturgical,
                trackColor = IvoryBackground,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "$${"%.0f".format(dream.raisedUusd)} arrecadados",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldRoyal,
                )
                Text(
                    text = "Meta: $${"%.0f".format(dream.goalUusd)} UUSD",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WineRed,
                )
            }

            Button(
                onClick = onSupport,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRoyal, contentColor = GoldBright),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Semear no Sonho (+5 Score ZKP)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun TagBadge(text: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color) {
    Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = text,
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun SwapCrpDialog(
    uusdBalance: Double,
    onDismiss: () -> Unit,
    onSwap: (Double) -> Unit,
) {
    var amtText by remember { mutableStateOf("14") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Swap Stablecoin UUSD → Crypton (CRP)", fontWeight = FontWeight.Bold, color = EmeraldDeep) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Saldo disponível: $${"%.2f".format(uusdBalance)} UUSD (1 CRP = $0.14 UUSD).", fontSize = 12.sp)
                OutlinedTextField(
                    value = amtText,
                    onValueChange = { amtText = it },
                    label = { Text("Valor em UUSD") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSwap(amtText.toDoubleOrNull() ?: 0.0) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRoyal, contentColor = GoldBright),
            ) { Text("Converter") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun NewBarterDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, Double) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var seeking by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Bens") }
    var valStr by remember { mutableStateOf("40") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Anunciar no Barter", fontWeight = FontWeight.Bold, color = EmeraldDeep) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("O que você oferece?") })
                OutlinedTextField(value = seeking, onValueChange = { seeking = it }, label = { Text("O que busca no escambo?") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = category == "Bens", onClick = { category = "Bens" }, label = { Text("Bens") })
                    FilterChip(selected = category == "Serviços", onClick = { category = "Serviços" }, label = { Text("Serviços") })
                }
                OutlinedTextField(
                    value = valStr,
                    onValueChange = { valStr = it },
                    label = { Text("Lastro de referência (UUSD)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val v = (valStr.toDoubleOrNull() ?: 25.0).coerceAtLeast(1.0)
                    if (title.trim().length >= 2 && seeking.trim().length >= 2) {
                        onCreate(title, seeking, category, v)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WineRed, contentColor = GoldBright),
            ) { Text("Publicar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun NewDreamDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, Double) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var goalStr by remember { mutableStateOf("120") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Novo Sonho no Mural", fontWeight = FontWeight.Bold, color = WineRed) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título do sonho") })
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Como abençoará sua família/igreja?") }, minLines = 2)
                OutlinedTextField(
                    value = goalStr,
                    onValueChange = { goalStr = it },
                    label = { Text("Meta em UUSD") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val g = (goalStr.toDoubleOrNull() ?: 100.0).coerceAtLeast(10.0)
                    if (title.trim().length >= 2 && desc.trim().length >= 2) {
                        onCreate(title, desc, g)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRoyal, contentColor = GoldBright),
            ) { Text("Publicar Sonho") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun BarterProposalDialog(
    listing: BarterListing,
    onDismiss: () -> Unit,
    onSubmit: (String, Double, String) -> Unit,
) {
    var offerItem by remember { mutableStateOf("") }
    var offerValStr by remember { mutableStateOf((listing.valueUusd - 10.0).coerceAtLeast(5.0).toInt().toString()) }
    var asset by remember { mutableStateOf("UUSD") }

    val offerVal = offerValStr.toDoubleOrNull() ?: 0.0
    val diff = (listing.valueUusd - offerVal).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Propor Troca Barter", fontWeight = FontWeight.Bold, color = EmeraldDeep) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Item desejado: ${listing.title} ($${"%.0f".format(listing.valueUusd)} UUSD)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(value = offerItem, onValueChange = { offerItem = it }, label = { Text("O que você oferece no escambo?") })
                OutlinedTextField(
                    value = offerValStr,
                    onValueChange = { offerValStr = it },
                    label = { Text("Valor do seu item (UUSD)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("UUSD", "CRP", "BRZ").forEach { a ->
                        FilterChip(selected = asset == a, onClick = { asset = a }, label = { Text(a, fontSize = 11.sp) })
                    }
                }
                Surface(color = EmeraldSoftTint, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = if (diff <= 0.0)
                            "Escambo Puro 100%! Nenhuma diferença financeira necessária."
                        else
                            "Diferença Escrow: $${"%.2f".format(diff)} UUSD garantidos via $asset.",
                        fontSize = 12.sp,
                        color = EmeraldDeep,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeOffer = offerItem.trim().ifBlank { "Serviço comunitário equivalente" }
                    onSubmit(safeOffer, offerVal, asset)
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRoyal, contentColor = GoldBright),
            ) { Text("Enviar via RNS Zap") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun SupportDreamDialog(
    dream: DreamEntry,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit,
) {
    var amtStr by remember { mutableStateOf("15") }
    var mode by remember { mutableStateOf("UUSD") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Semear no Sonho", fontWeight = FontWeight.Bold, color = WineRed) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(dream.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EmeraldDeep)
                OutlinedTextField(
                    value = amtStr,
                    onValueChange = { amtStr = it },
                    label = { Text("Apoio equivalente em UUSD") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("UUSD", "CRP", "Barter").forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m, fontSize = 11.sp) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm((amtStr.toDoubleOrNull() ?: 15.0).coerceAtLeast(1.0), mode) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRoyal, contentColor = GoldBright),
            ) { Text("Confirmar Apoio") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
