package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.CaravanRoute
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldRoyal
import com.example.ui.theme.EmeraldSoftTint
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLiturgical
import com.example.ui.theme.IvoryBackground
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WineRed
import com.example.ui.viewmodel.AppstolicUiData
import com.google.android.gms.location.LocationServices
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@SuppressLint("MissingPermission")
@Composable
fun WorshipMapScreen(
    data: AppstolicUiData,
    onLocationUpdated: (Double?, Double?, Boolean) -> Unit,
    onCreateCaravan: (String, String, String, String) -> Unit,
    onToggleCaravanJoin: (CaravanRoute) -> Unit,
    onOpenCaravanZap: () -> Unit,
) {
    val context = LocalContext.current
    var selectedInfo by remember {
        mutableStateOf("Toque em um Ponto de Culto ou Antena RNode para ver detalhes e caravanas.")
    }
    var showCreateCaravan by remember { mutableStateOf(false) }

    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var zoomScale by remember { mutableFloatStateOf(1f) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            try {
                LocationServices.getFusedLocationProviderClient(context).lastLocation
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            onLocationUpdated(loc.latitude, loc.longitude, false)
                        } else {
                            // Fallback coordinates if emulator has no last fix yet
                            onLocationUpdated(-23.5505, -46.6333, false)
                        }
                    }
                    .addOnFailureListener {
                        onLocationUpdated(-23.5505, -46.6333, false)
                    }
            } catch (_: SecurityException) {
                onLocationUpdated(null, null, true)
            }
        } else {
            onLocationUpdated(null, null, true)
        }
    }

    fun requestLocationOrFetch() {
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasCoarse || hasFine) {
            try {
                LocationServices.getFusedLocationProviderClient(context).lastLocation
                    .addOnSuccessListener { loc ->
                        onLocationUpdated(loc?.latitude ?: -23.5505, loc?.longitude ?: -46.6333, false)
                    }
            } catch (_: SecurityException) {
                onLocationUpdated(null, null, true)
            }
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                )
            )
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "mesh_pulse")
    val pulsePhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )
    val caravanOrbit by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "caravan_orbit",
    )

    val centerLat = data.local.userLat ?: -23.5505
    val centerLon = data.local.userLon ?: -46.6333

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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pontos de Culto, Antenas RNS & Caravanas", style = MaterialTheme.typography.headlineSmall, color = PureWhite)
                    Text(
                        text = if (data.local.userLat != null)
                            "Localização ativa (${"%.4f".format(centerLat)}, ${"%.4f".format(centerLon)}). Antenas LoRa e rotas logísticas sincronizadas."
                        else
                            "Ative sua localização para centralizar os cultos ao seu redor e visualizar as caravanas ao redor das antenas Reticulum.",
                        fontSize = 12.sp,
                        color = GoldBright,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { requestLocationOrFetch() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("activate_gps_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldLiturgical, contentColor = EmeraldDeep),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Ativar GPS", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Button(
                            onClick = { showCreateCaravan = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_caravan_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = WineRed, contentColor = GoldBright),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Caravana", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Canvas Map Interativo (Cultos + Antenas Reticulum + Caravanas Logísticas)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, GoldLiturgical, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                            .background(Color(0xFF0A241B))
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    zoomScale = (zoomScale * zoom).coerceIn(0.8f, 2.2f)
                                    panOffset = Offset(
                                        x = (panOffset.x + pan.x).coerceIn(-160f, 160f),
                                        y = (panOffset.y + pan.y).coerceIn(-120f, 120f),
                                    )
                                }
                            }
                            .pointerInput(data.worshipPoints, data.antennas) {
                                detectTapGestures { tap ->
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    val cx = w / 2f + panOffset.x
                                    val cy = h / 2f + panOffset.y
                                    val scale = (minOf(w, h) * 0.42f) * zoomScale

                                    val hitWorship = data.worshipPoints.firstOrNull { wp ->
                                        val px = cx + wp.relX * scale
                                        val py = cy + wp.relY * scale
                                        hypot(tap.x - px, tap.y - py) < 42f
                                    }
                                    if (hitWorship != null) {
                                        selectedInfo = "⛪ ${hitWorship.name} (${hitWorship.schedule}) • Cobertura RNS ativa"
                                        return@detectTapGestures
                                    }

                                    val hitAnt = data.antennas.firstOrNull { ant ->
                                        val px = cx + ant.relX * scale
                                        val py = cy + ant.relY * scale
                                        hypot(tap.x - px, tap.y - py) < 42f
                                    }
                                    if (hitAnt != null) {
                                        selectedInfo = "📡 ${hitAnt.label} (${hitAnt.frequency}, SNR ${hitAnt.snrDb}) • Caravanas orbitando"
                                    }
                                }
                            },
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val cx = w / 2f + panOffset.x
                            val cy = h / 2f + panOffset.y
                            val scale = (minOf(w, h) * 0.42f) * zoomScale

                            // Grade tática da malha
                            val gridStep = 48f
                            var gx = 0f
                            while (gx < w) {
                                drawLine(Color(0xFF144232), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                                gx += gridStep
                            }
                            var gy = 0f
                            while (gy < h) {
                                drawLine(Color(0xFF144232), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                                gy += gridStep
                            }

                            // Conexões Mesh entre Antenas Reticulum
                            for (i in data.antennas.indices) {
                                val a1 = data.antennas[i]
                                val a2 = data.antennas[(i + 1) % data.antennas.size]
                                drawLine(
                                    color = GoldLiturgical.copy(alpha = 0.45f),
                                    start = Offset(cx + a1.relX * scale, cy + a1.relY * scale),
                                    end = Offset(cx + a2.relX * scale, cy + a2.relY * scale),
                                    strokeWidth = 2.5f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                                )
                            }

                            // Antenas Reticulum + Raios LoRa + Caravanas orbitando ao redor
                            data.antennas.forEachIndexed { idx, ant ->
                                val ax = cx + ant.relX * scale
                                val ay = cy + ant.relY * scale
                                val covRadius = ant.coverageRadiusFraction * scale * 1.6f

                                // Área de cobertura LoRa
                                drawCircle(
                                    color = EmeraldVibrant.copy(alpha = 0.14f),
                                    radius = covRadius,
                                    center = Offset(ax, ay),
                                )
                                drawCircle(
                                    color = EmeraldVibrant.copy(alpha = 0.55f),
                                    radius = covRadius,
                                    center = Offset(ax, ay),
                                    style = Stroke(
                                        width = 2f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                                    ),
                                )
                                // Pulso animado
                                drawCircle(
                                    color = GoldBright.copy(alpha = (1f - pulsePhase) * 0.45f),
                                    radius = covRadius * pulsePhase,
                                    center = Offset(ax, ay),
                                    style = Stroke(width = 2f),
                                )

                                // Nó da Antena
                                drawCircle(color = EmeraldRoyal, radius = 15f, center = Offset(ax, ay))
                                drawCircle(color = GoldBright, radius = 6f, center = Offset(ax, ay))

                                // Caravana Logística girando ao redor da antena
                                val angle = caravanOrbit + idx * 2.1f
                                val carX = ax + (covRadius * 0.68f) * cos(angle)
                                val carY = ay + (covRadius * 0.68f) * sin(angle)
                                drawCircle(color = GoldBright, radius = 11f, center = Offset(carX, carY))
                                drawCircle(color = WineRed, radius = 6f, center = Offset(carX, carY))
                            }

                            // Pontos de Culto (Vermelho Vinho + Ouro)
                            data.worshipPoints.forEach { wp ->
                                val wx = cx + wp.relX * scale
                                val wy = cy + wp.relY * scale
                                drawCircle(color = WineRed, radius = 16f, center = Offset(wx, wy))
                                drawCircle(color = GoldBright, radius = 16f, center = Offset(wx, wy), style = Stroke(width = 2.5f))
                                // Cruz interna
                                drawLine(PureWhite, Offset(wx, wy - 8f), Offset(wx, wy + 8f), strokeWidth = 3f)
                                drawLine(PureWhite, Offset(wx - 6f, wy - 2f), Offset(wx + 6f, wy - 2f), strokeWidth = 3f)
                            }

                            // Pino GPS do Usuário (quando ativado)
                            if (data.local.userLat != null) {
                                drawCircle(color = PureWhite, radius = 12f, center = Offset(cx, cy))
                                drawCircle(color = EmeraldVibrant, radius = 8f, center = Offset(cx, cy))
                            }
                        }

                        Surface(
                            color = EmeraldDeep.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = "Malha RNode LoRa • Arraste/Pinça",
                                color = GoldBright,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(selectedInfo, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EmeraldDeep)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("● Cultos (${data.worshipPoints.size})", fontSize = 11.sp, color = WineRed, fontWeight = FontWeight.Bold)
                            Text("● Antenas RNS (${data.antennas.size})", fontSize = 11.sp, color = EmeraldRoyal, fontWeight = FontWeight.Bold)
                            Text("● Caravanas (${data.caravans.size})", fontSize = 11.sp, color = Color(0xFFB45309), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Lista de Caravanas Logísticas ao Redor das Antenas
        item {
            Text(
                text = "Caravanas Logísticas ao Redor das Antenas",
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldDeep,
            )
        }

        items(data.caravans, key = { it.id }) { caravan ->
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderWarm, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = WineRed)
                            Text(caravan.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = EmeraldDeep)
                        }
                        Surface(color = EmeraldSoftTint, shape = RoundedCornerShape(99.dp)) {
                            Text(
                                text = "${caravan.seatsAvailable} vagas",
                                color = EmeraldRoyal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text("Antena: ${caravan.antennaLabel}  •  Culto: ${caravan.worshipPoint}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = WineRed)
                    Text(caravan.logisticsSummary, fontSize = 13.sp, color = MutedSlate)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onToggleCaravanJoin(caravan) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (caravan.joined) IvoryBackground else EmeraldRoyal,
                                contentColor = if (caravan.joined) EmeraldDeep else GoldBright,
                            ),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(if (caravan.joined) "✓ Na Caravana" else "Entrar na Caravana", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenCaravanZap,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("Zap RNS", fontSize = 12.sp, color = WineRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showCreateCaravan) {
        CreateCaravanDialog(
            onDismiss = { showCreateCaravan = false },
            onCreate = { name, antenna, worship, logistics ->
                onCreateCaravan(name, antenna, worship, logistics)
                showCreateCaravan = false
            },
        )
    }
}

@Composable
private fun CreateCaravanDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var antenna by remember { mutableStateOf("RNode-01 Central") }
    var worship by remember { mutableStateOf("Templo Central Atos 2") }
    var logistics by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Nova Caravana Logística", fontWeight = FontWeight.Bold, color = EmeraldDeep) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome da Caravana") })
                OutlinedTextField(value = antenna, onValueChange = { antenna = it }, label = { Text("Antena Reticulum") })
                OutlinedTextField(value = worship, onValueChange = { worship = it }, label = { Text("Ponto de Culto") })
                OutlinedTextField(value = logistics, onValueChange = { logistics = it }, label = { Text("Logística (Vagas + Fretes Barter)") })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length >= 2 && logistics.trim().length >= 2) {
                        onCreate(name, antenna, worship, logistics)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRoyal, contentColor = GoldBright),
            ) { Text("Ativar Rota") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
