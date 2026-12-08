package com.example.prototipo_quecocino

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.example.prototipo_quecocino.ui.theme.FondoPantalla
import com.example.prototipo_quecocino.ui.theme.Prototipo_quecocinoTheme
import kotlinx.coroutines.launch
import java.io.File

private sealed interface RutaApp {
    data object Splash : RutaApp
    data object Login : RutaApp
    data object Registro : RutaApp
    data object Recuperar : RutaApp
    data object Principal : RutaApp

    // Flujo EscÃ¡ner
    data object EscanerInicio : RutaApp
    data object EscanerRevisar : RutaApp
    data object EscanerCargando : RutaApp
    data object EscanerResultados : RutaApp

    // Flujo Despensa
    data class DetalleIngrediente(val ingrediente: IngredienteDespensa?) : RutaApp

    // Flujo Recetas
    data class DetalleReceta(val receta: Receta) : RutaApp
    data class CocinandoReceta(val receta: Receta) : RutaApp
    data class RecetaTerminada(val resumen: ResumenRecetaTerminada) : RutaApp

    // Flujo Perfil y Notificaciones
    data object MisDatos : RutaApp
    data object Membresia : RutaApp
    data object Notificaciones : RutaApp
    data object AjustesNotificaciones : RutaApp
    data object Respaldos : RutaApp
    data object CambiarPassword : RutaApp
    data object CerrarSesion : RutaApp
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Sesion.inicializar(this)
        setContent {
            Prototipo_quecocinoTheme {
                AppQueCocino()
            }
        }
    }
}

