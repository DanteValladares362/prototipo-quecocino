package com.example.prototipo_quecocino

import android.widget.Toast
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.prototipo_quecocino.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class FiltrosRecetas(
    val categoria: String = "Todas",
    val tiempo: String = "",
    val dificultad: String = "Todas",
    val disponibilidad: String = "todas"
) {
    val activosCount: Int
        get() = listOf(
            categoria != "Todas",
            tiempo.isNotBlank(),
            dificultad != "Todas",
            disponibilidad != "todas"
        ).count { it }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaRecetas(
    recetas: List<Receta>,
    errorServicio: String? = null,
    onReintentar: () -> Unit = {},
    query: String,
    filtros: FiltrosRecetas,
    cargando: Boolean,
    onCambioQuery: (String) -> Unit,
    onCambioFiltros: (FiltrosRecetas) -> Unit,
    onAbrirReceta: (Receta) -> Unit,
    onToggleFavorito: (Receta) -> Unit
) {
    var mostrarPanelFiltros by remember { mutableStateOf(false) }

    val categoriasRapidas = listOf("Todas", "Desayunos", "Comidas", "Cenas", "Ensaladas", "Postres", "Sopas")
    val puedesPreparar = remember(recetas) { recetas.filter { it.faltanCount == 0 } }
    val faltanPocos = remember(recetas) { recetas.filter { it.faltanCount > 0 } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
    ) {
        // Header verde de Recetas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                .background(VerdePrincipal)
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            Text(
                "Recetas",
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Blanco
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Buscador + botón de filtros
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = Blanco,
                    shadowElevation = 4.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onCambioQuery,
                        singleLine = true,
                        placeholder = { Text("Buscar recetas...", fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextoSecundario) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Blanco,
                            unfocusedContainerColor = Blanco
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                BadgedBox(
                    badge = {
                        if (filtros.activosCount > 0) {
                            Badge(containerColor = VerdePrincipal) {
                                Text("${filtros.activosCount}", color = Blanco)
                            }
                        }
                    }
                ) {
                    Surface(
                        onClick = { mostrarPanelFiltros = true },
                        shape = RoundedCornerShape(22.dp),
                        color = Blanco,
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(width = 52.dp, height = 46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Tune, contentDescription = "Filtros", tint = VerdePrincipal)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categoriasRapidas) { cat ->
                    val seleccionada = filtros.categoria == cat
                    Surface(
                        onClick = { onCambioFiltros(filtros.copy(categoria = cat)) },
                        shape = RoundedCornerShape(50.dp),
                        color = if (seleccionada) VerdePrincipal else Separador
                    ) {
                        Text(
                            cat,
                            color = if (seleccionada) Blanco else TextoPrincipal,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            if (cargando) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VerdePrincipal)
                }
            } else if (errorServicio != null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    BannerFalloServicio(
                        mensaje = errorServicio,
                        onReintentar = onReintentar
                    )
                }
            } else if (recetas.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Outlined.SearchOff, contentDescription = null, tint = TextoSecundario, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No encontramos recetas con esos filtros", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextoPrincipal, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = {
                        onCambioQuery("")
                        onCambioFiltros(FiltrosRecetas())
                    }) {
                        Text("Limpiar filtros", color = VerdePrincipal, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    if (puedesPreparar.isNotEmpty()) {
                        item {
                            Text("Puedes preparar ahora:", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                            Spacer(Modifier.height(10.dp))
                            GridParesRecetas(puedesPreparar, onAbrirReceta, onToggleFavorito)
                        }
                    }
                    if (faltanPocos.isNotEmpty()) {
                        item {
                            Text("Te faltan pocos ingredientes:", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                            Spacer(Modifier.height(10.dp))
                            GridParesRecetas(faltanPocos, onAbrirReceta, onToggleFavorito)
                        }
                    }
                }
            }
        }
    }

    if (mostrarPanelFiltros) {
        PanelFiltrosBottomSheet(
            filtrosActuales = filtros,
            onDismiss = { mostrarPanelFiltros = false },
            onAplicar = { nuevos ->
                mostrarPanelFiltros = false
                onCambioFiltros(nuevos)
            }
        )
    }
}

@Composable
private fun GridParesRecetas(
    lista: List<Receta>,
    onAbrirReceta: (Receta) -> Unit,
    onToggleFavorito: (Receta) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        lista.chunked(2).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                fila.forEach { receta ->
                    TarjetaRecetaCard(
                        receta = receta,
                        onClick = { onAbrirReceta(receta) },
                        onToggleFavorito = { onToggleFavorito(receta) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (fila.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PanelFiltrosBottomSheet(
    filtrosActuales: FiltrosRecetas,
    onDismiss: () -> Unit,
    onAplicar: (FiltrosRecetas) -> Unit
) {
    var draft by remember { mutableStateOf(filtrosActuales) }
    val categorias = listOf("Todas", "Desayunos", "Comidas", "Cenas", "Ensaladas", "Postres", "Sopas")
    val tiempos = listOf("" to "Cualquiera", "<15" to "Menos de 15 min", "15-30" to "De 15 a 30 min", "30-60" to "De 30 a 60 min", ">60" to "Más de 60 min")
    val dificultades = listOf("Todas", "Fácil", "Intermedia", "Difícil")
    val disponibilidades = listOf(
        Triple("tengo_todo", "Tengo todos los ingredientes", "Recetas que puedes preparar ya"),
        Triple("faltan_pocos", "Me faltan pocos ingredientes", "Te faltan 1 o 2 ingredientes"),
        Triple("coincide", "Coincide con alguno de mis ingredientes", "Todas las recetas que usan algo de tu despensa"),
        Triple("todas", "Mostrar todas", "Todo el catálogo disponible")
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = FondoPantalla
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Filtrar recetas", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Cerrar") }
            }

            Text("Categoría", fontWeight = FontWeight.Bold, color = TextoPrincipal)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categorias.forEach { cat ->
                    val sel = draft.categoria == cat
                    FilterChip(
                        selected = sel,
                        onClick = { draft = draft.copy(categoria = cat) },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VerdePrincipal,
                            selectedLabelColor = Blanco,
                            containerColor = Blanco
                        )
                    )
                }
            }

            Text("Tiempo de preparación", fontWeight = FontWeight.Bold, color = TextoPrincipal)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tiempos.forEach { (clave, lbl) ->
                    val sel = draft.tiempo == clave
                    FilterChip(
                        selected = sel,
                        onClick = { draft = draft.copy(tiempo = clave) },
                        label = { Text(lbl) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VerdePrincipal,
                            selectedLabelColor = Blanco,
                            containerColor = Blanco
                        )
                    )
                }
            }

            Text("Dificultad", fontWeight = FontWeight.Bold, color = TextoPrincipal)
            Surface(shape = RoundedCornerShape(30.dp), color = Blanco, shadowElevation = 2.dp) {
                Row(Modifier.fillMaxWidth().padding(4.dp)) {
                    dificultades.forEach { dif ->
                        val sel = draft.dificultad == dif
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (sel) VerdePrincipal else Color.Transparent)
                                .clickable { draft = draft.copy(dificultad = dif) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                dif,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (sel) Blanco else TextoPrincipal
                            )
                        }
                    }
                }
            }

            Text("Disponibilidad de ingredientes", fontWeight = FontWeight.Bold, color = TextoPrincipal)
            disponibilidades.forEach { (clave, titulo, sub) ->
                val sel = draft.disponibilidad == clave
                Surface(
                    onClick = { draft = draft.copy(disponibilidad = clave) },
                    shape = RoundedCornerShape(16.dp),
                    color = Blanco,
                    border = if (sel) BorderStroke(1.8.dp, VerdePrincipal) else null,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = sel,
                            onClick = { draft = draft.copy(disponibilidad = clave) },
                            colors = RadioButtonDefaults.colors(selectedColor = VerdePrincipal)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(titulo, fontWeight = FontWeight.SemiBold, color = TextoPrincipal, fontSize = 14.sp)
                            Text(sub, color = TextoSecundario, fontSize = 12.sp)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { draft = FiltrosRecetas() },
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Separador),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Limpiar filtros", color = TextoPrincipal, fontWeight = FontWeight.SemiBold) }

                Button(
                    onClick = { onAplicar(draft) },
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Aplicar filtros", color = Blanco, fontWeight = FontWeight.SemiBold) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun PantallaDetalleReceta(
    receta: Receta,
    esUsuarioPremium: Boolean,
    onVolver: () -> Unit,
    onToggleFavorito: () -> Unit,
    onEmpezarCocinar: () -> Unit,
    onIrPremium: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize().background(FondoPantalla)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 100.dp)
        ) {
            // Foto principal con botones flotantes Regresar y Favorito
            Box(modifier = Modifier.fillMaxWidth().height(250.dp)) {
                ImagenReceta(
                    receta = receta,
                    modifier = Modifier.fillMaxSize(),
                    tamanoEmoji = 82.sp,
                    tamanoPlato = 136.dp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BotonVolverCircular(onClick = onVolver)
                    Surface(
                        onClick = onToggleFavorito,
                        shape = CircleShape,
                        color = Blanco,
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (receta.esFavorita) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favorito",
                                tint = RojoDetalle
                            )
                        }
                    }
                }
            }

            // Contenido redondeado
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-24).dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(FondoPantalla)
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(receta.titulo, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)

                if (receta.caducanPronto.isNotEmpty()) {
                    Surface(shape = RoundedCornerShape(50.dp), color = VerdeSuave) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VerdeOscuro, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Recomendada por IA para usar tu ${receta.caducanPronto.first().nombre.lowercase()}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = VerdeOscuro
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChipDetalle(Icons.Outlined.Schedule, "${receta.tiempoMin} min")
                    ChipDetalle(Icons.Outlined.LocalFireDepartment, receta.dificultad)
                    ChipDetalle(Icons.Outlined.Group, "${receta.porciones} porciones")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ingredientes", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                    Text(
                        "${receta.tienenCount} de ${receta.totalIngredientes} en tu despensa",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = VerdePrincipal
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Blanco,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        receta.ingredientes.forEachIndexed { idx, ing ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !ing.disponible) {
                                        scope.launch {
                                            ApiClient.agregarAListaCompras(ing.nombre, "${ing.cantidad} ${ing.unidad}")
                                                .onSuccess { Toast.makeText(context, "${ing.nombre} agregado a tu lista", Toast.LENGTH_SHORT).show() }
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (ing.disponible) VerdePrincipal else Naranja,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (ing.disponible) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = Blanco, modifier = Modifier.size(15.dp))
                                        } else {
                                            Text("!", color = Blanco, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                        }
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(ing.nombre, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextoPrincipal)
                                    if (ing.disponible && ing.diasCaducidad != null && ing.diasCaducidad <= 3) {
                                        Text("Caduca en ${ing.diasCaducidad} días", fontSize = 11.sp, color = RojoAlerta, fontWeight = FontWeight.SemiBold)
                                    } else if (!ing.disponible) {
                                        Text("Te falta · toca para agregar a tu lista", fontSize = 11.sp, color = Naranja, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Text("${ing.cantidad} ${ing.unidad}", fontSize = 13.sp, color = TextoSecundario, fontWeight = FontWeight.Medium)
                            }
                            if (idx < receta.ingredientes.lastIndex) {
                                HorizontalDivider(color = Separador)
                            }
                        }
                    }
                }
            }
        }

        // Botón inferior fijo
        Surface(
            color = Blanco,
            shadowElevation = 10.dp,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        ) {
            val bloqueada = receta.premium && !esUsuarioPremium
            Button(
                onClick = if (bloqueada) onIrPremium else onEmpezarCocinar,
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (bloqueada) Amarillo else VerdePrincipal),
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(
                    if (bloqueada) Icons.Filled.WorkspacePremium else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = if (bloqueada) TextoPrincipal else Blanco
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (bloqueada) "Desbloquear con Premium" else "Empezar a cocinar",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (bloqueada) TextoPrincipal else Blanco
                )
            }
        }
    }
}

