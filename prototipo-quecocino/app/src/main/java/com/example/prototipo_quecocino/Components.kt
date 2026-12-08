package com.example.prototipo_quecocino

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.prototipo_quecocino.ui.theme.*

enum class TabPrincipal { INICIO, DESPENSA, RECETAS, FAVORITOS, PERFIL }

/**
 * Muestra la foto del ingrediente si existe en recursos locales, o su emoji específico por nombre.
 */
@Composable
fun IconoIngrediente(
    nombre: String,
    categoria: String,
    imageSize: Dp,
    emojiSize: TextUnit,
    modifier: Modifier = Modifier
) {
    val res = drawableIngrediente(nombre)
    if (res != null) {
        Image(
            painter = painterResource(res),
            contentDescription = nombre,
            modifier = modifier.size(imageSize),
            contentScale = ContentScale.Fit
        )
    } else {
        Text(
            text = emojiIngrediente(nombre, categoria),
            fontSize = emojiSize,
            modifier = modifier
        )
    }
}

/**
 * Muestra la foto de la receta cuando corresponde al platillo, o un fondo ilustrado único por tipo de receta.
 */
@Composable
fun ImagenReceta(
    receta: Receta,
    modifier: Modifier = Modifier,
    tamanoEmoji: TextUnit = 46.sp,
    tamanoPlato: Dp = 76.dp
) {
    val res = drawableRecetaEspecifico(receta.imagenKey, receta.titulo, receta.categoria)
    if (res != null) {
        Image(
            painter = painterResource(res),
            contentDescription = receta.titulo,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        val estilo = estiloFallbackReceta(receta.titulo, receta.categoria)
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    colors = listOf(Color(estilo.fondoInicioHex), Color(estilo.fondoFinHex))
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(tamanoPlato)
                    .clip(CircleShape)
                    .background(Color(estilo.platoHex).copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = estilo.emoji, fontSize = tamanoEmoji)
            }
        }
    }
}

fun pastelIngrediente(index: Int): Color = when (index % 4) {
    0 -> Color(0xFFFEE4C9)
    1 -> Color(0xFFFFECD9)
    2 -> Color(0xFFE7EEDB)
    else -> Color(0xFFEFF3E4)
}

@Composable
fun BotonVolverCircular(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Blanco,
        shadowElevation = 4.dp,
        modifier = modifier.size(42.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Regresar",
                tint = TextoPrincipal,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

/**
 * Encabezado curvo verde claro (#A8CC91) usado en Perfil, Mis datos, Notificaciones, Respaldos y MembresÃ­a.
 */
@Composable
fun EncabezadoCurvoVerde(
    titulo: String,
    onVolver: (() -> Unit)? = null,
    alto: Int = 150,
    trailing: @Composable (() -> Unit)? = null,
    contenidoCentro: @Composable (BoxScope.() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(alto.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.72f)
                quadraticTo(w * 0.5f, h * 1.08f, 0f, h * 0.72f)
                close()
            }
            drawPath(path = path, color = VerdeClaro)
        }

        if (onVolver != null) {
            BotonVolverCircular(
                onClick = onVolver,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 20.dp, top = 16.dp)
            )
        }

        if (titulo.isNotBlank()) {
            Text(
                text = titulo,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextoPrincipal,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 22.dp)
            )
        }

        if (trailing != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 20.dp, top = 16.dp)
            ) {
                trailing()
            }
        }

        if (contenidoCentro != null) {
            contenidoCentro()
        }
    }
}

