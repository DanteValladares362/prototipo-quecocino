package com.example.prototipo_quecocino

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.prototipo_quecocino.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PantallaSplash(onFinalizar: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(1200)
        onFinalizar()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VerdeClaro),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.logo_quecocino),
                contentDescription = "¿Qué Cocino?",
                modifier = Modifier.size(200.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(12.dp))
            Image(
                painter = painterResource(R.drawable.titulo_quecocino),
                contentDescription = "¿Qué Cocino?",
                modifier = Modifier.width(260.dp),
                contentScale = ContentScale.FillWidth
            )
        }
    }
}

@Composable
fun PantallaLogin(
    onExito: () -> Unit,
    onRegistro: () -> Unit,
    onRecuperar: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var correo by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var cargando by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.height(16.dp))
        Image(
            painter = painterResource(R.drawable.logo_quecocino),
            contentDescription = "Logo ¿Qué Cocino?",
            modifier = Modifier.size(190.dp),
            contentScale = ContentScale.Fit
        )
        Image(
            painter = painterResource(R.drawable.titulo_quecocino),
            contentDescription = "¿Qué Cocino?",
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(92.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(24.dp))

        CampoFigma(
            valor = correo,
            onCambio = { correo = it },
            etiqueta = "Usuario (correo)",
            icono = Icons.Outlined.Person,
            tipo = KeyboardType.Email
        )
        Spacer(Modifier.height(16.dp))
        CampoFigma(
            valor = pass,
            onCambio = { pass = it },
            etiqueta = "Contraseña",
            icono = Icons.Outlined.Key,
            tipo = KeyboardType.Password,
            secreto = true
        )

        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = RojoAlerta, fontSize = 13.sp, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(26.dp))
        Button(
            onClick = {
                scope.launch {
                    cargando = true
                    error = null
                    ApiClient.login(context, correo, pass)
                        .onSuccess { onExito() }
                        .onFailure { error = it.message }
                    cargando = false
                }
            },
            enabled = !cargando && correo.isNotBlank() && pass.isNotBlank(),
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
            modifier = Modifier
                .width(220.dp)
                .height(48.dp)
        ) {
            Text(
                if (cargando) "Entrando..." else "Iniciar sesión",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = Blanco
            )
        }

        Spacer(Modifier.height(14.dp))
        TextButton(onClick = onRecuperar) {
            Text(
                "¿Olvidaste la Contraseña?",
                color = VerdePrincipal.copy(alpha = 0.85f),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        TextButton(onClick = onRegistro) {
            Text(
                "¿Sin cuenta? Regístrate aquí",
                color = VerdePrincipal,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PantallaRegistro(onExito: () -> Unit, onVolver: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var cargando by remember { mutableStateOf(false) }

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
                .padding(top = 18.dp, start = 20.dp, end = 20.dp, bottom = 8.dp)
        ) {
            BotonVolverCircular(onClick = onVolver, modifier = Modifier.align(Alignment.TopStart))
            Image(
                painter = painterResource(R.drawable.logo_quecocino),
                contentDescription = "Logo",
                modifier = Modifier
                    .size(110.dp)
                    .align(Alignment.Center),
                contentScale = ContentScale.Fit
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(VerdeClaro.copy(alpha = 0.65f))
                .padding(horizontal = 28.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Crea tu cuenta", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
            Spacer(Modifier.height(4.dp))
            Text("Comienza tu experiencia", fontSize = 15.sp, color = TextoPrincipal.copy(alpha = 0.75f))
            Spacer(Modifier.height(22.dp))

            CampoFigma(nombre, { nombre = it }, "Nombre completo", Icons.Outlined.Person)
            Spacer(Modifier.height(14.dp))
            CampoFigma(correo, { correo = it }, "Correo electrónico", Icons.Outlined.Email, KeyboardType.Email)
            Spacer(Modifier.height(14.dp))
            CampoFigma(pass, { pass = it }, "Contraseña", Icons.Outlined.Key, KeyboardType.Password, secreto = true)
            Spacer(Modifier.height(14.dp))
            CampoFigma(pass2, { pass2 = it }, "Confirmar contraseña", Icons.Outlined.Key, KeyboardType.Password, secreto = true)

            error?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = RojoAlerta, fontSize = 13.sp, textAlign = TextAlign.Center)
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    when {
                        nombre.trim().length < 2 -> error = "Ingresa tu nombre completo"
                        pass.length < 6 -> error = "La contraseña debe tener al menos 6 caracteres"
                        pass != pass2 -> error = "Las contraseñas no coinciden"
                        else -> scope.launch {
                            cargando = true
                            error = null
                            ApiClient.registrar(context, nombre, correo, pass)
                                .onSuccess { onExito() }
                                .onFailure { error = it.message }
                            cargando = false
                        }
                    }
                },
                enabled = !cargando && nombre.isNotBlank() && correo.isNotBlank() && pass.isNotBlank(),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                modifier = Modifier
                    .width(220.dp)
                    .height(48.dp)
            ) {
                Text(
                    if (cargando) "Creando..." else "Crear cuenta",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Blanco
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun PantallaRecuperar(onVolver: () -> Unit) {
    val scope = rememberCoroutineScope()
    var correo by remember { mutableStateOf("") }
    var codigo by remember { mutableStateOf("") }
    var nuevaPass by remember { mutableStateOf("") }
    var codigoEnviado by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var cargando by remember { mutableStateOf(false) }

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
                .padding(top = 18.dp, start = 20.dp, end = 20.dp)
        ) {
            BotonVolverCircular(onClick = onVolver, modifier = Modifier.align(Alignment.TopStart))
            Image(
                painter = painterResource(R.drawable.logo_quecocino),
                contentDescription = "Logo",
                modifier = Modifier
                    .size(160.dp)
                    .align(Alignment.Center)
                    .padding(top = 24.dp),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(VerdeClaro.copy(alpha = 0.65f))
                .padding(horizontal = 28.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Recuperar contraseña",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextoPrincipal,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (!codigoEnviado) "Ingresa tu correo y te enviaremos un código"
                else "Ingresa el código de 6 dígitos y tu nueva contraseña",
                fontSize = 15.sp,
                color = TextoPrincipal.copy(alpha = 0.75f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))

            CampoFigma(
                valor = correo,
                onCambio = { correo = it },
                etiqueta = "Correo electrónico",
                icono = Icons.Outlined.Email,
                tipo = KeyboardType.Email,
                enabled = !codigoEnviado
            )

            if (codigoEnviado) {
                Spacer(Modifier.height(14.dp))
                CampoFigma(
                    valor = codigo,
                    onCambio = { codigo = it },
                    etiqueta = "Código de 6 dígitos",
                    icono = Icons.Outlined.LockReset,
                    tipo = KeyboardType.Number
                )
                Spacer(Modifier.height(14.dp))
                CampoFigma(
                    valor = nuevaPass,
                    onCambio = { nuevaPass = it },
                    etiqueta = "Nueva contraseña",
                    icono = Icons.Outlined.Key,
                    tipo = KeyboardType.Password,
                    secreto = true
                )
            }

            mensaje?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = VerdeOscuro, fontSize = 13.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
            }
            error?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = RojoAlerta, fontSize = 13.sp, textAlign = TextAlign.Center)
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    scope.launch {
                        cargando = true
                        error = null
                        if (!codigoEnviado) {
                            ApiClient.recuperarPassword(correo)
                                .onSuccess { (msg, demo) ->
                                    codigoEnviado = true
                                    mensaje = if (demo != null) "$msg (Código demo: $demo)" else msg
                                }
                                .onFailure { error = it.message }
                        } else {
                            ApiClient.restablecerPassword(correo, codigo, nuevaPass)
                                .onSuccess { msg ->
                                    mensaje = msg
                                    onVolver()
                                }
                                .onFailure { error = it.message }
                        }
                        cargando = false
                    }
                },
                enabled = !cargando && correo.isNotBlank() && (!codigoEnviado || (codigo.length == 6 && nuevaPass.length >= 6)),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VerdePrincipal),
                modifier = Modifier
                    .width(220.dp)
                    .height(48.dp)
            ) {
                Text(
                    when {
                        cargando -> "Procesando..."
                        codigoEnviado -> "Actualizar"
                        else -> "Enviar código"
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Blanco
                )
            }

            Spacer(Modifier.height(20.dp))
            TextButton(onClick = onVolver) {
                Text("Volver al inicio de sesión", color = TextoPrincipal.copy(alpha = 0.8f), fontSize = 15.sp)
            }
        }
    }
}
