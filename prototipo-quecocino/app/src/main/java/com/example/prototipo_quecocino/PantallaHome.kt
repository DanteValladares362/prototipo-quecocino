package com.example.prototipo_quecocino

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.prototipo_quecocino.ui.theme.*

@Composable
fun PantallaHome(
    nombreUsuario: String,
    noLeidas: Int,
    despensa: List<IngredienteDespensa>,
    errorDespensa: String? = null,
    recetasRecomendadas: List<Receta>,
    onIrNotificaciones: () -> Unit,
    onIrPerfil: () -> Unit,
    onIrBuscador: () -> Unit,
    onIrEscaner: () -> Unit,
    onIrDespensa: (soloCaducar: Boolean) -> Unit,
    onAbrirIngrediente: (IngredienteDespensa) -> Unit,
    onAbrirReceta: (Receta) -> Unit,
    onToggleFavorito: (Receta) -> Unit
) {
    val primerNombre = nombreUsuario.trim().substringBefore(" ").ifBlank { "Chef" }
    val porCaducar = if (errorDespensa == null) {
        despensa.firstOrNull { it.diasRestantes != null && it.diasRestantes <= 2 }
    } else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Encabezado con saludo, campana y avatar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "¡Hola, $primerNombre!",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextoPrincipal
                    )
                    Text(
                        text = "¿Qué vamos a cocinar hoy?",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextoPrincipal.copy(alpha = 0.8f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onIrNotificaciones),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.NotificationsNone,
                            contentDescription = "Notificaciones",
                            tint = VerdePrincipal,
                            modifier = Modifier.size(28.dp)
                        )
                        if (noLeidas > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(VerdePrincipal)
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Image(
                        painter = painterResource(R.drawable.avatar_usuario),
                        contentDescription = "Perfil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onIrPerfil)
                    )
                }
            }
        }

        // Barra "Buscar recetas..."
        item {
            Surface(
                onClick = onIrBuscador,
                shape = RoundedCornerShape(30.dp),
                color = Blanco,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = TextoSecundario)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Buscar recetas...",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextoPrincipal.copy(alpha = 0.7f)
                    )
                }
            }
        }

        // Hero card: "¿Qué tienes en tu refrigerador?"
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(VerdePrincipal)
                    .padding(18.dp)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "¿Qué tienes en tu refrigerador?",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Blanco,
                                lineHeight = 24.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Escanea y descubre recetas con tus ingredientes",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Blanco.copy(alpha = 0.85f)
                            )
                        }
                        Image(
                            painter = painterResource(R.drawable.ilustracion_refri),
                            contentDescription = null,
                            modifier = Modifier
                                .size(116.dp)
                                .rotate(6f),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Surface(
                        onClick = onIrEscaner,
                        shape = RoundedCornerShape(15.dp),
                        color = FondoPrincipal.copy(alpha = 0.78f),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_camara_verde),
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                contentScale = ContentScale.Fit
                            )
                            Spacer(Modifier.width(14.dp))
                            Text(
                                "Escanear\nmi refrigerador",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = VerdeOscuro,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }

        // Tu despensa
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tu despensa", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onIrDespensa(false) }
                ) {
                    Text("Ver todo", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextoPrincipal.copy(alpha = 0.8f))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextoPrincipal)
                }
            }
            Spacer(Modifier.height(10.dp))

            if (errorDespensa != null) {
                Surface(
                    onClick = { onIrDespensa(false) },
                    shape = RoundedCornerShape(16.dp),
                    color = Blanco,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Servicio temporalmente no disponible.",
                        color = TextoSecundario,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else if (despensa.isEmpty()) {
                Surface(
                    onClick = { onIrDespensa(false) },
                    shape = RoundedCornerShape(16.dp),
                    color = Blanco,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Tu despensa está vacía. Toca aquí para agregar o escanear ingredientes.",
                        color = TextoSecundario,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(despensa.take(8)) { idx, ing ->
                        TarjetaIngredienteHome(
                            ingrediente = ing,
                            fondoColor = pastelIngrediente(idx),
                            onClick = { onAbrirIngrediente(ing) }
                        )
                    }
                }
            }
        }

        // Banner amarillo original de ingrediente por caducar
        if (porCaducar != null) {
            item {
                val textoCaducidad = when {
                    porCaducar.diasRestantes == null -> "Caduca pronto"
                    porCaducar.diasRestantes < 0 -> "Caducó ${porCaducar.caducidad?.take(10).orEmpty()}"
                    porCaducar.diasRestantes == 0 -> "Caduca hoy"
                    porCaducar.diasRestantes == 1 -> "Caduca mañana"
                    else -> "Caduca en ${porCaducar.diasRestantes} días"
                }
                Surface(
                    onClick = { onIrDespensa(true) },
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFF6DF8E),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = Color(0xFFD9822B),
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = porCaducar.nombre,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextoPrincipal
                            )
                            Text(
                                text = textoCaducidad,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RojoAlerta
                            )
                        }
                        Surface(
                            onClick = { onIrDespensa(true) },
                            shape = RoundedCornerShape(20.dp),
                            color = Blanco,
                            shadowElevation = 2.dp
                        ) {
                            Text(
                                text = "Ver más",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextoPrincipal,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Recetas recomendadas
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recetas recomendadas", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onIrBuscador)
                ) {
                    Text("Ver todo", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextoPrincipal.copy(alpha = 0.8f))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextoPrincipal)
                }
            }
            Spacer(Modifier.height(10.dp))

            if (recetasRecomendadas.isEmpty()) {
                Text(
                    "Servicio temporalmente no disponible.",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(recetasRecomendadas) { _, receta ->
                        TarjetaRecetaCard(
                            receta = receta,
                            onClick = { onAbrirReceta(receta) },
                            onToggleFavorito = { onToggleFavorito(receta) },
                            modifier = Modifier.width(175.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaIngredienteHome(
    ingrediente: IngredienteDespensa,
    fondoColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = fondoColor,
        modifier = Modifier.width(96.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconoIngrediente(
                nombre = ingrediente.nombre,
                categoria = ingrediente.categoria,
                imageSize = 44.dp,
                emojiSize = 32.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = ingrediente.nombre,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextoPrincipal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "(${ingrediente.cantidad})",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextoSecundario,
                maxLines = 1
            )
        }
    }
}


