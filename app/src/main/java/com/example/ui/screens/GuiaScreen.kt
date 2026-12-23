package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.VenezuelaGeoData
import com.example.ui.theme.AmberModerate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.MapFaultLine
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TealSafe
import com.example.ui.theme.TealSafeContainer

private enum class GuideTab(val labelEs: String) {
    DURANTE("Durante"),
    ANTES("Mochila"),
    EMERGENCIAS("Números VE")
}

private data class GuideStep(val number: String, val title: String, val detail: String)
private data class KitItem(val id: String, val label: String, val note: String)
private data class EmergencyContact(val number: String, val label: String, val description: String)

private val duringSteps = listOf(
    GuideStep("01", "Agáchate al suelo", "Baja sobre manos y rodillas antes de que la sacudida te haga caer."),
    GuideStep("02", "Cúbrete la cabeza y cuello", "Refúgiate bajo una mesa firme o junto a una pared interior lejos de ventanas y vidrio."),
    GuideStep("03", "Sujétate con firmeza", "Mantente cubierto hasta que termine totalmente el movimiento."),
    GuideStep("04", "No uses ascensores", "Baja por escaleras con calma cuando cese el temblor y pueda haber réplicas."),
    GuideStep("05", "Si estás en la calle", "Aléjate de postes, cables eléctricos, árboles y fachadas.")
)

private val emergencyKitItems = listOf(
    KitItem("agua", "Agua potable", "Mínimo 2 litros por persona para 72 horas."),
    KitItem("comida", "Alimentos no perecederos", "Enlatados, barras energéticas y abrelatas."),
    KitItem("linterna", "Linterna y baterías", "Evita usar velas por posibles fugas de gas."),
    KitItem("botiquin", "Botiquín de primeros auxilios", "Gasas, alcohol, vendas y medicinas personales."),
    KitItem("radio", "Radio portátil a pilas", "Para escuchar boletines si falla internet o telefonía."),
    KitItem("pito", "Silbato metálico", "Permite pedir auxilio sin agotar la voz."),
    KitItem("docs", "Documentos en bolsa sellada", "Copia de cédula, seguros y contactos familiares."),
    KitItem("power", "Batería externa cargada", "Mantén tu teléfono operativo tras cortes eléctricos.")
)

private val venezuelaEmergencyNumbers = listOf(
    EmergencyContact("911", "VEN-911 Nacional", "Atención unificada de emergencias en Venezuela."),
    EmergencyContact("08007248451", "Protección Civil (0800-PCIVIL1)", "Coordinación de desastres y rescate."),
    EmergencyContact("171", "Línea de Emergencias 171", "Línea histórica regional en varios estados."),
    EmergencyContact("113", "Bomberos", "Rescate, incendios y estructuras afectadas."),
    EmergencyContact("112", "Red Nacional de Socorro", "Apoyo y atención médica de emergencia.")
)

@Composable
fun GuiaScreen(
    checkedKitItems: Set<String>,
    onToggleKitItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(GuideTab.DURANTE) }
    val context = LocalContext.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column {
                Text(
                    text = "Guía de seguridad",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Protocolos de acción rápida y contactos oficiales en Venezuela.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
        }

        // Illustrated Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_safety_kit_banner),
                    contentDescription = stringResource(R.string.cd_safety_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ObsidianBg.copy(alpha = 0.94f),
                                    ObsidianBg.copy(alpha = 0.65f),
                                    ObsidianBg.copy(alpha = 0.15f)
                                )
                            )
                        )
                )
                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "REGLA DE ORO",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberModerate
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Agáchate,\ncúbrete y sujétate",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Kit listo: ${checkedKitItems.size}/${emergencyKitItems.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TealSafe
                    )
                }
            }
        }

        // Segmented Tabs
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SlateSurface)
                    .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp)
            ) {
                GuideTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) TealSafeContainer else SlateSurface)
                            .clickable { activeTab = tab }
                            .testTag("guide_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = tab.labelEs,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) TealSafe else InkSecondary
                        )
                    }
                }
            }
        }

        when (activeTab) {
            GuideTab.DURANTE -> {
                items(duringSteps) { step ->
                    Surface(
                        color = SlateSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CrimsonAlert.copy(alpha = 0.14f))
                            ) {
                                Text(
                                    text = step.number,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = CrimsonAlert
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = step.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }

                // Venezuela Faults Context Card
                item {
                    Surface(
                        color = SlateSurfaceElevated,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MapFaultLine.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = MapFaultLine,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Principales fallas de Venezuela",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            VenezuelaGeoData.faultLines.forEach { fault ->
                                Column {
                                    Text(
                                        text = fault.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MapFaultLine
                                    )
                                    Text(
                                        text = fault.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            GuideTab.ANTES -> {
                items(emergencyKitItems, key = { it.id }) { item ->
                    val checked = checkedKitItems.contains(item.id)
                    Surface(
                        color = if (checked) TealSafeContainer else SlateSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (checked) TealSafe.copy(alpha = 0.45f) else SlateBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { onToggleKitItem(item.id) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (checked) "Listo" else "Pendiente",
                                tint = if (checked) TealSafe else InkTertiary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }
            }

            GuideTab.EMERGENCIAS -> {
                items(venezuelaEmergencyNumbers) { contact ->
                    Surface(
                        color = SlateSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                            .clickable {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.number}"))
                                context.startActivity(dialIntent)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(TealSafeContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Call,
                                    contentDescription = "Llamar ${contact.label}",
                                    tint = TealSafe,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = contact.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                            Text(
                                text = "Llamar",
                                style = MaterialTheme.typography.labelLarge,
                                color = TealSafe
                            )
                        }
                    }
                }
            }
        }
    }
}
