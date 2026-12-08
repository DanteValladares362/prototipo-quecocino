package com.example.prototipo_quecocino

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object Sesion {
    private const val PREFS = "quecocino_sesion"
    private const val KEY_TOKEN = "token"
    private const val KEY_NOMBRE = "nombre"
    private const val KEY_CORREO = "correo"
    private const val KEY_PLAN = "plan"

    @Volatile var token: String? = null
    @Volatile var nombre: String? = null
    @Volatile var correo: String? = null
    @Volatile var plan: String = "gratuito"

    fun inicializar(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        token = prefs.getString(KEY_TOKEN, null)
        nombre = prefs.getString(KEY_NOMBRE, null)
        correo = prefs.getString(KEY_CORREO, null)
        plan = prefs.getString(KEY_PLAN, "gratuito") ?: "gratuito"
    }

    fun guardar(context: Context, token: String, nombre: String, correo: String, plan: String) {
        this.token = token
        this.nombre = nombre
        this.correo = correo
        this.plan = plan
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_NOMBRE, nombre)
            .putString(KEY_CORREO, correo)
            .putString(KEY_PLAN, plan)
            .apply()
    }

    fun cerrar(context: Context) {
        token = null
        nombre = null
        correo = null
        plan = "gratuito"
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}

object ApiClient {
    private val BASE = BuildConfig.API_URL.trimEnd('/')

