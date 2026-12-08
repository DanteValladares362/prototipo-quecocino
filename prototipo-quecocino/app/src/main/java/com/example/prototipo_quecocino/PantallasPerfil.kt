package com.example.prototipo_quecocino

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.prototipo_quecocino.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun PantallaPerfil(
    perfil: UsuarioPerfil,
    membresia: MembresiaInfo,
    onMisDatos: () -> Unit,
    onMembresia: () -> Unit,
    onNotificaciones: () -> Unit,
    onRespaldos: () -> Unit,
    onCambiarPassword: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EncabezadoCurvoVerde(titulo = "", alto = 165)
        Image(
            painter = painterResource(R.drawable.avatar_usuario),
            contentDescription = "Avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .offset(y = (-68).dp)
                .size(132.dp)
                .clip(CircleShape)
        )

        Column(
            modifier = Modifier
                .offset(y = (-54).dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(perfil.nombre.ifBlank { Sesion.nombre ?: "Usuario" }, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = VerdeOscuro)
            Text(perfil.correo.ifBlank { Sesion.correo ?: "" }, fontSize = 14.sp, color = TextoSecundario)
            Spacer(Modifier.height(6.dp))

            OpcionPerfilCard(Icons.Outlined.Person, "Mis datos", onClick = onMisDatos)
            OpcionPerfilCard(
                icon = Icons.Outlined.WorkspacePremium,
                titulo = "Mi membresía",
                badge = if (membresia.esPremium) "Premium" else "Gratuito",
                badgeColor = if (membresia.esPremium) Amarillo else Separador,
                onClick = onMembresia
            )
            OpcionPerfilCard(Icons.Outlined.Notifications, "Notificaciones", onClick = onNotificaciones)
            OpcionPerfilCard(Icons.Outlined.CloudUpload, "Respaldos y restauración", onClick = onRespaldos)
            OpcionPerfilCard(Icons.Outlined.Key, "Cambiar contraseña", onClick = onCambiarPassword)
            OpcionPerfilCard(Icons.AutoMirrored.Filled.Logout, "Cerrar sesión", onClick = onCerrarSesion)
        }
    }
}

@Composable
private fun OpcionPerfilCard(
    icon: ImageVector,
    titulo: String,
    badge: String? = null,
    badgeColor: Color = Amarillo,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Blanco,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth().height(56.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = VerdePrincipal, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(14.dp))
            Text(titulo, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = VerdePrincipal, modifier = Modifier.weight(1f))
            if (badge != null) {
                Surface(shape = RoundedCornerShape(50.dp), color = badgeColor) {
                    Text(badge, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextoPrincipal, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
                Spacer(Modifier.width(8.dp))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextoSecundario)
        }
    }
}

@Composable
fun PantallaMisDatos(
    perfil: UsuarioPerfil,
    onVolver: () -> Unit,
    onActualizado: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nombre by remember { mutableStateOf(perfil.nombre) }
    var correo by remember { mutableStateOf(perfil.correo) }
    var cargando by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EncabezadoCurvoVerde(titulo = "Mis datos", onVolver = onVolver, alto = 155)
        Image(
            painter = painterResource(R.drawable.avatar_usuario),
            contentDescription = "Avatar",
            modifier = Modifier.offset(y = (-60).dp).size(116.dp).clip(CircleShape),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier.offset(y = (-42).dp).fillMaxWidth().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Nombre completo", fontWeight = FontWeight.ExtraBold, color = VerdePrincipal, fontSize = 15.sp)
            CampoFigma(nombre, { nombre = it }, "Nombre completo", Icons.Outlined.Person)

            Text("Correo electrónico", fontWeight = FontWeight.ExtraBold, color = VerdePrincipal, fontSize = 15.sp)
            CampoFigma(correo, { correo = it }, "Correo electrónico", Icons.Outlined.Email, KeyboardType.Email)

            Text(
                "Tu correo se usa para iniciar sesión y recuperar tu contraseña.",
                color = TextoSecundario,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    scope.launch {
                        cargando = true
                        ApiClient.actualizarPerfil(nombre, correo)
                            .onSuccess {
                                Toast.makeText(context, "Datos actualizados", Toast.LENGTH_SHORT).show()
                                onActualizado()
                            }
                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                        cargando = false
                    }
                },
                enabled = !cargando && nombre.isNotBlank() && correo.isNotBlank(),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(if (cargando) "Guardando..." else "Guardar cambios", fontWeight = FontWeight.SemiBold, color = Blanco)
            }
        }
    }
}

