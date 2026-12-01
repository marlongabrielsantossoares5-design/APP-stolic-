package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CommunityEntity
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldRoyal
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLiturgical
import com.example.ui.theme.IvoryBackground
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WineDeep
import com.example.ui.theme.WineRed
import com.example.ui.viewmodel.AppstolicUiData

@Composable
fun CommunitiesScreen(
    data: AppstolicUiData,
    onCreateEntity: (type: String, name: String, category: String, description: String) -> Unit,
    onToggleJoin: (CommunityEntity) -> Unit,
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = remember(data.entities, selectedFilter) {
        if (selectedFilter == "ALL") data.entities
        else data.entities.filter { it.entityType == selectedFilter }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IvoryBackground),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, GoldLiturgical, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.horizontalGradient(listOf(EmeraldDeep, WineRed)))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Perfis Comuns, Páginas e Grupos",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhite,
                    )
                    Text(
                        text = "Crie seu perfil de família, páginas ministeriais ou lojas Barter e grupos de células ou caravanas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GoldBright,
                    )
                    Button(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("create_entity_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldLiturgical, contentColor = EmeraldDeep),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" Criar Perfil / Página / Grupo", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val filters = listOf(
                    "ALL" to "Todos",
                    "PERFIL" to "Perfis Comuns",
                    "PAGINA" to "Páginas",
                    "GRUPO" to "Grupos & Células",
                )
                items(filters) { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldRoyal,
                            selectedLabelColor = GoldBright,
                        ),
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { entity ->
            EntityCard(
                entity = entity,
                onToggleJoin = { onToggleJoin(entity) },
            )
        }
    }

    if (showCreateDialog) {
        CreateEntityDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { type, name, cat, desc ->
                onCreateEntity(type, name, cat, desc)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun EntityCard(
    entity: CommunityEntity,
    onToggleJoin: () -> Unit,
) {
    val (typeLabel, icon, headerBrush) = when (entity.entityType) {
        "PERFIL" -> Triple("PERFIL COMUM", Icons.Default.Person, Brush.horizontalGradient(listOf(EmeraldRoyal, EmeraldDeep)))
        "PAGINA" -> Triple("PÁGINA", Icons.Default.Campaign, Brush.horizontalGradient(listOf(WineRed, WineDeep)))
        else -> Triple("GRUPO / CÉLULA", Icons.Default.Groups, Brush.horizontalGradient(listOf(EmeraldDeep, WineRed)))
    }

    val actionText = when {
        entity.id == "self_profile" -> "Seu Perfil Ativo"
        entity.entityType == "PERFIL" -> if (entity.joined) "✓ Irmão Adicionado" else "+ Adicionar Irmão"
        entity.entityType == "PAGINA" -> if (entity.joined) "✓ Seguindo Página" else "+ Seguir Página"
        else -> if (entity.joined) "✓ Participando" else "+ Participar do Grupo"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GoldLiturgical.copy(alpha = 0.5f), RoundedCornerShape(18.dp)),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBrush)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(icon, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                        Text(typeLabel, color = GoldBright, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text("${entity.memberCount} conexões", color = PureWhite, fontSize = 11.sp)
                }
            }

            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(entity.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = EmeraldDeep)
                Surface(color = IvoryBackground, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = entity.category,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WineRed,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(entity.description, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                Spacer(modifier = Modifier.height(4.dp))
                if (entity.joined) {
                    OutlinedButton(
                        onClick = onToggleJoin,
                        enabled = entity.id != "self_profile",
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(actionText, color = EmeraldRoyal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                } else {
                    Button(
                        onClick = onToggleJoin,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = WineRed, contentColor = GoldBright),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(actionText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateEntityDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String) -> Unit,
) {
    var selectedType by remember { mutableStateOf("GRUPO") }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Criar Novo Espaço", fontWeight = FontWeight.Bold, color = EmeraldDeep) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PERFIL" to "Perfil", "PAGINA" to "Página", "GRUPO" to "Grupo").forEach { (type, label) ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(label, fontSize = 11.sp) },
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Categoria / Ministério") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Propósito / Descrição") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length >= 2 && category.trim().length >= 2 && description.trim().length >= 2) {
                        onCreate(selectedType, name, category, description)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRoyal, contentColor = GoldBright),
            ) {
                Text("Criar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = MutedSlate)
            }
        },
    )
}
