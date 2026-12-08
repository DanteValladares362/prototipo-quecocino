package com.example.prototipo_quecocino

import com.example.prototipo_quecocino.BuildConfig

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max

data class Ingrediente(
    val nombre: String,
    val cantidad: Int,
    val categoria: String
)

object FridgeScanner {

    // Si el modelo cambia de nombre, solo edita esta línea (ver https://ai.google.dev/gemini-api/docs/models)
    private const val MODEL = "gemini-2.5-flash"
    private const val MAX_SIDE = 1280
    private const val MAX_PHOTOS = 8

    private val CATEGORIAS = listOf("Verdura", "Fruta", "Lácteos", "Carnes", "Enlatados", "Otros")

    private val PROMPT = """
        Eres el motor de reconocimiento de la app "¿Qué Cocino?".
        Las imágenes son fotos del MISMO refrigerador desde distintos ángulos (puede haber una sola).
        Identifica los alimentos y productos de cocina que SE VEN en las imágenes
        (ingredientes, bebidas, lácteos, huevos, salsas, condimentos, enlatados, empaques, etc.).

        Reglas:
        - No repitas un producto que aparece en varias fotos: cuéntalo una sola vez.
        - No inventes lo que no se ve. Si algo está tapado (por ejemplo, un recipiente con aluminio) y no puedes saber qué es, omítelo.
        - Ignora objetos que no son comida ni ingredientes (perfumes, envases de otras cosas, el mueble, etc.).
        - "nombre" en español, en singular y genérico (ej. "Huevo", "Leche", "Crema", "Azúcar glass", "Mayonesa", "Salsa de soya").
        - "cantidad": número entero aproximado de piezas/envases visibles.
        - "categoria": exactamente una de: ${CATEGORIAS.joinToString(", ")}.

        Responde SOLO con un arreglo JSON, sin texto extra, con este formato:
        [{"nombre":"Huevo","cantidad":12,"categoria":"Otros"}]
    """.trimIndent()

    suspend fun escanear(context: Context, uris: List<Uri>): Result<List<Ingrediente>> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(uris.isNotEmpty()) { "Selecciona al menos una foto." }
                require(BuildConfig.GEMINI_API_KEY.isNotBlank()) {
                    "Falta GEMINI_API_KEY en local.properties."
                }

                val imagenes = uris.take(MAX_PHOTOS).map { uriABase64(context, it) }
                val respuesta = llamarGemini(imagenes)
                parsear(respuesta)
            }
        }

    // ---------- Imagen -> Base64 (reducida) ----------
    private fun uriABase64(context: Context, uri: Uri): String {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE * 2) sample *= 2

        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val original = resolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: error("No se pudo leer la imagen.")

        val escala = MAX_SIDE.toFloat() / max(original.width, original.height)
        val bmp = if (escala < 1f)
            Bitmap.createScaledBitmap(
                original, (original.width * escala).toInt(), (original.height * escala).toInt(), true
            ) else original

        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    // ---------- Llamada REST a Gemini ----------
    private fun llamarGemini(imagenesBase64: List<String>): String {
        val parts = JSONArray().put(JSONObject().put("text", PROMPT))
        imagenesBase64.forEach { b64 ->
            parts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject().put("mime_type", "image/jpeg").put("data", b64)
                )
            )
        }

        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", parts)))
            .put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.2)
                    .put("responseMimeType", "application/json")
            )

        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 30_000
            readTimeout = 90_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", BuildConfig.GEMINI_API_KEY)
        }

        conn.outputStream.use { it.write(body.toString().toByteArray()) }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val texto = stream.bufferedReader().use { it.readText() }
        conn.disconnect()

        if (code !in 200..299) error("Error $code de la API: $texto")
        return texto
    }

    // ---------- JSON -> lista de Ingrediente ----------
    private fun parsear(respuesta: String): List<Ingrediente> {
        val textoModelo = JSONObject(respuesta)
            .getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts").getJSONObject(0)
            .getString("text")
            .replace("```json", "").replace("```", "").trim()

        val arr = JSONArray(textoModelo)
        val mapa = LinkedHashMap<String, Ingrediente>()

        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val nombre = o.optString("nombre").trim()
            if (nombre.isEmpty()) continue
            val cat = o.optString("categoria").let { if (it in CATEGORIAS) it else "Otros" }
            val cant = o.optInt("cantidad", 1).coerceAtLeast(1)
            val clave = nombre.lowercase()

            val previo = mapa[clave]
            mapa[clave] = if (previo == null) Ingrediente(nombre, cant, cat)
            else previo.copy(cantidad = max(previo.cantidad, cant))
        }
        return mapa.values.toList()
    }
}