@Composable
private fun ChipDetalle(icono: androidx.compose.ui.graphics.vector.ImageVector, texto: String) {
    Surface(shape = RoundedCornerShape(50.dp), color = Separador) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(icono, contentDescription = null, tint = TextoPrincipal, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(texto, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextoPrincipal)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaPasoReceta(
    receta: Receta,
    onSalir: () -> Unit,
    onTerminar: (ResumenRecetaTerminada) -> Unit
) {
    val pasos = if (receta.pasos.isNotEmpty()) receta.pasos else listOf(
        PasoReceta(1, "Prepara los ingredientes", "Reúne y prepara todos los ingredientes indicados.", receta.ingredientes.map { it.nombre }, receta.tiempoMin * 60, "medio")
    )
    var indice by remember { mutableIntStateOf(0) }
    val paso = pasos[indice]
    val scope = rememberCoroutineScope()
    var finalizando by remember { mutableStateOf(false) }

    var segundosRestantes by remember(indice) { mutableIntStateOf(paso.temporizadorSeg) }
    var corriendo by remember(indice) { mutableStateOf(false) }

    LaunchedEffect(corriendo, indice) {
        while (corriendo && segundosRestantes > 0) {
            delay(1000)
            segundosRestantes -= 1
        }
        if (segundosRestantes == 0) corriendo = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BotonVolverCircular(onClick = { if (indice > 0) indice-- else onSalir() })
            Text(
                receta.titulo,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextoPrincipal,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            Surface(onClick = onSalir, shape = CircleShape, color = Blanco, shadowElevation = 4.dp, modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = "Salir", tint = TextoPrincipal)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Paso ${indice + 1} de ${pasos.size}", fontWeight = FontWeight.ExtraBold, color = VerdePrincipal, fontSize = 14.sp)
            Text("≈ ${(pasos.size - indice) * 4} min restantes", color = TextoSecundario, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (indice + 1).toFloat() / pasos.size.toFloat() },
            color = VerdePrincipal,
            trackColor = Separador,
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(10.dp))
        )

        Spacer(Modifier.height(16.dp))
        val mostrarHervirPasta = indice == 0 && esPasoHervirPasta(receta.titulo, paso.titulo, paso.descripcion)
        if (mostrarHervirPasta) {
            Image(
                painter = painterResource(R.drawable.paso_hervir_pasta),
                contentDescription = paso.titulo,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
        } else {
            ImagenReceta(
                receta = receta,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
                    .clip(RoundedCornerShape(24.dp)),
                tamanoEmoji = 68.sp,
                tamanoPlato = 112.dp
            )
        }

        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(VerdePrincipal),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${paso.orden}", color = Blanco, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                }
                Spacer(Modifier.width(12.dp))
                Text(paso.titulo, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
            }

            Text(paso.descripcion, fontSize = 16.sp, lineHeight = 23.sp, color = TextoPrincipal)

            if (paso.necesitas.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Necesitas:", color = TextoSecundario, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterVertically))
                    paso.necesitas.forEach { ing ->
                        Surface(shape = RoundedCornerShape(50.dp), color = VerdeSuave) {
                            Text(ing, color = VerdeOscuro, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                        }
                    }
                }
            }

            if (paso.temporizadorSeg > 0) {
                val mins = segundosRestantes / 60
                val secs = segundosRestantes % 60
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Amarillo,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = CircleShape, color = Blanco, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Timer, contentDescription = null, tint = TextoPrincipal)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("%02d:%02d min".format(mins, secs), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                            Text("Fuego ${paso.fuego}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextoPrincipal)
                        }
                        Surface(
                            onClick = { corriendo = !corriendo },
                            shape = RoundedCornerShape(50.dp),
                            color = Blanco
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Icon(
                                    if (corriendo) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = VerdePrincipal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (corriendo) "Pausar" else "Iniciar",
                                    color = VerdePrincipal,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        val esUltimo = indice == pasos.lastIndex
        Button(
            onClick = {
                if (!esUltimo) {
                    indice += 1
                } else {
                    scope.launch {
                        finalizando = true
                        ApiClient.finalizarReceta(receta.id, 5, receta.tiempoMin)
                            .onSuccess { onTerminar(it) }
                            .onFailure {
                                onTerminar(
                                    ResumenRecetaTerminada("¡Buen provecho!", receta.titulo, receta.tiempoMin, emptyList(), emptyList())
                                )
                            }
                        finalizando = false
                    }
                }
            },
            enabled = !finalizando,
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text(
                if (finalizando) "Actualizando despensa..." else if (esUltimo) "Finalizar receta" else "Siguiente  >",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = Blanco
            )
        }
    }
}

@Composable
fun PantallaRecetaTerminada(
    resumen: ResumenRecetaTerminada,
    onIrFavoritos: () -> Unit,
    onIrRecetas: () -> Unit
) {
    var estrellas by remember { mutableIntStateOf(4) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EncabezadoCurvoVerde(titulo = "¡Receta terminada!", alto = 135)

        Box(
            modifier = Modifier
                .offset(y = (-34).dp)
                .size(110.dp)
                .clip(CircleShape)
                .background(VerdePrincipal),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = Blanco, modifier = Modifier.size(62.dp))
        }

        Column(
            modifier = Modifier
                .offset(y = (-18).dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("¡Buen provecho!", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
            Text("Terminaste ${resumen.titulo} en ${resumen.tiempoRealMin} min", fontSize = 15.sp, color = TextoSecundario, textAlign = TextAlign.Center)

            if (resumen.caducabanPronto.isNotEmpty()) {
                Surface(shape = RoundedCornerShape(16.dp), color = VerdeSuave, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = VerdePrincipal, modifier = Modifier.size(38.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Eco, contentDescription = null, tint = Blanco)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("¡Aprovechaste ${resumen.caducabanPronto.size} alimentos por caducar!", fontWeight = FontWeight.Bold, color = VerdeOscuro, fontSize = 14.sp)
                            Text("${resumen.caducabanPronto.joinToString(", ")} ya no se desperdiciarán.", color = VerdeOscuro, fontSize = 12.sp)
                        }
                    }
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = Blanco, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Se actualizó tu despensa", fontWeight = FontWeight.ExtraBold, color = TextoPrincipal, fontSize = 16.sp)
                    if (resumen.descontados.isEmpty()) {
                        Text("No había ingredientes coincidentes para descontar.", color = TextoSecundario, fontSize = 13.sp)
                    } else {
                        resumen.descontados.forEach { d ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(d.nombre, color = TextoPrincipal, fontSize = 14.sp)
                                Text("-${d.descontado}", color = RojoAlerta, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }

            Text("¿Qué te pareció la receta?", fontWeight = FontWeight.Bold, color = TextoPrincipal, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..5).forEach { n ->
                    IconButton(onClick = { estrellas = n }) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = "$n estrellas",
                            tint = if (n <= estrellas) Amarillo else Separador,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onIrFavoritos,
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Separador),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = TextoPrincipal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Favoritos", color = TextoPrincipal, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onIrRecetas,
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Outlined.Home, contentDescription = null, tint = Blanco, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ir a Recetas", color = Blanco, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun PantallaFavoritos(
    favoritos: List<Receta>,
    cargando: Boolean,
    onIrBuscar: () -> Unit,
    onAbrirReceta: (Receta) -> Unit,
    onToggleFavorito: (Receta) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = VerdeOscuro, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(10.dp))
                Text("Mis favoritos", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = VerdeOscuro)
            }
            IconButton(onClick = onIrBuscar) {
                Icon(Icons.Filled.Search, contentDescription = "Buscar", tint = VerdeOscuro, modifier = Modifier.size(28.dp))
            }
        }

        Spacer(Modifier.height(14.dp))
        if (cargando) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VerdePrincipal)
            }
        } else if (favoritos.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Aún no guardas recetas favoritas.\nToca el corazón en cualquier receta para guardarla aquí en TiDB Cloud.",
                    color = TextoSecundario,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(favoritos, key = { it.id }) { receta ->
                    TarjetaRecetaCard(
                        receta = receta,
                        onClick = { onAbrirReceta(receta) },
                        onToggleFavorito = { onToggleFavorito(receta) },
                        mostrarDisponibilidad = false
                    )
                }
            }
        }
    }
}
