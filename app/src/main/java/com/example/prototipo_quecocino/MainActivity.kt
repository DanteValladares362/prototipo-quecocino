package com.example.prototipo_quecocino

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

// ---------- Paleta del Figma ----------
private val Verde = Color(0xFF43834F)        // color principal
private val Crema = Color(0xFFFFF3D9)        // fondo principal
private val Texto = Color(0xFF384438)        // texto principal
private val VerdeClaro = Color(0xFFA8CC91)   // fondos secundarios
private val Naranja = Color(0xFFFF934F)      // acciones secundarias
private val Amarillo = Color(0xFFF5C94E)     // advertencias y detalles
private val Rojo = Color(0xFFF28B83)         // detalles especiales
private val Separador = Color(0xFFE7DDC9)    // separadores

enum class Pantalla { ESCANEAR, REVISAR, CARGANDO, RESULTADOS }

data class ItemIng(
    val nombre: String,
    val cantidad: Int,
    val categoria: String,
    val marcado: Boolean = true
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AppQueCocino() }
    }
}

@Composable
fun AppQueCocino() {
    val context = LocalContext.current

    var pantalla by remember { mutableStateOf(Pantalla.ESCANEAR) }
    var fotos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var camUri by remember { mutableStateOf<Uri?>(null) }
    val items = remember { mutableStateListOf<ItemIng>() }

    // Cámara
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) camUri?.let { fotos = listOf(it); error = null; pantalla = Pantalla.REVISAR }
    }
    // Galería (hasta 8 fotos)
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(8)) { uris ->
        if (uris.isNotEmpty()) { fotos = uris; error = null; pantalla = Pantalla.REVISAR }
    }

    fun abrirCamara() {
        val dir = File(context.cacheDir, "fotos").apply { mkdirs() }
        val archivo = File.createTempFile("refri_", ".jpg", dir)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
        camUri = uri
        camara.launch(uri)
    }

    fun abrirGaleria() =
        galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    // Al entrar a "Cargando", se llama al escáner
    LaunchedEffect(pantalla) {
        if (pantalla == Pantalla.CARGANDO) {
            FridgeScanner.escanear(context, fotos)
                .onSuccess { lista ->
                    items.clear()
                    items.addAll(lista.map { ItemIng(it.nombre, it.cantidad, it.categoria) })
                    pantalla = Pantalla.RESULTADOS
                }
                .onFailure {
                    error = it.message ?: "Ocurrió un error"
                    pantalla = Pantalla.REVISAR
                }
        }
    }

    BackHandler(enabled = pantalla != Pantalla.ESCANEAR) { pantalla = Pantalla.ESCANEAR }

    MaterialTheme {
        Scaffold(
            containerColor = Crema,
            bottomBar = { BarraInferior() }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                when (pantalla) {
                    Pantalla.ESCANEAR -> PantallaEscanear(::abrirCamara, ::abrirGaleria)
                    Pantalla.REVISAR -> PantallaRevisar(
                        fotos = fotos,
                        error = error,
                        onVolver = { pantalla = Pantalla.ESCANEAR },
                        onIdentificar = { error = null; pantalla = Pantalla.CARGANDO }
                    )
                    Pantalla.CARGANDO -> PantallaCargando()
                    Pantalla.RESULTADOS -> PantallaResultados(
                        items = items,
                        onGuardar = {
                            val n = items.count { it.marcado }
                            Toast.makeText(
                                context,
                                "$n ingredientes listos para guardar (pendiente: conectar TiDB)",
                                Toast.LENGTH_LONG
                            ).show()
                            fotos = emptyList()
                            pantalla = Pantalla.ESCANEAR
                        }
                    )
                }
            }
        }
    }
}

// ---------- Barra inferior (solo visual, como en el Figma) ----------
@Composable
fun BarraInferior() {
    val tabs = listOf("🏠" to "Inicio", "🛒" to "Despensa", "📷" to "Escanear", "♥" to "Favoritos", "👤" to "Perfil")
    NavigationBar(containerColor = Crema) {
        tabs.forEachIndexed { i, (icono, nombre) ->
            NavigationBarItem(
                selected = i == 2,
                onClick = { },
                icon = { Text(icono, fontSize = 20.sp) },
                label = { Text(nombre, fontSize = 11.sp, color = Texto) },
                colors = NavigationBarItemDefaults.colors(indicatorColor = VerdeClaro)
            )
        }
    }
}

@Composable
fun Encabezado(titulo: String, subtitulo: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(titulo, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Verde, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(subtitulo, fontSize = 15.sp, color = Texto, textAlign = TextAlign.Center)
    }
}

