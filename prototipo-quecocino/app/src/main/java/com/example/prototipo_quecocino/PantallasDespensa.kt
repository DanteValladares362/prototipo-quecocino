package com.example.prototipo_quecocino

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.prototipo_quecocino.ui.theme.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun PantallaDespensa(
    despensa: List<IngredienteDespensa>,
    errorServicio: String? = null,
    onReintentar: () -> Unit = {},
    tabInicialCaducar: Boolean,
    onCambioTab: (Boolean) -> Unit,
    onAbrirIngrediente: (IngredienteDespensa) -> Unit,
    onAgregarManual: () -> Unit,
    onEscanear: () -> Unit,
    onVerRecetas: () -> Unit
) {
    val porCaducar = remember(despensa) {
        despensa.filter { it.diasRestantes != null && it.diasRestantes <= 2 }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                .background(VerdePrincipal)
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.ShoppingCart,
                    contentDescription = null,
                    tint = Blanco,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(Modifier.width(16.dp))
                Text(
                    "Despensa",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Blanco
                )
            }
            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(VerdeSuave)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (!tabInicialCaducar) VerdeOscuro else Color.Transparent)
                        .clickable { onCambioTab(false) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Ingredientes",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (!tabInicialCaducar) Blanco else VerdeOscuro
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (tabInicialCaducar) VerdeOscuro else Color.Transparent)
                        .clickable { onCambioTab(true) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Por caducar",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (tabInicialCaducar) Blanco else VerdeOscuro
                    )
                }
            }
        }

        if (errorServicio != null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                BannerFalloServicio(
                    mensaje = errorServicio,
                    onReintentar = onReintentar
                )
            }
            return@Column
        }

        if (!tabInicialCaducar) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        onClick = onAgregarManual,
                        shape = RoundedCornerShape(15.dp),
                        color = VerdeClaro,
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            "Agregar  +",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextoPrincipal,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

                if (despensa.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "Aún no tienes ingredientes en tu despensa.\nUsa \"Agregar +\" o escanea tu refrigerador.",
                            color = TextoSecundario,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        itemsIndexed(despensa) { index, ing ->
                            Surface(
                                onClick = { onAbrirIngrediente(ing) },
                                shape = RoundedCornerShape(26.dp),
                                color = pastelIngrediente(index),
                                shadowElevation = 4.dp,
                                modifier = Modifier.height(138.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    IconoIngrediente(
                                        nombre = ing.nombre,
                                        categoria = ing.categoria,
                                        imageSize = 64.dp,
                                        emojiSize = 40.sp
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "${ing.nombre}\n(${ing.cantidad})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextoPrincipal,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 15.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Surface(
                    onClick = onEscanear,
                    shape = RoundedCornerShape(16.dp),
                    color = VerdeClaro,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_camara_verde),
                            contentDescription = null,
                            modifier = Modifier.size(46.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Escanear productos",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = VerdeOscuro
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Filled.Warning,
                    contentDescription = null,
                    tint = Naranja,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Alimentos próximos a caducar",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextoPrincipal,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))

                if (porCaducar.isEmpty()) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            "¡Todo fresco! No tienes alimentos próximos a caducar.",
                            color = TextoSecundario,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        items(porCaducar, key = { it.id }) { ing ->
                            val textoCaducidad = when (val d = ing.diasRestantes ?: 0) {
                                    in Int.MIN_VALUE..-1 -> "Caducó ${ing.caducidad?.take(10).orEmpty()}"
                                    0 -> "${ing.caducidad?.take(10).orEmpty()} · Caduca hoy"
                                    1 -> "${ing.caducidad?.take(10).orEmpty()} · Caduca mañana"
                                    else -> "${ing.caducidad?.take(10).orEmpty()} · Caduca en $d días"
                                }
                                Surface(
                                    onClick = { onAbrirIngrediente(ing) },
                                    shape = RoundedCornerShape(15.dp),
                                    color = Blanco,
                                    shadowElevation = 3.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.Schedule,
                                            contentDescription = null,
                                            tint = Amarillo,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Column {
                                            Text(ing.nombre, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextoPrincipal)
                                            Text(
                                                textoCaducidad,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = RojoAlerta
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onVerRecetas,
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                    modifier = Modifier
                        .width(190.dp)
                        .height(44.dp)
                ) {
                    Text("Ver recetas", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Blanco)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PantallaDetalleIngrediente(
    ingrediente: IngredienteDespensa?,
    onVolver: () -> Unit,
    onGuardado: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val esNuevo = ingrediente == null

    var editando by remember { mutableStateOf(esNuevo) }
    var nombre by remember { mutableStateOf(ingrediente?.nombre ?: "") }
    var cantidad by remember { mutableIntStateOf(ingrediente?.cantidad ?: 1) }
    var unidad by remember { mutableStateOf(ingrediente?.unidad ?: "piezas") }
    var categoria by remember { mutableStateOf(ingrediente?.categoria ?: "Verdura") }
    var caducidad by remember { mutableStateOf(ingrediente?.caducidad ?: LocalDate.now().plusDays(5).toString()) }
    var mostrarCalendario by remember { mutableStateOf(false) }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val categorias = listOf("Verdura", "Fruta", "Lácteos", "Carnes", "Enlatados", "Otros")

    val fechaParsed = remember(caducidad) {
        runCatching { LocalDate.parse(caducidad.take(10)) }.getOrNull()
    }
    val formatoVisible = remember {
        DateTimeFormatter.ofPattern("dd 'de' MMM, yyyy", Locale("es", "MX"))
    }
    val diasRestantes = remember(fechaParsed) {
        fechaParsed?.let { ChronoUnit.DAYS.between(LocalDate.now(), it).toInt() }
    }

    if (mostrarCalendario) {
        val millisInicial = remember(fechaParsed) {
            (fechaParsed ?: LocalDate.now().plusDays(5))
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = millisInicial)

        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val seleccionada = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            caducidad = seleccionada.toString()
                        }
                        mostrarCalendario = false
                    }
                ) {
                    Text("Aceptar", color = VerdePrincipal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendario = false }) {
                    Text("Cancelar", color = TextoSecundario, fontWeight = FontWeight.SemiBold)
                }
            },
            colors = DatePickerDefaults.colors(containerColor = Blanco)
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = Blanco,
                    selectedDayContainerColor = VerdePrincipal,
                    selectedDayContentColor = Blanco,
                    todayContentColor = VerdePrincipal,
                    todayDateBorderColor = VerdePrincipal
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                .background(VerdePrincipal)
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            BotonVolverCircular(onClick = onVolver, modifier = Modifier.align(Alignment.CenterStart))
            Text(
                if (esNuevo) "Agregar" else "Detalles",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Blanco,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Spacer(Modifier.height(22.dp))
        Box(
            modifier = Modifier
                .size(width = 250.dp, height = 180.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFFFFEEC9)),
            contentAlignment = Alignment.Center
        ) {
            IconoIngrediente(
                nombre = nombre,
                categoria = categoria,
                imageSize = 135.dp,
                emojiSize = 72.sp
            )
        }

        Spacer(Modifier.height(14.dp))
        if (!editando) {
            Text(nombre, fontSize = 32.sp, fontWeight = FontWeight.SemiBold, color = TextoPrincipal)
        } else {
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre del producto") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
            )
        }

        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFFFFF7F2), shadowElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Cantidad: $cantidad $unidad", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = TextoPrincipal)
                    if (editando) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (cantidad > 1) cantidad-- }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.Remove, contentDescription = "Menos", tint = VerdePrincipal)
                            }
                            IconButton(onClick = { cantidad++ }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.Add, contentDescription = "Más", tint = VerdePrincipal)
                            }
                        }
                    }
                }
            }

            Surface(
                onClick = { if (editando) mostrarCalendario = true },
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFFFF7F2),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Caducidad",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextoSecundario
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = fechaParsed?.format(formatoVisible) ?: caducidad.ifBlank { "Seleccionar fecha" },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoPrincipal
                        )
                        if (diasRestantes != null) {
                            Spacer(Modifier.height(2.dp))
                            val (etiqueta, colorEstado) = when {
                                diasRestantes < 0 -> "Caducó ${fechaParsed?.format(formatoVisible) ?: caducidad.take(10)}" to RojoAlerta
                                diasRestantes == 0 -> "Caduca hoy" to RojoAlerta
                                diasRestantes == 1 -> "Caduca mañana" to Naranja
                                diasRestantes <= 2 -> "Caduca en $diasRestantes días" to Naranja
                                else -> "Fresco ($diasRestantes días restantes)" to VerdePrincipal
                            }
                            Text(
                                text = etiqueta,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colorEstado
                            )
                        }
                    }

                    if (editando) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VerdeSuave,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.CalendarMonth,
                                    contentDescription = "Elegir fecha",
                                    tint = VerdePrincipal,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFFFFF7F2), shadowElevation = 3.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text("Categoría: $categoria", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = TextoPrincipal)
                    if (editando) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            categorias.forEach { cat ->
                                FilterChip(
                                    selected = categoria == cat,
                                    onClick = { categoria = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }
                }
            }
        }

        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = RojoAlerta, fontSize = 13.sp)
        }

        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!editando && ingrediente != null) {
                Button(
                    onClick = { editando = true },
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFCFEDBC)),
                    border = BorderStroke(1.dp, VerdeClaro),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text("Editar", color = VerdeOscuro, fontSize = 16.sp)
                }
                Button(
                    onClick = {
                        scope.launch {
                            cargando = true
                            ApiClient.eliminarIngrediente(ingrediente.id)
                                .onSuccess {
                                    android.widget.Toast.makeText(context, "${ingrediente.nombre} eliminado", android.widget.Toast.LENGTH_SHORT).show()
                                    onGuardado()
                                }
                                .onFailure { error = it.message }
                            cargando = false
                        }
                    },
                    enabled = !cargando,
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEBEBEB)),
                    border = BorderStroke(1.dp, Color(0xFF979797)),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text("Eliminar", color = TextoPrincipal, fontSize = 16.sp)
                }
            } else {
                Button(
                    onClick = {
                        scope.launch {
                            cargando = true
                            error = null
                            val res = if (esNuevo) {
                                ApiClient.agregarIngrediente(nombre, cantidad, unidad, categoria, caducidad.ifBlank { null })
                            } else {
                                ApiClient.actualizarIngrediente(ingrediente!!.id, nombre, cantidad, unidad, categoria, caducidad.ifBlank { null })
                            }
                            res.onSuccess { onGuardado() }.onFailure { error = "No fue posible guardar, inténtalo de nuevo más tarde" }
                            cargando = false
                        }
                    },
                    enabled = !cargando && nombre.isNotBlank(),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFCFEDBC)),
                    border = BorderStroke(1.dp, VerdeClaro),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text(if (cargando) "Guardando..." else if (esNuevo) "Agregar" else "Guardar", color = VerdeOscuro, fontSize = 16.sp)
                }
                Button(
                    onClick = { if (esNuevo) onVolver() else editando = false },
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEBEBEB)),
                    border = BorderStroke(1.dp, Color(0xFF979797)),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text("Cancelar", color = TextoPrincipal, fontSize = 16.sp)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}



