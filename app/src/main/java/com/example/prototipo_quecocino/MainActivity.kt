package com.example.prototipo_quecocino

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

// Paleta del proyecto
private val Verde = Color(0xFF43834F)
private val Crema = Color(0xFFFFF3D9)
private val Texto = Color(0xFF384438)
private val VerdeClaro = Color(0xFFA8CC91)
private val Rojo = Color(0xFFF28B83)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PantallaEscaneo() }
    }
}

@Composable
fun PantallaEscaneo() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fotos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var cargando by remember { mutableStateOf(false) }
    var ingredientes by remember { mutableStateOf<List<Ingrediente>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    val selector = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            fotos = uris
            ingredientes = emptyList()
            error = null
        }
    }

    Surface(Modifier.fillMaxSize(), color = Crema) {
        Column(
            Modifier.padding(20.dp).statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Escanea tu refrigerador", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Verde)
            Spacer(Modifier.height(4.dp))
            Text("Elige una o varias fotos de tu refri", color = Texto)
            Spacer(Modifier.height(16.dp))

            OutlinedButton(onClick = {
                selector.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) { Text("Seleccionar fotos", color = Verde) }

            if (fotos.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("${fotos.size} foto(s) seleccionada(s)", color = Texto)
                Spacer(Modifier.height(8.dp))
                Button(
                    enabled = !cargando,
                    colors = ButtonDefaults.buttonColors(containerColor = Verde),
                    onClick = {
                        cargando = true; error = null
                        scope.launch {
                            FridgeScanner.escanear(context, fotos)
                                .onSuccess { ingredientes = it }
                                .onFailure { error = it.message }
                            cargando = false
                        }
                    }
                ) { Text("Identificar ingredientes") }
            }

            Spacer(Modifier.height(16.dp))

            if (cargando) {
                CircularProgressIndicator(color = Verde)
                Spacer(Modifier.height(8.dp))
                Text("Identificando tus ingredientes...", color = Texto)
            }

            error?.let { Text(it, color = Rojo) }

            if (ingredientes.isNotEmpty()) {
                Text("¡Estos son tus ingredientes!", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Verde)
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ingredientes) { ing ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = VerdeClaro),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(14.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(ing.nombre, fontWeight = FontWeight.Bold, color = Texto)
                                    Text(ing.categoria, fontSize = 12.sp, color = Texto)
                                }
                                Text("x${ing.cantidad}", color = Texto, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}