@Composable
fun PantallaCambiarPassword(onVolver: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var actual by remember { mutableStateOf("") }
    var nueva by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var cargando by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EncabezadoCurvoVerde(titulo = "Cambiar contraseña", onVolver = onVolver, alto = 150)
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CampoFigma(actual, { actual = it }, "Contraseña actual", Icons.Outlined.Key, KeyboardType.Password, secreto = true)
            CampoFigma(nueva, { nueva = it }, "Nueva contraseña", Icons.Outlined.Key, KeyboardType.Password, secreto = true)
            CampoFigma(confirmar, { confirmar = it }, "Confirmar contraseña", Icons.Outlined.Key, KeyboardType.Password, secreto = true)
            error?.let { Text(it, color = RojoAlerta, fontSize = 13.sp) }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (nueva.length < 6) error = "Debe tener al menos 6 caracteres"
                    else if (nueva != confirmar) error = "Las contraseñas no coinciden"
                    else scope.launch {
                        cargando = true
                        error = null
                        ApiClient.cambiarPassword(actual, nueva)
                            .onSuccess {
                                Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                                onVolver()
                            }
                            .onFailure { error = it.message }
                        cargando = false
                    }
                },
                enabled = !cargando && actual.isNotBlank() && nueva.isNotBlank(),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text(if (cargando) "Actualizando..." else "Actualizar contraseña", color = Blanco, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
fun PantallaCerrarSesion(onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(FondoPantalla),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            BotonVolverCircular(onClick = onCancelar, modifier = Modifier.align(Alignment.CenterStart))
        }
        Image(
            painter = painterResource(R.drawable.logo_quecocino),
            contentDescription = null,
            modifier = Modifier.size(145.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(20.dp))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(VerdeClaro.copy(alpha = 0.65f))
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Cerrar sesión", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextoPrincipal)
            Spacer(Modifier.height(14.dp))
            Image(
                painter = painterResource(R.drawable.avatar_usuario),
                contentDescription = null,
                modifier = Modifier.size(74.dp).clip(CircleShape)
            )
            Spacer(Modifier.height(14.dp))
            Text("¿Deseas salir?", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = TextoPrincipal)
            Spacer(Modifier.height(6.dp))
            Text("¿Estás seguro de que quieres cerrar tu sesión?", color = TextoPrincipal.copy(alpha = 0.8f), textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onConfirmar,
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                modifier = Modifier.width(230.dp).height(48.dp)
            ) { Text("Sí, cerrar sesión", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Blanco) }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onCancelar,
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Blanco),
                border = BorderStroke(1.5.dp, VerdePrincipal),
                modifier = Modifier.width(230.dp).height(48.dp)
            ) { Text("Cancelar", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = VerdePrincipal) }
        }
    }
}