@Composable
fun AppQueCocino() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var ruta by remember { mutableStateOf<RutaApp>(RutaApp.Splash) }
    var tab by remember { mutableStateOf(TabPrincipal.INICIO) }
    var despensaTabCaducar by remember { mutableStateOf(false) }

    // Estado de datos sincronizados con API REST (TiDB + MongoDB)
    var perfil by remember { mutableStateOf(UsuarioPerfil(nombre = Sesion.nombre ?: "", correo = Sesion.correo ?: "")) }
    var membresia by remember { mutableStateOf(MembresiaInfo()) }
    var despensa by remember { mutableStateOf<List<IngredienteDespensa>>(emptyList()) }
    var recetas by remember { mutableStateOf<List<Receta>>(emptyList()) }
    var favoritos by remember { mutableStateOf<List<Receta>>(emptyList()) }
    var notificaciones by remember { mutableStateOf<List<NotificacionItem>>(emptyList()) }
    var noLeidas by remember { mutableIntStateOf(0) }

    // Estados de disponibilidad de servicios en la nube (TiDB / MongoDB)
    var errorDespensa by remember { mutableStateOf<String?>(null) }
    var errorRecetas by remember { mutableStateOf<String?>(null) }

    var queryRecetas by remember { mutableStateOf("") }
    var filtrosRecetas by remember { mutableStateOf(FiltrosRecetas()) }
    var cargandoRecetas by remember { mutableStateOf(false) }
    var cargandoFavoritos by remember { mutableStateOf(false) }

    // Estado del escÃ¡ner (mÃ¡ximo 5 fotos en plan gratuito; a partir de la 6.Âª muestra anuncio Premium)
    var fotos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var errorEscaner by remember { mutableStateOf<String?>(null) }
    var guardandoEscaner by remember { mutableStateOf(false) }
    var camUri by remember { mutableStateOf<Uri?>(null) }
    val itemsEscaneados = remember { mutableStateListOf<ItemIng>() }
    var fotosGratuitasUsadas by remember { mutableIntStateOf(0) }
    var mostrarAnuncioPremium by remember { mutableStateOf(false) }
    val limiteGratis = 5

    fun recargarRecetas(q: String = queryRecetas, f: FiltrosRecetas = filtrosRecetas) {
        scope.launch {
            cargandoRecetas = true
            ApiClient.obtenerRecetas(q, f.categoria, f.tiempo, f.dificultad, f.disponibilidad)
                .onSuccess {
                    recetas = it
                    errorRecetas = null
                }
                .onFailure {
                    recetas = emptyList()
                    errorRecetas = it.message ?: "El servicio de recetas (MongoDB) no está disponible en este momento."
                }
            cargandoRecetas = false
        }
    }

    fun recargarDespensa() {
        scope.launch {
            ApiClient.obtenerDespensa()
                .onSuccess {
                    despensa = it
                    errorDespensa = null
                }
                .onFailure {
                    despensa = emptyList()
                    errorDespensa = it.message ?: "El servicio de despensa (TiDB) no está disponible en este momento."
                }
        }
    }

    fun recargarTodo() {
        if (Sesion.token == null) return
        scope.launch {
            ApiClient.obtenerPerfil().onSuccess {
                perfil = it
                noLeidas = it.notificacionesNoLeidas
            }
            ApiClient.obtenerMembresia().onSuccess { membresia = it }
            recargarDespensa()
            ApiClient.obtenerFavoritos()
                .onSuccess { favoritos = it }
                .onFailure { favoritos = emptyList() }
            ApiClient.obtenerNotificaciones().onSuccess { (n, lista) ->
                noLeidas = n
                notificaciones = lista
            }
            recargarRecetas()
        }
    }

    fun toggleFavorito(receta: Receta) {
        val nuevoEstado = !receta.esFavorita
        scope.launch {
            ApiClient.toggleFavorito(receta.id, nuevoEstado)
                .onSuccess {
                    recetas = recetas.map { if (it.id == receta.id) it.copy(esFavorita = nuevoEstado) else it }
                    val actual = ruta
                    if (actual is RutaApp.DetalleReceta && actual.receta.id == receta.id) {
                        ruta = RutaApp.DetalleReceta(actual.receta.copy(esFavorita = nuevoEstado))
                    }
                    ApiClient.obtenerFavoritos()
                .onSuccess { favoritos = it }
                .onFailure { favoritos = emptyList() }
                }
                .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
        }
    }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) camUri?.let {
            if (!membresia.esPremium) {
                if (fotosGratuitasUsadas >= limiteGratis) {
                    mostrarAnuncioPremium = true
                    return@let
                }
                fotosGratuitasUsadas += 1
            }
            fotos = listOf(it)
            errorEscaner = null
            ruta = RutaApp.EscanerRevisar
        }
    }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isNotEmpty()) {
            if (!membresia.esPremium) {
                val restantes = (limiteGratis - fotosGratuitasUsadas).coerceAtLeast(0)
                if (restantes == 0) {
                    mostrarAnuncioPremium = true
                    return@rememberLauncherForActivityResult
                }
                if (uris.size > restantes) {
                    fotos = uris.take(restantes)
                    fotosGratuitasUsadas = limiteGratis
                    errorEscaner = null
                    ruta = RutaApp.EscanerRevisar
                    mostrarAnuncioPremium = true
                } else {
                    fotosGratuitasUsadas += uris.size
                    fotos = uris
                    errorEscaner = null
                    ruta = RutaApp.EscanerRevisar
                }
            } else {
                fotos = uris
                errorEscaner = null
                ruta = RutaApp.EscanerRevisar
            }
        }
    }

    fun abrirCamara() {
        if (!membresia.esPremium && fotosGratuitasUsadas >= limiteGratis) {
            mostrarAnuncioPremium = true
            return
        }
        val dir = File(context.cacheDir, "fotos").apply { mkdirs() }
        val archivo = File.createTempFile("refri_", ".jpg", dir)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
        camUri = uri
        camara.launch(uri)
    }

    fun abrirGaleria() {
        if (!membresia.esPremium && fotosGratuitasUsadas >= limiteGratis) {
            mostrarAnuncioPremium = true
            return
        }
        galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    LaunchedEffect(ruta) {
        if (ruta == RutaApp.EscanerCargando) {
            FridgeScanner.escanear(context, fotos)
                .onSuccess { lista ->
                    itemsEscaneados.clear()
                    itemsEscaneados.addAll(lista.map { ItemIng(it.nombre, it.cantidad, it.categoria) })
                    ruta = RutaApp.EscanerResultados
                }
                .onFailure {
                    errorEscaner = it.message ?: "OcurriÃ³ un error al analizar"
                    ruta = RutaApp.EscanerRevisar
                }
        }
    }

    BackHandler(enabled = ruta != RutaApp.Principal && ruta != RutaApp.Login && ruta != RutaApp.Splash) {
        ruta = when (ruta) {
            RutaApp.Registro, RutaApp.Recuperar -> RutaApp.Login
            RutaApp.EscanerRevisar, RutaApp.EscanerCargando, RutaApp.EscanerResultados -> RutaApp.EscanerInicio
            is RutaApp.CocinandoReceta -> {
                val r = (ruta as RutaApp.CocinandoReceta).receta
                RutaApp.DetalleReceta(r)
            }
            RutaApp.AjustesNotificaciones -> RutaApp.Notificaciones
            else -> RutaApp.Principal
        }
    }

    when (val r = ruta) {
        RutaApp.Splash -> PantallaSplash {
            if (Sesion.token != null) {
                ruta = RutaApp.Principal
                recargarTodo()
            } else {
                ruta = RutaApp.Login
            }
        }

        RutaApp.Login -> PantallaLogin(
            onExito = {
                ruta = RutaApp.Principal
                tab = TabPrincipal.INICIO
                recargarTodo()
            },
            onRegistro = { ruta = RutaApp.Registro },
            onRecuperar = { ruta = RutaApp.Recuperar }
        )

        RutaApp.Registro -> PantallaRegistro(
            onExito = {
                ruta = RutaApp.Principal
                tab = TabPrincipal.INICIO
                recargarTodo()
            },
            onVolver = { ruta = RutaApp.Login }
        )

        RutaApp.Recuperar -> PantallaRecuperar(onVolver = { ruta = RutaApp.Login })

        RutaApp.Principal -> Scaffold(
            containerColor = FondoPantalla,
            bottomBar = {
                QueCocinoBottomBar(
                    tabActual = tab,
                    onSelectTab = { nuevo ->
                        tab = nuevo
                        if (nuevo == TabPrincipal.FAVORITOS) {
                            scope.launch {
                                cargandoFavoritos = true
                                ApiClient.obtenerFavoritos()
                .onSuccess { favoritos = it }
                .onFailure { favoritos = emptyList() }
                                cargandoFavoritos = false
                            }
                        } else if (nuevo == TabPrincipal.RECETAS) {
                            recargarRecetas()
                        } else if (nuevo == TabPrincipal.DESPENSA || nuevo == TabPrincipal.INICIO) {
                            recargarDespensa()
                        }
                    }
                )
            }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                when (tab) {
                    TabPrincipal.INICIO -> PantallaHome(
                        nombreUsuario = perfil.nombre.ifBlank { Sesion.nombre ?: "Chef" },
                        noLeidas = noLeidas,
                        despensa = despensa,
                        errorDespensa = errorDespensa,
                        recetasRecomendadas = recetas.take(6),
                        onIrNotificaciones = { ruta = RutaApp.Notificaciones },
                        onIrPerfil = { tab = TabPrincipal.PERFIL },
                        onIrBuscador = { tab = TabPrincipal.RECETAS },
                        onIrEscaner = { ruta = RutaApp.EscanerInicio },
                        onIrDespensa = { cad ->
                            despensaTabCaducar = cad
                            tab = TabPrincipal.DESPENSA
                        },
                        onAbrirIngrediente = { ing -> ruta = RutaApp.DetalleIngrediente(ing) },
                        onAbrirReceta = { rec -> ruta = RutaApp.DetalleReceta(rec) },
                        onToggleFavorito = ::toggleFavorito
                    )

                    TabPrincipal.DESPENSA -> PantallaDespensa(
                        despensa = despensa,
                        errorServicio = errorDespensa,
                        onReintentar = { recargarDespensa() },
                        tabInicialCaducar = despensaTabCaducar,
                        onCambioTab = { despensaTabCaducar = it },
                        onAbrirIngrediente = { ing -> ruta = RutaApp.DetalleIngrediente(ing) },
                        onAgregarManual = { ruta = RutaApp.DetalleIngrediente(null) },
                        onEscanear = { ruta = RutaApp.EscanerInicio },
                        onVerRecetas = { tab = TabPrincipal.RECETAS }
                    )

                    TabPrincipal.RECETAS -> PantallaRecetas(
                        recetas = recetas,
                        errorServicio = errorRecetas,
                        onReintentar = { recargarRecetas() },
                        query = queryRecetas,
                        filtros = filtrosRecetas,
                        cargando = cargandoRecetas,
                        onCambioQuery = { q ->
                            queryRecetas = q
                            recargarRecetas(q = q)
                        },
                        onCambioFiltros = { f ->
                            filtrosRecetas = f
                            recargarRecetas(f = f)
                        },
                        onAbrirReceta = { rec -> ruta = RutaApp.DetalleReceta(rec) },
                        onToggleFavorito = ::toggleFavorito
                    )

                    TabPrincipal.FAVORITOS -> PantallaFavoritos(
                        favoritos = favoritos,
                        cargando = cargandoFavoritos,
                        onIrBuscar = { tab = TabPrincipal.RECETAS },
                        onAbrirReceta = { rec -> ruta = RutaApp.DetalleReceta(rec) },
                        onToggleFavorito = ::toggleFavorito
                    )

                    TabPrincipal.PERFIL -> PantallaPerfil(
                        perfil = perfil,
                        membresia = membresia,
                        onMisDatos = { ruta = RutaApp.MisDatos },
                        onMembresia = { ruta = RutaApp.Membresia },
                        onNotificaciones = { ruta = RutaApp.Notificaciones },
                        onRespaldos = { ruta = RutaApp.Respaldos },
                        onCambiarPassword = { ruta = RutaApp.CambiarPassword },
                        onCerrarSesion = { ruta = RutaApp.CerrarSesion }
                    )
                }
            }
        }

        RutaApp.EscanerInicio -> PantallaEscanear(
            membresia = membresia.copy(limiteEscaneos = limiteGratis),
            escaneosUsados = fotosGratuitasUsadas,
            mostrarAnuncioPremium = mostrarAnuncioPremium,
            onCerrarAnuncioPremium = { mostrarAnuncioPremium = false },
            onIrMembresia = { ruta = RutaApp.Membresia },
            onFotoCapturada = { uri ->
                if (!membresia.esPremium) {
                    if (fotosGratuitasUsadas >= limiteGratis) {
                        mostrarAnuncioPremium = true
                        return@PantallaEscanear
                    }
                    fotosGratuitasUsadas += 1
                }
                fotos = listOf(uri)
                errorEscaner = null
                ruta = RutaApp.EscanerRevisar
            },
            onGaleria = ::abrirGaleria,
            onVolver = { ruta = RutaApp.Principal }
        )

        RutaApp.EscanerRevisar -> PantallaRevisar(
            fotos = fotos,
            error = errorEscaner,
            onVolver = { ruta = RutaApp.EscanerInicio },
            onIdentificar = { errorEscaner = null; ruta = RutaApp.EscanerCargando }
        )

        RutaApp.EscanerCargando -> PantallaCargando()

        RutaApp.EscanerResultados -> PantallaResultados(
            items = itemsEscaneados,
            guardando = guardandoEscaner,
            error = errorEscaner,
            onGuardar = {
                val marcados = itemsEscaneados.filter { it.marcado }
                scope.launch {
                    guardandoEscaner = true
                    errorEscaner = null
                    ApiClient.guardarDespensa(marcados)
                        .onSuccess { n ->
                            Toast.makeText(context, "$n ingredientes guardados en la despensa", Toast.LENGTH_LONG).show()
                            fotos = emptyList()
                            tab = TabPrincipal.DESPENSA
                            despensaTabCaducar = false
                            ruta = RutaApp.Principal
                            recargarTodo()
                        }
                        .onFailure { errorEscaner = "No fue posible guardar, inténtalo de nuevo más tarde" }
                    guardandoEscaner = false
                }
            }
        )

        is RutaApp.DetalleIngrediente -> PantallaDetalleIngrediente(
            ingrediente = r.ingrediente,
            onVolver = { ruta = RutaApp.Principal },
            onGuardado = {
                ruta = RutaApp.Principal
                recargarTodo()
            }
        )

        is RutaApp.DetalleReceta -> PantallaDetalleReceta(
            receta = r.receta,
            esUsuarioPremium = membresia.esPremium,
            onVolver = { ruta = RutaApp.Principal },
            onToggleFavorito = { toggleFavorito(r.receta) },
            onEmpezarCocinar = { ruta = RutaApp.CocinandoReceta(r.receta) },
            onIrPremium = { ruta = RutaApp.Membresia }
        )

        is RutaApp.CocinandoReceta -> PantallaPasoReceta(
            receta = r.receta,
            onSalir = { ruta = RutaApp.DetalleReceta(r.receta) },
            onTerminar = { resumen ->
                ruta = RutaApp.RecetaTerminada(resumen)
                recargarTodo()
            }
        )

        is RutaApp.RecetaTerminada -> PantallaRecetaTerminada(
            resumen = r.resumen,
            onIrFavoritos = {
                tab = TabPrincipal.FAVORITOS
                ruta = RutaApp.Principal
            },
            onIrRecetas = {
                tab = TabPrincipal.RECETAS
                ruta = RutaApp.Principal
            }
        )

        RutaApp.MisDatos -> PantallaMisDatos(
            perfil = perfil,
            onVolver = { ruta = RutaApp.Principal },
            onActualizado = {
                ruta = RutaApp.Principal
                recargarTodo()
            }
        )

        RutaApp.Membresia -> PantallaMembresia(
            membresia = membresia,
            onVolver = { ruta = RutaApp.Principal },
            onActualizada = { membresia = it }
        )

        RutaApp.Notificaciones -> PantallaNotificaciones(
            notificaciones = notificaciones,
            noLeidas = noLeidas,
            onVolver = { ruta = RutaApp.Principal },
            onMarcarLeidas = {
                scope.launch {
                    ApiClient.marcarNotificacionesLeidas().onSuccess {
                        notificaciones = notificaciones.map { it.copy(leida = true) }
                        noLeidas = 0
                    }
                }
            },
            onAjustes = { ruta = RutaApp.AjustesNotificaciones },
            onAccionRuta = { destino ->
                when (destino) {
                    "despensa_caducar" -> {
                        despensaTabCaducar = true
                        tab = TabPrincipal.DESPENSA
                    }
                    "despensa" -> {
                        despensaTabCaducar = false
                        tab = TabPrincipal.DESPENSA
                    }
                    else -> tab = TabPrincipal.RECETAS
                }
                ruta = RutaApp.Principal
            }
        )

        RutaApp.AjustesNotificaciones -> PantallaAjustesNotificaciones(onVolver = { ruta = RutaApp.Notificaciones })

        RutaApp.Respaldos -> PantallaRespaldos(
            onVolver = { ruta = RutaApp.Principal },
            onRestaurado = { recargarTodo() }
        )

        RutaApp.CambiarPassword -> PantallaCambiarPassword(onVolver = { ruta = RutaApp.Principal })

        RutaApp.CerrarSesion -> PantallaCerrarSesion(
            onConfirmar = {
                Sesion.cerrar(context)
                despensa = emptyList()
                favoritos = emptyList()
                notificaciones = emptyList()
                ruta = RutaApp.Login
            },
            onCancelar = { ruta = RutaApp.Principal }
        )
    }
}