// ---------- 1. Escanea tu refrigerador ----------
@Composable
fun PantallaEscanear(onCamara: () -> Unit, onGaleria: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))
        Encabezado("Escanea tu refrigerador", "Toma una fotografía de los alimentos que tienes")
        Spacer(Modifier.height(20.dp))

        // Ilustración (puedes cambiarla por una imagen de res/drawable)
        Box(
            Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(24.dp)).background(VerdeClaro),
            contentAlignment = Alignment.Center
        ) { Text("🧊", fontSize = 96.sp) }

        Spacer(Modifier.height(16.dp))

        // Consejos
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(Amarillo.copy(alpha = 0.35f)).padding(14.dp)
        ) {
            Text("💡 Consejos:", fontWeight = FontWeight.Bold, color = Texto)
            Spacer(Modifier.height(4.dp))
            Text("• Asegúrate de que los alimentos sean visibles", color = Texto, fontSize = 14.sp)
            Text("• Evita lugares oscuros", color = Texto, fontSize = 14.sp)
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onCamara,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Verde),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(76.dp)
        ) { Text("📷", fontSize = 30.sp) }
        Spacer(Modifier.height(6.dp))
        Text("Tomar foto", color = Texto, fontSize = 13.sp)

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onGaleria,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, Naranja),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("Elegir de la galería", color = Naranja, fontWeight = FontWeight.Bold) }
    }
}

// ---------- 2. Revisa tu foto ----------
@Composable
fun PantallaRevisar(fotos: List<Uri>, error: String?, onVolver: () -> Unit, onIdentificar: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))
        Encabezado("Revisa tu foto", "¿Está bien la imagen?")
        Spacer(Modifier.height(16.dp))

        LazyRow(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(fotos) { uri ->
                FotoPreview(
                    uri,
                    Modifier.fillParentMaxWidth(if (fotos.size == 1) 1f else 0.8f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Separador)
                )
            }
        }

        if (fotos.size > 1) {
            Spacer(Modifier.height(6.dp))
            Text("${fotos.size} fotos seleccionadas (desliza para verlas)", color = Texto, fontSize = 13.sp)
        }
        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = Rojo, fontSize = 13.sp, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onVolver,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, Naranja),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("Volver a tomar", color = Naranja, fontWeight = FontWeight.Bold, fontSize = 13.sp) }

            Button(
                onClick = onIdentificar,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Verde),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("Identificar ingredientes", fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center) }
        }
    }
}

// ---------- 3. Identificando tus ingredientes... ----------
@Composable
fun PantallaCargando() {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🍅", fontSize = 90.sp)
        Spacer(Modifier.height(20.dp))
        Text(
            "Identificando tus ingredientes...",
            fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Verde, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text("Esto puede tomar unos segundos", color = Texto, fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))
        LinearProgressIndicator(
            color = Verde, trackColor = VerdeClaro,
            modifier = Modifier.fillMaxWidth(0.7f).height(8.dp).clip(RoundedCornerShape(8.dp))
        )
    }
}

// ---------- 4. ¡Estos son tus ingredientes! ----------
@Composable
fun PantallaResultados(items: MutableList<ItemIng>, onGuardar: () -> Unit) {
    var dialogo by remember { mutableStateOf(false) }
    var nuevo by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))
        Encabezado("¡Estos son tus ingredientes!", "Revisa los alimentos que identificamos")
        Spacer(Modifier.height(16.dp))

        if (items.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No se identificó nada. Agrega los ingredientes manualmente.", color = Texto, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items.size) { i ->
                    val ing = items[i]
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(Color.White).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(42.dp).clip(CircleShape).background(VerdeClaro.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) { Text(emoji(ing.categoria), fontSize = 22.sp) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(ing.nombre, fontWeight = FontWeight.Bold, color = Texto)
                            Text("${ing.categoria} · x${ing.cantidad}", fontSize = 12.sp, color = Texto.copy(alpha = 0.7f))
                        }
                        Checkbox(
                            checked = ing.marcado,
                            onCheckedChange = { items[i] = ing.copy(marcado = it) },
                            colors = CheckboxDefaults.colors(checkedColor = Verde)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { dialogo = true },
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, Naranja),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("+ Agregar ingrediente", color = Naranja, fontWeight = FontWeight.Bold) }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onGuardar,
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Verde),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Guardar en mi despensa", fontWeight = FontWeight.Bold) }
    }

    if (dialogo) {
        AlertDialog(
            onDismissRequest = { dialogo = false },
            title = { Text("Agregar ingrediente") },
            text = {
                OutlinedTextField(value = nuevo, onValueChange = { nuevo = it }, singleLine = true, label = { Text("Nombre") })
            },
            confirmButton = {
                TextButton(onClick = {
                    if (nuevo.isNotBlank()) items.add(ItemIng(nuevo.trim(), 1, "Otros"))
                    nuevo = ""; dialogo = false
                }) { Text("Agregar", color = Verde) }
            },
            dismissButton = { TextButton(onClick = { dialogo = false }) { Text("Cancelar", color = Naranja) } }
        )
    }
}

private fun emoji(categoria: String) = when (categoria) {
    "Verdura" -> "🥬"
    "Fruta" -> "🍎"
    "Lácteos" -> "🥛"
    "Carnes" -> "🥩"
    "Enlatados" -> "🥫"
    else -> "🍽️"
}

// ---------- Vista previa de foto (respeta la rotación EXIF) ----------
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
        Box(modifier, contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Verde) }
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
    } catch (e: Exception) { 0f }

    val final = if (grados != 0f)
        Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(grados) }, true)
    else bmp
    return final.asImageBitmap()
}