@Composable
fun PantallaNotificaciones(
    notificaciones: List<NotificacionItem>,
    noLeidas: Int,
    onVolver: () -> Unit,
    onMarcarLeidas: () -> Unit,
    onAjustes: () -> Unit,
    onAccionRuta: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(FondoPantalla)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                .background(VerdePrincipal)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                BotonVolverCircular(onClick = onVolver)
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Outlined.Notifications, contentDescription = null, tint = Blanco, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text("Notificaciones", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Blanco, modifier = Modifier.weight(1f))
                IconButton(onClick = onAjustes) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Ajustes", tint = Blanco)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Tienes $noLeidas nuevas", color = Blanco, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(
                    "Marcar como leídas",
                    color = Blanco,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable(onClick = onMarcarLeidas)
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(notificaciones, key = { it.id }) { n ->
                val (bgIcono, tintIcono, icon) = when (n.tipo) {
                    "caducidad" -> Triple(RojoDetalle.copy(alpha = 0.25f), RojoAlerta, Icons.Outlined.WarningAmber)
                    "receta" -> Triple(VerdeSuave, VerdePrincipal, Icons.Outlined.Restaurant)
                    "respaldo" -> Triple(VerdeSuave, VerdePrincipal, Icons.Outlined.CloudDone)
                    else -> Triple(Amarillo.copy(alpha = 0.3f), Color(0xFFC28C00), Icons.Outlined.Notifications)
                }
                Surface(shape = RoundedCornerShape(16.dp), color = Blanco, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(bgIcono),
                            contentAlignment = Alignment.Center
                        ) { Icon(icon, contentDescription = null, tint = tintIcono) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(n.titulo, fontWeight = FontWeight.Bold, color = TextoPrincipal, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                if (!n.leida) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(Naranja))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(n.mensaje, color = TextoSecundario, fontSize = 13.sp)
                            if (n.accionTexto != null && n.accionRuta != null) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "${n.accionTexto} >",
                                    color = VerdePrincipal,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.clickable { onAccionRuta(n.accionRuta) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PantallaAjustesNotificaciones(onVolver: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cfg by remember { mutableStateOf(ConfigNotificaciones()) }
    var cargando by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        ApiClient.obtenerConfigNotificaciones().onSuccess { cfg = it }
        cargando = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .verticalScroll(rememberScrollState())
    ) {
        EncabezadoCurvoVerde(titulo = "Notificaciones", onVolver = onVolver, alto = 145)
        if (cargando) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VerdePrincipal)
            }
        } else {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Elige qué avisos quieres recibir y cuándo.", color = TextoSecundario, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())

                Text("Caducidad", fontWeight = FontWeight.Bold, color = TextoPrincipal, fontSize = 16.sp)
                Surface(shape = RoundedCornerShape(16.dp), color = Blanco, shadowElevation = 3.dp) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Productos por caducar", fontWeight = FontWeight.Bold, color = TextoPrincipal)
                                Text("Te avisamos antes de que se echen a perder", fontSize = 12.sp, color = TextoSecundario)
                            }
                            Switch(checked = cfg.caducidadActiva, onCheckedChange = { cfg = cfg.copy(caducidadActiva = it) })
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Avisarme con", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            listOf(1, 2, 3).forEach { d ->
                                FilterChip(
                                    selected = cfg.diasAviso == d,
                                    onClick = { cfg = cfg.copy(diasAviso = d) },
                                    label = { Text("$d ${if (d == 1) "día" else "días"}") }
                                )
                            }
                        }
                    }
                }

                Text("Recetas", fontWeight = FontWeight.Bold, color = TextoPrincipal, fontSize = 16.sp)
                Surface(shape = RoundedCornerShape(16.dp), color = Blanco, shadowElevation = 3.dp) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Receta sugerida del día", fontWeight = FontWeight.Bold, color = TextoPrincipal)
                            Text("Ideas con lo que tienes en casa", fontSize = 12.sp, color = TextoSecundario)
                        }
                        Switch(checked = cfg.recetaDiaActiva, onCheckedChange = { cfg = cfg.copy(recetaDiaActiva = it) })
                    }
                }

                Text("Despensa", fontWeight = FontWeight.Bold, color = TextoPrincipal, fontSize = 16.sp)
                Surface(shape = RoundedCornerShape(16.dp), color = Blanco, shadowElevation = 3.dp) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Productos agotados", fontWeight = FontWeight.Bold, color = TextoPrincipal)
                                Text("Para agregarlos a tu lista", fontSize = 12.sp, color = TextoSecundario)
                            }
                            Switch(checked = cfg.agotadosActiva, onCheckedChange = { cfg = cfg.copy(agotadosActiva = it) })
                        }
                        HorizontalDivider(color = Separador)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Recordatorio para escanear", fontWeight = FontWeight.Bold, color = TextoPrincipal)
                                Text("Cada domingo", fontSize = 12.sp, color = TextoSecundario)
                            }
                            Switch(checked = cfg.recordatorioEscaner, onCheckedChange = { cfg = cfg.copy(recordatorioEscaner = it) })
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        scope.launch {
                            ApiClient.guardarConfigNotificaciones(cfg)
                                .onSuccess {
                                    Toast.makeText(context, "Preferencias guardadas", Toast.LENGTH_SHORT).show()
                                    onVolver()
                                }
                                .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                        }
                    },
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text("Guardar cambios", fontWeight = FontWeight.SemiBold, color = Blanco, fontSize = 16.sp) }
            }
        }
    }
}