@Composable
fun CampoFigma(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    tipo: KeyboardType = KeyboardType.Text,
    secreto: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Blanco,
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = valor,
            onValueChange = onCambio,
            enabled = enabled,
            singleLine = true,
            placeholder = { Text(etiqueta, color = VerdePrincipal.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold) },
            leadingIcon = { Icon(icono, contentDescription = null, tint = VerdePrincipal) },
            keyboardOptions = KeyboardOptions(keyboardType = tipo),
            visualTransformation = if (secreto) PasswordVisualTransformation() else VisualTransformation.None,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Blanco,
                unfocusedContainerColor = Blanco,
                disabledContainerColor = Blanco,
                focusedBorderColor = VerdePrincipal,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                focusedTextColor = TextoPrincipal,
                unfocusedTextColor = TextoPrincipal
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Barra inferior de 5 pestaÃ±as idÃ©ntica al componente MenÃº de Figma.
 */
@Composable
fun QueCocinoBottomBar(
    tabActual: TabPrincipal,
    onSelectTab: (TabPrincipal) -> Unit
) {
    Surface(
        color = FondoPrincipal,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(68.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTabItem(
                selected = tabActual == TabPrincipal.INICIO,
                icon = if (tabActual == TabPrincipal.INICIO) Icons.Filled.Home else Icons.Outlined.Home,
                label = "Inicio",
                onClick = { onSelectTab(TabPrincipal.INICIO) }
            )
            BottomTabItem(
                selected = tabActual == TabPrincipal.DESPENSA,
                icon = Icons.AutoMirrored.Outlined.ListAlt,
                label = "Despensa",
                onClick = { onSelectTab(TabPrincipal.DESPENSA) }
            )
            BottomTabItem(
                selected = tabActual == TabPrincipal.RECETAS,
                icon = Icons.Filled.Search,
                label = "Recetas",
                onClick = { onSelectTab(TabPrincipal.RECETAS) }
            )
            BottomTabItem(
                selected = tabActual == TabPrincipal.FAVORITOS,
                icon = if (tabActual == TabPrincipal.FAVORITOS) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                label = "Favoritos",
                onClick = { onSelectTab(TabPrincipal.FAVORITOS) }
            )
            BottomTabItem(
                selected = tabActual == TabPrincipal.PERFIL,
                icon = if (tabActual == TabPrincipal.PERFIL) Icons.Filled.Person else Icons.Outlined.Person,
                label = "Perfil",
                onClick = { onSelectTab(TabPrincipal.PERFIL) }
            )
        }
    }
}

@Composable
private fun BottomTabItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = VerdePrincipal,
            modifier = Modifier.size(25.dp)
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) VerdePrincipal else Color.Transparent)
        )
    }
}

/**
 * Tarjeta de receta de Figma (Recetas/Buscador y Favoritos).
 */
@Composable
fun TarjetaRecetaCard(
    receta: Receta,
    onClick: () -> Unit,
    onToggleFavorito: (() -> Unit)? = null,
    mostrarDisponibilidad: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Blanco,
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Column(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                ImagenReceta(
                    receta = receta,
                    modifier = Modifier.fillMaxSize(),
                    tamanoEmoji = 44.sp,
                    tamanoPlato = 74.dp
                )

                if (receta.premium) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = Amarillo,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = TextoPrincipal,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Premium",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextoPrincipal
                            )
                        }
                    }
                }

                if (onToggleFavorito != null) {
                    Surface(
                        onClick = onToggleFavorito,
                        shape = CircleShape,
                        color = Blanco,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (receta.esFavorita) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favorito",
                                tint = if (receta.esFavorita) RojoDetalle else VerdePrincipal,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = receta.titulo,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextoPrincipal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = TextoSecundario,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("${receta.tiempoMin} min", fontSize = 11.sp, color = TextoSecundario, fontWeight = FontWeight.SemiBold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.SignalCellularAlt,
                            contentDescription = null,
                            tint = TextoSecundario,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(receta.dificultad, fontSize = 11.sp, color = TextoSecundario, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (mostrarDisponibilidad) {
                    val tienesTodo = receta.faltanCount == 0
                    val bg = if (tienesTodo) VerdeChip else Amarillo.copy(alpha = 0.35f)
                    val fg = if (tienesTodo) VerdePrincipal else Color(0xFF9E6B00)
                    val textoDisp = when {
                        tienesTodo -> "Tienes todo"
                        receta.faltanCount == 1 -> "Te falta 1"
                        else -> "Te faltan ${receta.faltanCount}"
                    }
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = bg
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(fg)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(textoDisp, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = fg)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Aviso visual profesional para fallos de servicios en la nube (TiDB / MongoDB).
 */
@Composable
fun BannerFalloServicio(
    mensaje: String,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFFFF3E0),
        border = BorderStroke(1.dp, Naranja.copy(alpha = 0.5f)),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = Naranja,
                modifier = Modifier.size(38.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Servicio temporalmente no disponible",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextoPrincipal,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onReintentar,
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal)
            ) {
                Text(
                    text = "Reintentar conexión",
                    color = Blanco,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