    private suspend fun peticion(
        metodo: String,
        ruta: String,
        cuerpo: String? = null,
        auth: Boolean = true
    ): String = withContext(Dispatchers.IO) {
        try {
            val conn = (URL("$BASE/$ruta").openConnection() as HttpURLConnection).apply {
                requestMethod = metodo
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Content-Type", "application/json")
                if (auth) Sesion.token?.let { setRequestProperty("Authorization", "Bearer $it") }
                if (cuerpo != null) {
                    doOutput = true
                    outputStream.use { it.write(cuerpo.toByteArray()) }
                }
            }
            try {
                val code = conn.responseCode
                val texto = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val msg = runCatching { JSONObject(texto).getString("error") }
                        .getOrElse {
                            when (code) {
                                502, 503, 504 -> "El servicio en la nube no está disponible en este momento. Inténtalo más tarde."
                                401 -> "Tu sesión ha expirado. Inicia sesión nuevamente."
                                else -> "No se pudo completar la operación. Inténtalo más tarde."
                            }
                        }
                    error(msg)
                }
                texto
            } finally {
                conn.disconnect()
            }
        } catch (_: IOException) {
            error("No fue posible conectar con el servicio en la nube. Verifica tu conexión o inténtalo más tarde.")
        }
    }

    private fun guardarSesionDesdeJson(context: Context, json: String) {
        val o = JSONObject(json)
        Sesion.guardar(
            context = context,
            token = o.getString("token"),
            nombre = o.optString("nombre", "Usuario"),
            correo = o.optString("correo", ""),
            plan = o.optString("plan", "gratuito")
        )
    }

    // ---------- Auth (TiDB) ----------
    suspend fun login(context: Context, correo: String, password: String): Result<Unit> = runCatching {
        val body = JSONObject().put("correo", correo.trim()).put("password", password).toString()
        guardarSesionDesdeJson(context, peticion("POST", "auth/login", body, auth = false))
    }

    suspend fun registrar(context: Context, nombre: String, correo: String, password: String): Result<Unit> = runCatching {
        val body = JSONObject()
            .put("nombre", nombre.trim())
            .put("correo", correo.trim())
            .put("password", password)
            .toString()
        guardarSesionDesdeJson(context, peticion("POST", "auth/register", body, auth = false))
    }

    suspend fun recuperarPassword(correo: String): Result<Pair<String, String?>> = runCatching {
        val body = JSONObject().put("correo", correo.trim()).toString()
        val o = JSONObject(peticion("POST", "auth/recover", body, auth = false))
        o.optString("mensaje") to o.optString("codigoDemo").takeIf { it.isNotBlank() }
    }

    suspend fun restablecerPassword(correo: String, codigo: String, nuevaPassword: String): Result<String> = runCatching {
        val body = JSONObject()
            .put("correo", correo.trim())
            .put("codigo", codigo.trim())
            .put("nuevaPassword", nuevaPassword)
            .toString()
        JSONObject(peticion("POST", "auth/reset-password", body, auth = false)).optString("mensaje")
    }

    // ---------- Perfil (TiDB) ----------
    suspend fun obtenerPerfil(): Result<UsuarioPerfil> = runCatching {
        val o = JSONObject(peticion("GET", "profile"))
        UsuarioPerfil(
            id = o.optLong("id"),
            nombre = o.optString("nombre"),
            correo = o.optString("correo"),
            avatarKey = o.optString("avatarKey", "avatar_1"),
            plan = o.optString("plan", "gratuito"),
            estadoMembresia = o.optString("estadoMembresia", "activa"),
            notificacionesNoLeidas = o.optInt("notificacionesNoLeidas", 0)
        )
    }

    suspend fun actualizarPerfil(nombre: String, correo: String): Result<UsuarioPerfil> = runCatching {
        val body = JSONObject().put("nombre", nombre.trim()).put("correo", correo.trim()).toString()
        val o = JSONObject(peticion("PATCH", "profile", body))
        Sesion.nombre = o.optString("nombre", Sesion.nombre)
        Sesion.correo = o.optString("correo", Sesion.correo)
        UsuarioPerfil(
            id = o.optLong("id"),
            nombre = o.optString("nombre"),
            correo = o.optString("correo"),
            avatarKey = o.optString("avatarKey", "avatar_1")
        )
    }

    suspend fun cambiarPassword(actual: String, nueva: String): Result<String> = runCatching {
        val body = JSONObject().put("passwordActual", actual).put("passwordNueva", nueva).toString()
        JSONObject(peticion("PUT", "profile/password", body)).optString("mensaje")
    }

    // ---------- Despensa (TiDB) ----------
    suspend fun obtenerDespensa(soloPorCaducar: Boolean = false): Result<List<IngredienteDespensa>> = runCatching {
        val ruta = if (soloPorCaducar) "pantry?expiring=true" else "pantry"
        val arr = JSONObject(peticion("GET", ruta)).getJSONArray("items")
        List(arr.length()) { i -> parseIngrediente(arr.getJSONObject(i)) }
    }

    suspend fun agregarIngrediente(
        nombre: String,
        cantidad: Int,
        unidad: String,
        categoria: String,
        caducidad: String?
    ): Result<IngredienteDespensa> = runCatching {
        val body = JSONObject()
            .put("nombre", nombre.trim())
            .put("cantidad", cantidad)
            .put("unidad", unidad)
            .put("categoria", categoria)
            .put("caducidad", caducidad ?: JSONObject.NULL)
            .put("origen", "manual")
            .toString()
        parseIngrediente(JSONObject(peticion("POST", "pantry", body)).getJSONObject("item"))
    }

    suspend fun actualizarIngrediente(
        id: Long,
        nombre: String,
        cantidad: Int,
        unidad: String,
        categoria: String,
        caducidad: String?
    ): Result<IngredienteDespensa> = runCatching {
        val body = JSONObject()
            .put("nombre", nombre.trim())
            .put("cantidad", cantidad)
            .put("unidad", unidad)
            .put("categoria", categoria)
            .put("caducidad", caducidad ?: JSONObject.NULL)
            .toString()
        parseIngrediente(JSONObject(peticion("PATCH", "pantry/$id", body)).getJSONObject("item"))
    }

    suspend fun eliminarIngrediente(id: Long): Result<Unit> = runCatching {
        peticion("DELETE", "pantry/$id")
    }

    suspend fun guardarDespensa(items: List<ItemIng>): Result<Int> = runCatching {
        val arr = JSONArray()
        items.forEach {
            arr.put(
                JSONObject()
                    .put("nombre", it.nombre)
                    .put("cantidad", it.cantidad)
                    .put("categoria", it.categoria)
                    .put("caducidad", it.caducidad ?: JSONObject.NULL)
                    .put("origen", "escaner")
            )
        }
        JSONObject(peticion("POST", "pantry/bulk", arr.toString())).getInt("guardados")
    }

    suspend fun agregarAListaCompras(nombre: String, cantidad: String): Result<Unit> = runCatching {
        val body = JSONObject().put("nombre", nombre).put("cantidad", cantidad).toString()
        peticion("POST", "pantry/shopping-list", body)
    }

    // ---------- Recetas (MongoDB + Despensa TiDB) ----------
    suspend fun obtenerRecetas(
        query: String = "",
        categoria: String = "Todas",
        tiempo: String = "",
        dificultad: String = "Todas",
        disponibilidad: String = "todas"
    ): Result<List<Receta>> = runCatching {
        val params = buildList {
            if (query.isNotBlank()) add("q=${URLEncoder.encode(query.trim(), "UTF-8")}")
            if (categoria != "Todas") add("categoria=${URLEncoder.encode(categoria, "UTF-8")}")
            if (tiempo.isNotBlank()) add("tiempo=${URLEncoder.encode(tiempo, "UTF-8")}")
            if (dificultad != "Todas") add("dificultad=${URLEncoder.encode(dificultad, "UTF-8")}")
            if (disponibilidad != "todas") add("disponibilidad=${URLEncoder.encode(disponibilidad, "UTF-8")}")
        }
        val qs = if (params.isEmpty()) "" else "?" + params.joinToString("&")
        val arr = JSONObject(peticion("GET", "recipes$qs")).getJSONArray("recetas")
        List(arr.length()) { i -> parseReceta(arr.getJSONObject(i)) }
    }

    suspend fun obtenerReceta(id: String): Result<Receta> = runCatching {
        parseReceta(JSONObject(peticion("GET", "recipes/$id")).getJSONObject("receta"))
    }

    suspend fun finalizarReceta(id: String, estrellas: Int, tiempoRealMin: Int?): Result<ResumenRecetaTerminada> = runCatching {
        val body = JSONObject().put("estrellas", estrellas).apply {
            if (tiempoRealMin != null) put("tiempoRealMin", tiempoRealMin)
        }.toString()
        val o = JSONObject(peticion("POST", "recipes/$id/finish", body))
        val descArr = o.optJSONArray("descontados") ?: JSONArray()
        val cadArr = o.optJSONArray("caducabanPronto") ?: JSONArray()
        ResumenRecetaTerminada(
            mensaje = o.optString("mensaje", "¡Buen provecho!"),
            titulo = o.optString("titulo"),
            tiempoRealMin = o.optInt("tiempoRealMin"),
            descontados = List(descArr.length()) { i ->
                val d = descArr.getJSONObject(i)
                DescuentoDespensa(d.optString("nombre"), d.optString("descontado"))
            },
            caducabanPronto = List(cadArr.length()) { i -> cadArr.getString(i) }
        )
    }

    // ---------- Favoritos (TiDB + MongoDB) ----------
    suspend fun obtenerFavoritos(): Result<List<Receta>> = runCatching {
        val arr = JSONObject(peticion("GET", "favorites")).getJSONArray("favoritos")
        List(arr.length()) { i -> parseReceta(arr.getJSONObject(i)) }
    }

    suspend fun toggleFavorito(recetaId: String, marcar: Boolean): Result<Boolean> = runCatching {
        if (marcar) peticion("POST", "favorites/$recetaId", "{}")
        else peticion("DELETE", "favorites/$recetaId")
        marcar
    }

    // ---------- Notificaciones (TiDB) ----------
    suspend fun obtenerNotificaciones(): Result<Pair<Int, List<NotificacionItem>>> = runCatching {
        val o = JSONObject(peticion("GET", "notifications"))
        val arr = o.getJSONArray("notificaciones")
        val lista = List(arr.length()) { i ->
            val n = arr.getJSONObject(i)
            NotificacionItem(
                id = n.getLong("id"),
                tipo = n.optString("tipo", "sistema"),
                titulo = n.optString("titulo"),
                mensaje = n.optString("mensaje"),
                accionTexto = n.optString("accionTexto").takeIf { it.isNotBlank() && it != "null" },
                accionRuta = n.optString("accionRuta").takeIf { it.isNotBlank() && it != "null" },
                leida = n.optBoolean("leida", false),
                createdAt = n.optString("createdAt")
            )
        }
        o.optInt("noLeidas", 0) to lista
    }

    suspend fun marcarNotificacionesLeidas(): Result<Unit> = runCatching {
        peticion("POST", "notifications/read-all", "{}")
    }

    suspend fun obtenerConfigNotificaciones(): Result<ConfigNotificaciones> = runCatching {
        val o = JSONObject(peticion("GET", "notifications/settings"))
        ConfigNotificaciones(
            caducidadActiva = o.optBoolean("caducidadActiva", true),
            diasAviso = o.optInt("diasAviso", 2),
            recetaDiaActiva = o.optBoolean("recetaDiaActiva", true),
            horaAviso = o.optString("horaAviso", "08:00"),
            agotadosActiva = o.optBoolean("agotadosActiva", true),
            recordatorioEscaner = o.optBoolean("recordatorioEscaner", false)
        )
    }

    suspend fun guardarConfigNotificaciones(cfg: ConfigNotificaciones): Result<Unit> = runCatching {
        val body = JSONObject()
            .put("caducidadActiva", cfg.caducidadActiva)
            .put("diasAviso", cfg.diasAviso)
            .put("recetaDiaActiva", cfg.recetaDiaActiva)
            .put("horaAviso", cfg.horaAviso)
            .put("agotadosActiva", cfg.agotadosActiva)
            .put("recordatorioEscaner", cfg.recordatorioEscaner)
            .toString()
        peticion("PUT", "notifications/settings", body)
    }

    // ---------- Membresía (TiDB) ----------
    suspend fun obtenerMembresia(): Result<MembresiaInfo> = runCatching {
        parseMembresia(JSONObject(peticion("GET", "membership")).getJSONObject("membresia"))
    }

    suspend fun suscribirMembresia(plan: String, metodo: String, ultimos4: String? = null): Result<ResultadoPago> = runCatching {
        val body = JSONObject().put("plan", plan).put("metodo", metodo).apply {
            if (!ultimos4.isNullOrBlank()) put("ultimos4", ultimos4)
        }.toString()
        val o = JSONObject(peticion("POST", "membership/subscribe", body))
        val m = parseMembresia(o.getJSONObject("membresia"))
        if (m.esPremium) Sesion.plan = m.plan
        ResultadoPago(
            estadoPago = o.optString("estadoPago", "exitoso"),
            referencia = o.optString("referencia"),
            montoMxn = o.optDouble("montoMxn", 0.0),
            membresia = m
        )
    }

    suspend fun confirmarOxxo(): Result<MembresiaInfo> = runCatching {
        val m = parseMembresia(JSONObject(peticion("POST", "membership/confirm-oxxo", "{}")).getJSONObject("membresia"))
        if (m.esPremium) Sesion.plan = m.plan
        m
    }

    suspend fun cancelarRenovacion(): Result<MembresiaInfo> = runCatching {
        parseMembresia(JSONObject(peticion("POST", "membership/cancel", "{}")).getJSONObject("membresia"))
    }

    // ---------- Respaldos (TiDB + Descarga local) ----------
    suspend fun obtenerRespaldos(): Result<Pair<RespaldoInfo?, List<RespaldoInfo>>> = runCatching {
        val o = JSONObject(peticion("GET", "backups"))
        val arr = o.getJSONArray("respaldos")
        val lista = List(arr.length()) { i -> parseRespaldo(arr.getJSONObject(i)) }
        val ultimo = o.optJSONObject("ultimo")?.let { parseRespaldo(it) }
        ultimo to lista
    }

    suspend fun crearRespaldo(): Result<RespaldoInfo> = runCatching {
        parseRespaldo(JSONObject(peticion("POST", "backups", "{}")))
    }

    suspend fun restaurarRespaldo(backupId: Long? = null, snapshotJson: String? = null): Result<ResultadoRestauracion> = runCatching {
        val body = JSONObject().apply {
            if (backupId != null) put("backupId", backupId)
            if (!snapshotJson.isNullOrBlank()) put("snapshot", JSONObject(snapshotJson))
        }.toString()
        val o = JSONObject(peticion("POST", "backups/restore", body))
        ResultadoRestauracion(
            ingredientesRestaurados = o.optInt("ingredientesRestaurados", 0),
            favoritosRestaurados = o.optInt("favoritosRestaurados", 0)
        )
    }

    // ---------- Parsers JSON ----------
    private fun parseIngrediente(o: JSONObject) = IngredienteDespensa(
        id = o.getLong("id"),
        nombre = o.optString("nombre"),
        cantidad = o.optInt("cantidad", 1),
        unidad = o.optString("unidad", "piezas"),
        categoria = o.optString("categoria", "Otros"),
        caducidad = o.optString("caducidad").takeIf { it.isNotBlank() && it != "null" },
        diasRestantes = if (o.isNull("diasRestantes")) null else o.optInt("diasRestantes"),
        origen = o.optString("origen", "manual"),
        imagenKey = o.optString("imagenKey", "ing_generico")
    )

    private fun parseReceta(o: JSONObject): Receta {
        val ingsArr = o.optJSONArray("ingredientes") ?: JSONArray()
        val pasosArr = o.optJSONArray("pasos") ?: JSONArray()
        val cadArr = o.optJSONArray("caducanPronto") ?: JSONArray()
        val faltArr = o.optJSONArray("faltantes") ?: JSONArray()

        return Receta(
            id = o.getString("id"),
            titulo = o.optString("titulo"),
            categoria = o.optString("categoria", "Comidas"),
            tiempoMin = o.optInt("tiempoMin", 20),
            dificultad = o.optString("dificultad", "Fácil"),
            porciones = o.optInt("porciones", 2),
            premium = o.optBoolean("premium", false),
            imagenKey = o.optString("imagenKey", "receta_pasta_verduras"),
            esFavorita = o.optBoolean("esFavorita", false),
            tienenCount = o.optInt("tienenCount", 0),
            totalIngredientes = o.optInt("totalIngredientes", ingsArr.length()),
            faltanCount = o.optInt("faltanCount", 0),
            disponibilidad = o.optString("disponibilidad", "faltan_pocos"),
            caducanPronto = List(cadArr.length()) { i ->
                val c = cadArr.getJSONObject(i)
                CaducaProntoInfo(c.optString("nombre"), c.optInt("diasRestantes"))
            },
            faltantes = List(faltArr.length()) { i -> faltArr.getString(i) },
            ingredientes = List(ingsArr.length()) { i ->
                val ing = ingsArr.getJSONObject(i)
                IngredienteReceta(
                    nombre = ing.optString("nombre"),
                    cantidad = ing.optInt("cantidad", 1),
                    unidad = ing.optString("unidad", "g"),
                    disponible = ing.optBoolean("disponible", false),
                    diasCaducidad = if (ing.isNull("diasCaducidad")) null else ing.optInt("diasCaducidad")
                )
            },
            pasos = List(pasosArr.length()) { i ->
                val p = pasosArr.getJSONObject(i)
                val necArr = p.optJSONArray("necesitas") ?: JSONArray()
                PasoReceta(
                    orden = p.optInt("orden", i + 1),
                    titulo = p.optString("titulo"),
                    descripcion = p.optString("descripcion"),
                    necesitas = List(necArr.length()) { j -> necArr.getString(j) },
                    temporizadorSeg = p.optInt("temporizador_seg", 0),
                    fuego = p.optString("fuego", "medio")
                )
            }
        )
    }

    private fun parseMembresia(o: JSONObject) = MembresiaInfo(
        plan = o.optString("plan", "gratuito"),
        estado = o.optString("estado", "activa"),
        esPremium = o.optBoolean("esPremium", false),
        metodoPago = o.optString("metodoPago").takeIf { it.isNotBlank() && it != "null" },
        ultimos4 = o.optString("ultimos4").takeIf { it.isNotBlank() && it != "null" },
        fechaActivacion = o.optString("fechaActivacion").takeIf { it.isNotBlank() && it != "null" },
        proximoCobro = o.optString("proximoCobro").takeIf { it.isNotBlank() && it != "null" },
        renovacionAuto = o.optBoolean("renovacionAuto", false),
        escaneosHoy = o.optInt("escaneosHoy", 0),
        limiteEscaneos = o.optInt("limiteEscaneos", 5)
    )

    private fun parseRespaldo(o: JSONObject) = RespaldoInfo(
        id = o.getLong("id"),
        nombreArchivo = o.optString("nombreArchivo", "que-cocino_respaldo.json"),
        estado = o.optString("estado", "Completado"),
        createdAt = o.optString("createdAt"),
        snapshotJson = o.optJSONObject("snapshot")?.toString(2)
    )
}