@Composable
fun PantallaRespaldos(onVolver: () -> Unit, onRestaurado: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var ultimo by remember { mutableStateOf<RespaldoInfo?>(null) }
    var procesando by remember { mutableStateOf(false) }
    var jsonParaDescargar by remember { mutableStateOf<String?>(null) }

    val guardarArchivoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val contenido = jsonParaDescargar
        if (uri != null && !contenido.isNullOrBlank()) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(contenido.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Respaldo descargado en tu teléfono", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Error al guardar archivo: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
        jsonParaDescargar = null
    }

    val importarArchivoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                procesando = true
                try {
                    val jsonLeido = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }

                    if (!jsonLeido.isNullOrBlank()) {
                        ApiClient.restaurarRespaldo(snapshotJson = jsonLeido)
                            .onSuccess {
                                Toast.makeText(
                                    context,
                                    "Restaurados ${it.ingredientesRestaurados} ingredientes y ${it.favoritosRestaurados} favoritos",
                                    Toast.LENGTH_LONG
                                ).show()
                                onRestaurado()
                            }
                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Archivo inválido: ${e.message}", Toast.LENGTH_LONG).show()
                }
                procesando = false
            }
        }
    }

    LaunchedEffect(Unit) {
        ApiClient.obtenerRespaldos().onSuccess { (u, _) -> ultimo = u }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EncabezadoCurvoVerde(titulo = "Respaldos y\nrestauración", onVolver = onVolver, alto = 148)
        Image(
            painter = painterResource(R.drawable.ilustracion_respaldo),
            contentDescription = null,
            modifier = Modifier.height(150.dp),
            contentScale = ContentScale.Fit
        )
        Text(
            "Protege y recupera tus datos\nde forma segura",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextoPrincipal.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(18.dp))
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(shape = RoundedCornerShape(20.dp), color = Separador) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(14.dp), color = Blanco, modifier = Modifier.size(52.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = VerdeOscuro, modifier = Modifier.size(30.dp))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Último respaldo", fontWeight = FontWeight.Bold, color = TextoPrincipal, fontSize = 16.sp)
                        Text(ultimo?.createdAt?.take(16)?.replace("T", " ") ?: "Aún sin respaldos", color = TextoPrincipal, fontSize = 14.sp)
                        if (ultimo != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VerdePrincipal, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(ultimo!!.estado, fontSize = 13.sp, color = TextoPrincipal)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        procesando = true
                        ApiClient.crearRespaldo()
                            .onSuccess { respaldo ->
                                ultimo = respaldo
                                if (!respaldo.snapshotJson.isNullOrBlank()) {
                                    jsonParaDescargar = respaldo.snapshotJson
                                    guardarArchivoLauncher.launch(respaldo.nombreArchivo)
                                } else {
                                    Toast.makeText(context, "Respaldo creado en la nube", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                        procesando = false
                    }
                },
                enabled = !procesando,
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text(if (procesando) "Procesando..." else "Crear respaldo", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Blanco) }

            OutlinedButton(
                onClick = {
                    importarArchivoLauncher.launch(arrayOf("application/json", "*/*"))
                },
                enabled = !procesando,
                shape = RoundedCornerShape(30.dp),
                border = BorderStroke(1.5.dp, VerdePrincipal),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("Importar respaldo", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = VerdePrincipal) }

            Text("¿Qué se respalda?", fontWeight = FontWeight.Bold, color = TextoPrincipal, fontSize = 16.sp)
            listOf("Perfil", "Despensa", "Favoritos").forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VerdePrincipal, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(item, fontSize = 15.sp, color = TextoPrincipal)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}


@Composable
fun PantallaMembresia(
    membresia: MembresiaInfo,
    onVolver: () -> Unit,
    onActualizada: (MembresiaInfo) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // pasos: 0 = detalle/comparativa (o mi membresia si ya es premium), 1 = plan, 2 = metodo pago, 3 = tarjeta/confirmacion
    var paso by remember { mutableIntStateOf(if (membresia.esPremium) 99 else 0) }
    var planElegido by remember { mutableStateOf("anual") }
    var metodoElegido by remember { mutableStateOf("tarjeta_credito") }
    var titular by remember { mutableStateOf(Sesion.nombre ?: "María Osuna") }
    var numeroTarjeta by remember { mutableStateOf("4242 4242 4242 4242") }
    var vencimiento by remember { mutableStateOf("12/28") }
    var cvv by remember { mutableStateOf("123") }
    var procesando by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .verticalScroll(rememberScrollState())
    ) {
        when (paso) {
            99 -> {
                EncabezadoCurvoVerde(titulo = "Mi membresía", onVolver = onVolver, alto = 148)
                Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Surface(shape = RoundedCornerShape(20.dp), color = VerdePrincipal, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Tu plan actual", color = Blanco.copy(alpha = 0.85f), fontSize = 13.sp)
                                Surface(shape = RoundedCornerShape(50.dp), color = VerdeClaro) {
                                    Text(membresia.estado.replaceFirstChar { it.uppercase() }, color = VerdeOscuro, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                            Text("Premium", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Blanco)
                            Text(
                                if (membresia.plan == "anual") "Premium Anual · \$499 MXN al año" else "Premium Mensual · \$69 MXN al mes",
                                color = Blanco.copy(alpha = 0.9f),
                                fontSize = 14.sp
                            )
                        }
                    }

                    Surface(shape = RoundedCornerShape(16.dp), color = Blanco, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Escaneos del refrigerador", color = TextoPrincipal, fontWeight = FontWeight.SemiBold)
                                Text("${membresia.escaneosHoy} de ${membresia.limiteEscaneos} hoy", color = VerdePrincipal, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { (membresia.escaneosHoy.toFloat() / membresia.limiteEscaneos.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                color = VerdePrincipal,
                                trackColor = Separador,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                            )
                            Text("• Recetas exclusivas desbloqueadas", color = TextoPrincipal, fontSize = 14.sp)
                            Text("• Método de pago: ${membresia.metodoPago ?: "Tarjeta"} ${membresia.ultimos4?.let { "•••• $it" } ?: ""}", color = TextoSecundario, fontSize = 13.sp)
                        }
                    }

                    Button(
                        onClick = { paso = 1 },
                        shape = RoundedCornerShape(30.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) { Text("Cambiar plan", color = Blanco, fontWeight = FontWeight.SemiBold) }

                    if (membresia.renovacionAuto) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    ApiClient.cancelarRenovacion().onSuccess {
                                        onActualizada(it)
                                        Toast.makeText(context, "Renovación automática cancelada", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) { Text("Cancelar renovación automática", color = RojoAlerta) }
                    }
                }
            }

            0 -> {
                EncabezadoCurvoVerde(titulo = "Membresía", onVolver = onVolver, alto = 155)
                Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("¡Descubre todo lo que puedes cocinar!", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal, textAlign = TextAlign.Center)
                    Text("Elige el plan que mejor se adapte a tu cocina.", color = TextoSecundario, textAlign = TextAlign.Center)

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(shape = RoundedCornerShape(18.dp), color = Blanco, shadowElevation = 3.dp, modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Gratuito", fontWeight = FontWeight.Bold, color = TextoPrincipal)
                                Text("\$0", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                                Text("5 escaneos/día", fontSize = 12.sp, color = TextoSecundario)
                            }
                        }
                        Surface(shape = RoundedCornerShape(18.dp), color = VerdePrincipal, shadowElevation = 4.dp, modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Premium", fontWeight = FontWeight.Bold, color = Blanco)
                                Text("\$69", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Blanco)
                                Text("MXN/mes · 30 escaneos/día", fontSize = 12.sp, color = Blanco.copy(alpha = 0.9f))
                            }
                        }
                    }

                    Button(
                        onClick = { paso = 1 },
                        shape = RoundedCornerShape(30.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) { Text("Obtener Premium", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Blanco) }

                    TextButton(onClick = onVolver) {
                        Text("Continuar con el plan gratuito", color = TextoPrincipal)
                    }
                }
            }

            1 -> {
                // Paso 1 de 3: Selección del plan
                Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BotonVolverCircular(onClick = { paso = 0 })
                        Spacer(Modifier.width(14.dp))
                        Text("Elige tu plan", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                    }
                    Text("Paso 1 de 3", color = TextoSecundario, fontSize = 13.sp)
                    LinearProgressIndicator(progress = { 0.33f }, color = VerdePrincipal, trackColor = Separador, modifier = Modifier.fillMaxWidth().height(6.dp))

                    listOf(
                        Triple("mensual", "Premium Mensual", "\$69 MXN / mes"),
                        Triple("anual", "Premium Anual (Ahorra 40%)", "\$499 MXN / año")
                    ).forEach { (clave, titulo, precio) ->
                        val sel = planElegido == clave
                        Surface(
                            onClick = { planElegido = clave },
                            shape = RoundedCornerShape(18.dp),
                            color = Blanco,
                            border = if (sel) BorderStroke(2.dp, VerdePrincipal) else null,
                            shadowElevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = sel, onClick = { planElegido = clave })
                                Column(Modifier.weight(1f)) {
                                    Text(titulo, fontWeight = FontWeight.Bold, color = TextoPrincipal)
                                    Text(precio, color = VerdePrincipal, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { paso = 2 },
                        shape = RoundedCornerShape(30.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text("Continuar al pago", color = Blanco, fontWeight = FontWeight.SemiBold) }
                }
            }

            2 -> {
                // Paso 2 de 3: Método de pago
                Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BotonVolverCircular(onClick = { paso = 1 })
                        Spacer(Modifier.width(14.dp))
                        Text("Método de pago", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                    }
                    Text("Paso 2 de 3", color = TextoSecundario, fontSize = 13.sp)
                    LinearProgressIndicator(progress = { 0.66f }, color = VerdePrincipal, trackColor = Separador, modifier = Modifier.fillMaxWidth().height(6.dp))

                    listOf(
                        Triple("tarjeta_credito", "Tarjeta de crédito", "Visa, Mastercard o American Express"),
                        Triple("tarjeta_debito", "Tarjeta de débito", "Paga directo con tu tarjeta bancaria"),
                        Triple("mercado_pago", "Mercado Pago", "Usa tu saldo o tarjetas guardadas"),
                        Triple("oxxo", "Efectivo en OXXO", "Paga en cualquier tienda OXXO del país")
                    ).forEach { (clave, titulo, sub) ->
                        val sel = metodoElegido == clave
                        Surface(
                            onClick = { metodoElegido = clave },
                            shape = RoundedCornerShape(16.dp),
                            color = Blanco,
                            border = if (sel) BorderStroke(2.dp, VerdePrincipal) else null,
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = sel, onClick = { metodoElegido = clave })
                                Column(Modifier.weight(1f)) {
                                    Text(titulo, fontWeight = FontWeight.Bold, color = TextoPrincipal)
                                    Text(sub, fontSize = 12.sp, color = TextoSecundario)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { paso = 3 },
                        shape = RoundedCornerShape(30.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text("Continuar", color = Blanco, fontWeight = FontWeight.SemiBold) }
                }
            }

            3 -> {
                // Paso 3 de 3: Confirmación de pago
                val monto = if (planElegido == "anual") "\$499.00 MXN" else "\$69.00 MXN"
                Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BotonVolverCircular(onClick = { paso = 2 })
                        Spacer(Modifier.width(14.dp))
                        Text("Confirmar pago", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                    }
                    Text("Paso 3 de 3", color = TextoSecundario, fontSize = 13.sp)
                    LinearProgressIndicator(progress = { 1f }, color = VerdePrincipal, trackColor = Separador, modifier = Modifier.fillMaxWidth().height(6.dp))

                    if (metodoElegido.startsWith("tarjeta")) {
                        CampoFigma(titular, { titular = it }, "Nombre del titular", Icons.Outlined.Person)
                        CampoFigma(numeroTarjeta, { numeroTarjeta = it }, "Número de tarjeta", Icons.Outlined.CreditCard, KeyboardType.Number)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CampoFigma(vencimiento, { vencimiento = it }, "MM/AA", Icons.Outlined.CalendarToday, modifier = Modifier.weight(1f))
                            CampoFigma(cvv, { cvv = it }, "CVV", Icons.Outlined.Lock, KeyboardType.Number, secreto = true, modifier = Modifier.weight(1f))
                        }
                    } else {
                        Surface(shape = RoundedCornerShape(16.dp), color = Blanco, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                if (metodoElegido == "oxxo") "Se generará una referencia de pago OXXO en TiDB Cloud."
                                else "Se procesará el pago con Mercado Pago de forma segura.",
                                modifier = Modifier.padding(16.dp),
                                color = TextoPrincipal
                            )
                        }
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                procesando = true
                                val ult4 = numeroTarjeta.filter { it.isDigit() }.takeLast(4).takeIf { it.length == 4 }
                                ApiClient.suscribirMembresia(planElegido, metodoElegido, ult4)
                                    .onSuccess { res ->
                                        onActualizada(res.membresia)
                                        Toast.makeText(
                                            context,
                                            if (res.estadoPago == "pendiente") "Referencia ${res.referencia} generada" else "¡Membresía Premium activada!",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        paso = 99
                                    }
                                    .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                procesando = false
                            }
                        },
                        enabled = !procesando,
                        shape = RoundedCornerShape(30.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) { Text(if (procesando) "Procesando pago..." else "Pagar ahora · $monto", color = Blanco, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
