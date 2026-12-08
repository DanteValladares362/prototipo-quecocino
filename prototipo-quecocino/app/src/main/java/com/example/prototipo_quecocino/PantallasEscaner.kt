package com.example.prototipo_quecocino

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CalendarMonth
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.io.File
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.prototipo_quecocino.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

data class ItemIng(
    val nombre: String,
    val cantidad: Int,
    val categoria: String,
    val caducidad: String? = LocalDate.now().plusDays(5).toString(),
    val marcado: Boolean = true
)

@Composable
fun PantallaEscanear(
    membresia: MembresiaInfo,
    escaneosUsados: Int,
    mostrarAnuncioPremium: Boolean,
    onCerrarAnuncioPremium: () -> Unit,
    onIrMembresia: () -> Unit,
    onFotoCapturada: (Uri) -> Unit,
    onGaleria: () -> Unit,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var tienePermisoCamara by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var capturando by remember { mutableStateOf(false) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    val permisoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        tienePermisoCamara = concedido
    }

    LaunchedEffect(Unit) {
        if (!tienePermisoCamara) {
            permisoLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BotonVolverCircular(onClick = onVolver)
            if (!membresia.esPremium) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = Amarillo.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = "$escaneosUsados/${membresia.limiteEscaneos} fotos gratis",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoPrincipal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = VerdeSuave
                ) {
                    Text(
                        text = "Premium · Ilimitado",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = VerdePrincipal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            "Escanea tu refrigerador",
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextoPrincipal,
            textAlign = TextAlign.Center,
            lineHeight = 36.sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Toma una fotografía de los alimentos que tienes",
            fontSize = 15.sp,
            color = TextoPrincipal.copy(alpha = 0.78f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (tienePermisoCamara) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            try {
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageCapture
                                )
                            } catch (e: Exception) {
                                Toast.makeText(ctx, "No se pudo iniciar la cámara", Toast.LENGTH_SHORT).show()
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
            } else {
                Surface(
                    onClick = { permisoLauncher.launch(Manifest.permission.CAMERA) },
                    shape = RoundedCornerShape(18.dp),
                    color = Blanco,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Toca aquí para permitir el acceso a la cámara",
                            color = VerdePrincipal,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 10.dp.toPx()
                val len = 36.dp.toPx()
                val w = size.width
                val h = size.height
                val c = VerdePrincipal
                drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
                drawLine(c, Offset(0f, 0f), Offset(0f, len), stroke, StrokeCap.Round)
                drawLine(c, Offset(w - len, 0f), Offset(w, 0f), stroke, StrokeCap.Round)
                drawLine(c, Offset(w, 0f), Offset(w, len), stroke, StrokeCap.Round)
                drawLine(c, Offset(0f, h), Offset(len, h), stroke, StrokeCap.Round)
                drawLine(c, Offset(0f, h - len), Offset(0f, h), stroke, StrokeCap.Round)
                drawLine(c, Offset(w - len, h), Offset(w, h), stroke, StrokeCap.Round)
                drawLine(c, Offset(w, h - len), Offset(w, h), stroke, StrokeCap.Round)
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            IconButton(
                onClick = onGaleria,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    Icons.Filled.PhotoLibrary,
                    contentDescription = "Elegir de la galería",
                    tint = VerdePrincipal,
                    modifier = Modifier.size(34.dp)
                )
            }

            Surface(
                onClick = {
                    if (!tienePermisoCamara) {
                        permisoLauncher.launch(Manifest.permission.CAMERA)
                        return@Surface
                    }
                    if (capturando) return@Surface
                    capturando = true
                    val dir = File(context.cacheDir, "fotos").apply { mkdirs() }
                    val archivo = File.createTempFile("refri_", ".jpg", dir)
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(archivo).build()
                    imageCapture.takePicture(
                        outputOptions,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                capturando = false
                                onFotoCapturada(Uri.fromFile(archivo))
                            }
                            override fun onError(exc: ImageCaptureException) {
                                capturando = false
                                Toast.makeText(context, "Error al capturar foto", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                },
                shape = CircleShape,
                color = VerdePrincipal,
                border = BorderStroke(4.dp, VerdeClaro),
                shadowElevation = 6.dp,
                modifier = Modifier.size(82.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.CameraAlt,
                        contentDescription = "Tomar foto",
                        tint = Blanco,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Spacer(Modifier.size(56.dp))
        }

        Spacer(Modifier.height(18.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Amarillo.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = Color(0xFFB58000))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Consejos:", fontWeight = FontWeight.Bold, color = TextoPrincipal, fontSize = 15.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("• Asegúrate de que los alimentos sean visibles", color = TextoPrincipal, fontSize = 13.sp)
                    Text("• Evita lugares oscuros", color = TextoPrincipal, fontSize = 13.sp)
                }
            }
        }
    }


    if (mostrarAnuncioPremium) {
        Dialog(onDismissRequest = onCerrarAnuncioPremium) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Blanco,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Amarillo.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.WorkspacePremium,
                            contentDescription = null,
                            tint = Color(0xFFC28C00),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Límite de fotos gratuitas alcanzado",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextoPrincipal,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Con el plan Gratuito puedes agregar hasta ${membresia.limiteEscaneos} fotos. ¡Pásate a Premium para desbloquear todo!",
                        fontSize = 14.sp,
                        color = TextoSecundario,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(VerdeSuave.copy(alpha = 0.55f))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Escaneo y fotos ilimitadas",
                            "Acceso a todas las recetas exclusivas",
                            "Planificación semanal sin anuncios"
                        ).forEach { beneficio ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = VerdePrincipal,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(beneficio, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextoPrincipal)
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = {
                            onCerrarAnuncioPremium()
                            onIrMembresia()
                        },
                        shape = RoundedCornerShape(30.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("Ver planes Premium", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Blanco)
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onCerrarAnuncioPremium) {
                        Text("Ahora no", color = TextoSecundario, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun PantallaRevisar(fotos: List<Uri>, error: String?, onVolver: () -> Unit, onIdentificar: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        Text("Revisa tu foto", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = VerdePrincipal)
        Text("¿Está bien la imagen?", fontSize = 15.sp, color = TextoPrincipal)
        Spacer(Modifier.height(16.dp))

        LazyRow(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(fotos) { uri ->
                FotoPreview(
                    uri,
                    Modifier
                        .fillParentMaxWidth(if (fotos.size == 1) 1f else 0.8f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Separador)
                )
            }
        }

        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = RojoAlerta, fontSize = 13.sp, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onVolver,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, Naranja),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) { Text("Volver a tomar", color = Naranja, fontWeight = FontWeight.Bold, fontSize = 13.sp) }

            Button(
                onClick = onIdentificar,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) { Text("Identificar ingredientes", fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center) }
        }
    }
}

@Composable
fun PantallaCargando() {
    Column(
        Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🍅", fontSize = 86.sp)
        Spacer(Modifier.height(20.dp))
        Text(
            "Identificando tus ingredientes...",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = VerdePrincipal,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text("Esto puede tomar unos segundos", color = TextoPrincipal, fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))
        LinearProgressIndicator(
            color = VerdePrincipal,
            trackColor = VerdeClaro,
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(8.dp)
                .clip(RoundedCornerShape(8.dp))
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PantallaResultados(
    items: MutableList<ItemIng>,
    guardando: Boolean,
    error: String?,
    onGuardar: () -> Unit
) {
    var indiceEditando by remember { mutableStateOf<Int?>(null) } // null = cerrado, -1 = nuevo, >=0 = editar existente
    var nombre by remember { mutableStateOf("") }
    var cantidad by remember { mutableIntStateOf(1) }
    var categoria by remember { mutableStateOf("Verdura") }
    var caducidad by remember { mutableStateOf(LocalDate.now().plusDays(5).toString()) }
    var mostrarCalendario by remember { mutableStateOf(false) }

    val categorias = listOf("Verdura", "Fruta", "Lácteos", "Carnes", "Enlatados", "Otros")
    val formatoVisible = remember {
        DateTimeFormatter.ofPattern("dd 'de' MMM, yyyy", Locale("es", "MX"))
    }

    fun abrirFormulario(index: Int) {
        indiceEditando = index
        if (index >= 0 && index < items.size) {
            val actual = items[index]
            nombre = actual.nombre
            cantidad = actual.cantidad
            categoria = actual.categoria
            caducidad = actual.caducidad ?: LocalDate.now().plusDays(5).toString()
        } else {
            nombre = ""
            cantidad = 1
            categoria = "Verdura"
            caducidad = LocalDate.now().plusDays(5).toString()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            "¡Estos son tus ingredientes!",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextoPrincipal,
            textAlign = TextAlign.Center,
            lineHeight = 32.sp
        )
        Spacer(Modifier.height(6.dp))
        Text("Revisa o toca un alimento para editarlo", fontSize = 14.sp, color = TextoSecundario)
        Spacer(Modifier.height(16.dp))

        if (items.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "No se identificó nada. Agrega los ingredientes manualmente.",
                    color = TextoPrincipal,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items.size) { i ->
                    val ing = items[i]
                    Surface(
                        onClick = { abrirFormulario(i) },
                        shape = RoundedCornerShape(30.dp),
                        color = Blanco,
                        shadowElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconoIngrediente(
                                nombre = ing.nombre,
                                categoria = ing.categoria,
                                imageSize = 44.dp,
                                emojiSize = 28.sp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(ing.nombre, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = TextoPrincipal)
                                val sub = buildString {
                                    append("${ing.categoria} · x${ing.cantidad}")
                                    if (!ing.caducidad.isNullOrBlank()) append(" · Cad: ${ing.caducidad.take(10)}")
                                }
                                Text(sub, fontSize = 12.sp, color = TextoSecundario)
                            }
                            Surface(
                                onClick = { items[i] = ing.copy(marcado = !ing.marcado) },
                                shape = CircleShape,
                                color = if (ing.marcado) VerdePrincipal else Color.Transparent,
                                border = if (ing.marcado) null else BorderStroke(1.5.dp, VerdePrincipal),
                                modifier = Modifier.size(34.dp)
                            ) {
                                if (ing.marcado) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = Blanco, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = RojoAlerta, fontSize = 13.sp, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { abrirFormulario(-1) },
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VerdeSuave),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = TextoPrincipal)
            Spacer(Modifier.width(8.dp))
            Text("Agregar ingrediente", color = TextoPrincipal, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onGuardar,
            enabled = !guardando && items.any { it.marcado },
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(
                if (guardando) "Guardando..." else "Guardar en mi despensa",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = Blanco
            )
        }
    }

    if (indiceEditando != null) {
        val esNuevo = indiceEditando == -1
        val fechaParsed = remember(caducidad) {
            runCatching { LocalDate.parse(caducidad.take(10)) }.getOrNull()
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

        Dialog(onDismissRequest = { indiceEditando = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = FondoPantalla,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (esNuevo) "Agregar ingrediente" else "Editar ingrediente",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextoPrincipal
                    )

                    OutlinedTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = { Text("Nombre del producto") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFFFFF7F2), shadowElevation = 2.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Cantidad: $cantidad piezas", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = TextoPrincipal)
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

                    Surface(
                        onClick = { mostrarCalendario = true },
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFFFF7F2),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Caducidad", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextoSecundario)
                                Text(
                                    text = fechaParsed?.format(formatoVisible) ?: caducidad,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextoPrincipal
                                )
                                if (diasRestantes != null) {
                                    val (etiqueta, colorEstado) = when {
                                        diasRestantes < 0 -> "Caducado hace ${-diasRestantes} días" to RojoAlerta
                                        diasRestantes == 0 -> "Caduca hoy" to RojoAlerta
                                        diasRestantes == 1 -> "Caduca mañana" to Naranja
                                        diasRestantes <= 5 -> "Caduca en $diasRestantes días" to Naranja
                                        else -> "Fresco ($diasRestantes días restantes)" to VerdePrincipal
                                    }
                                    Text(text = etiqueta, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colorEstado)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VerdeSuave,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.CalendarMonth, contentDescription = "Elegir fecha", tint = VerdePrincipal, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFFFFF7F2), shadowElevation = 2.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text("Categoría: $categoria", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = TextoPrincipal)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                categorias.forEach { cat ->
                                    FilterChip(
                                        selected = categoria == cat,
                                        onClick = { categoria = cat },
                                        label = { Text(cat, fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                if (nombre.isNotBlank()) {
                                    val nuevoItem = ItemIng(
                                        nombre = nombre.trim(),
                                        cantidad = cantidad,
                                        categoria = categoria,
                                        caducidad = caducidad.ifBlank { null },
                                        marcado = true
                                    )
                                    val idx = indiceEditando ?: -1
                                    if (idx >= 0 && idx < items.size) items[idx] = nuevoItem
                                    else items.add(nuevoItem)
                                }
                                indiceEditando = null
                            },
                            enabled = nombre.isNotBlank(),
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFCFEDBC)),
                            border = BorderStroke(1.dp, VerdeClaro),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text(if (esNuevo) "Agregar" else "Guardar", color = VerdeOscuro, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { indiceEditando = null },
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEBEBEB)),
                            border = BorderStroke(1.dp, Color(0xFF979797)),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text("Cancelar", color = TextoPrincipal)
                        }
                    }
                }
            }
        }
    }
}



@Composable
fun FotoPreview(uri: Uri, modifier: Modifier) {
    val context = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) { cargarBitmap(context, uri) }
    }
    val img = bmp
    if (img != null) {
        Image(bitmap = img, contentDescription = "Foto del refrigerador", contentScale = ContentScale.Fit, modifier = modifier)
    } else {
        Box(modifier, contentAlignment = Alignment.Center) { CircularProgressIndicator(color = VerdePrincipal) }
    }
}

private fun cargarBitmap(context: android.content.Context, uri: Uri, maxSide: Int = 1200): ImageBitmap? {
    val r = context.contentResolver
    val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    r.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }

    var sample = 1
    while (max(limites.outWidth, limites.outHeight) / sample > maxSide * 2) sample *= 2

    val bmp = r.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: return null

    val grados = try {
        r.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    } catch (_: Exception) { 0f }

    val final = if (grados != 0f)
        Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(grados) }, true)
    else bmp
    return final.asImageBitmap()
}



