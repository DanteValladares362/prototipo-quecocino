package com.example.prototipo_quecocino

import androidx.annotation.DrawableRes
import java.text.Normalizer
import java.util.Locale

data class EstiloRecetaFallback(
    val emoji: String,
    val fondoInicioHex: Long,
    val fondoFinHex: Long,
    val platoHex: Long
)

private val REGEX_ACENTOS = Regex("\\p{InCombiningDiacriticalMarks}+")
private val REGEX_SEPARADOR = Regex("[^a-z0-9]+")

private val PALABRAS_PROCESADO_TOMATE = setOf(
    "salsa", "pure", "pasta", "catsup", "ketchup", "jugo", "lata", "molido", "concentrado"
)

private val FRASES_INGREDIENTE_EMOJI: List<Pair<String, String>> = listOf(
    "arroz con leche" to "\uD83C\uDF6E",      // 🍮
    "crema de cacahuate" to "\uD83E\uDD5C",   // 🥜
    "mantequilla de mani" to "\uD83E\uDD5C",  // 🥜
    "queso crema" to "\uD83E\uDDC0",          // 🧀
    "media crema" to "\uD83E\uDED9",          // 🫙
    "crema acida" to "\uD83E\uDED9",          // 🫙
    "aceite de oliva" to "\uD83E\uDED2",      // 🫒
    "salsa de tomate" to "\uD83E\uDED9",      // 🫙
    "pure de tomate" to "\uD83E\uDED9",       // 🫙
    "chile morron" to "\uD83E\uDED1",         // 🫑
    "pimiento morron" to "\uD83E\uDED1",      // 🫑
    "pan de caja" to "\uD83C\uDF5E",          // 🍞
    "pan molido" to "\uD83C\uDF5E",           // 🍞
    "carne molida" to "\uD83E\uDD69",         // 🥩
    "pechuga de pollo" to "\uD83C\uDF57",     // 🍗
    "agua mineral" to "\uD83D\uDCA7",         // 💧
    "leche de almendra" to "\uD83E\uDD5B",    // 🥛
    "leche de coco" to "\uD83E\uDD5B",        // 🥛
    "leche evaporada" to "\uD83E\uDD5B",      // 🥛
    "leche condensada" to "\uD83E\uDD5B"      // 🥛
)

private val PALABRAS_INGREDIENTE_EMOJI: Map<String, String> = mapOf(
    // Lácteos (evita mostrar leche para todo)
    "queso" to "\uD83E\uDDC0",        // 🧀
    "panela" to "\uD83E\uDDC0",
    "oaxaca" to "\uD83E\uDDC0",
    "manchego" to "\uD83E\uDDC0",
    "mozzarella" to "\uD83E\uDDC0",
    "cheddar" to "\uD83E\uDDC0",
    "parmesano" to "\uD83E\uDDC0",
    "cotija" to "\uD83E\uDDC0",
    "gouda" to "\uD83E\uDDC0",
    "requeson" to "\uD83E\uDDC0",
    "asadero" to "\uD83E\uDDC0",
    "mantequilla" to "\uD83E\uDDC8",  // 🧈
    "margarina" to "\uD83E\uDDC8",
    "ghee" to "\uD83E\uDDC8",
    "helado" to "\uD83C\uDF68",       // 🍨
    "nieve" to "\uD83C\uDF68",
    "flan" to "\uD83C\uDF6E",         // 🍮
    "natilla" to "\uD83C\uDF6E",
    "yogur" to "\uD83E\uDD63",        // 🥣
    "yogurt" to "\uD83E\uDD63",
    "kefir" to "\uD83E\uDD63",
    "jocoque" to "\uD83E\uDD63",
    "crema" to "\uD83E\uDED9",        // 🫙
    "chantilly" to "\uD83E\uDED9",
    "nata" to "\uD83E\uDED9",
    "leche" to "\uD83E\uDD5B",        // 🥛

    // Verduras (evita mostrar lechuga para todo)
    "cebolla" to "\uD83E\uDDC5",      // 🧅
    "cebollin" to "\uD83E\uDDC5",
    "chalote" to "\uD83E\uDDC5",
    "puerro" to "\uD83E\uDDC5",
    "poro" to "\uD83E\uDDC5",
    "ajo" to "\uD83E\uDDC4",          // 🧄
    "papa" to "\uD83E\uDD54",         // 🥔
    "patata" to "\uD83E\uDD54",
    "camote" to "\uD83C\uDF60",       // 🍠
    "batata" to "\uD83C\uDF60",
    "chile" to "\uD83C\uDF36\uFE0F",  // 🌶️
    "jalapeno" to "\uD83C\uDF36\uFE0F",
    "serrano" to "\uD83C\uDF36\uFE0F",
    "habanero" to "\uD83C\uDF36\uFE0F",
    "poblano" to "\uD83C\uDF36\uFE0F",
    "chipotle" to "\uD83C\uDF36\uFE0F",
    "guajillo" to "\uD83C\uDF36\uFE0F",
    "pimiento" to "\uD83E\uDED1",     // 🫑
    "morron" to "\uD83E\uDED1",
    "aguacate" to "\uD83E\uDD51",     // 🥑
    "guacamole" to "\uD83E\uDD51",
    "champinon" to "\uD83C\uDF44",    // 🍄
    "hongo" to "\uD83C\uDF44",
    "seta" to "\uD83C\uDF44",
    "portobello" to "\uD83C\uDF44",
    "berenjena" to "\uD83C\uDF46",    // 🍆
    "calabaza" to "\uD83C\uDF83",     // 🎃
    "chicharo" to "\uD83E\uDEDB",     // 🫛
    "guisante" to "\uD83E\uDEDB",
    "ejote" to "\uD83E\uDEDB",
    "edamame" to "\uD83E\uDEDB",
    "haba" to "\uD83E\uDEDB",
    "vainita" to "\uD83E\uDEDB",
    "aceituna" to "\uD83E\uDED2",     // 🫒
    "oliva" to "\uD83E\uDED2",
    "frijol" to "\uD83E\uDED8",       // 🫘
    "lenteja" to "\uD83E\uDED8",
    "garbanzo" to "\uD83E\uDED8",
    "alubia" to "\uD83E\uDED8",
    "soya" to "\uD83E\uDED8",
    "tomate" to "\uD83C\uDF45",       // 🍅
    "jitomate" to "\uD83C\uDF45",
    "zanahoria" to "\uD83E\uDD55",    // 🥕
    "brocoli" to "\uD83E\uDD66",      // 🥦
    "coliflor" to "\uD83E\uDD66",
    "elote" to "\uD83C\uDF3D",        // 🌽
    "maiz" to "\uD83C\uDF3D",
    "pepino" to "\uD83E\uDD52",       // 🥒
    "calabacita" to "\uD83E\uDD52",
    "calabacin" to "\uD83E\uDD52",
    "zucchini" to "\uD83E\uDD52",
    "espinaca" to "\uD83C\uDF3F",     // 🌿
    "acelga" to "\uD83C\uDF3F",
    "cilantro" to "\uD83C\uDF3F",
    "perejil" to "\uD83C\uDF3F",
    "epazote" to "\uD83C\uDF3F",
    "albahaca" to "\uD83C\uDF3F",
    "hierbabuena" to "\uD83C\uDF3F",
    "menta" to "\uD83C\uDF3F",
    "nopal" to "\uD83C\uDF35",        // 🌵
    "apio" to "\uD83C\uDF3F",
    "romero" to "\uD83C\uDF3F",
    "arugula" to "\uD83C\uDF3F",
    "lechuga" to "\uD83E\uDD6C",      // 🥬
    "col" to "\uD83E\uDD6C",
    "repollo" to "\uD83E\uDD6C",

    // Frutas
    "platano" to "\uD83C\uDF4C",      // 🍌
    "banana" to "\uD83C\uDF4C",
    "fresa" to "\uD83C\uDF53",        // 🍓
    "frambuesa" to "\uD83C\uDF53",
    "zarzamora" to "\uD83E\uDED0",    // 🫐
    "arandano" to "\uD83E\uDED0",
    "blueberry" to "\uD83E\uDED0",
    "uva" to "\uD83C\uDF47",          // 🍇
    "sandia" to "\uD83C\uDF49",       // 🍉
    "melon" to "\uD83C\uDF48",        // 🍈
    "pina" to "\uD83C\uDF4D",         // 🍍
    "limon" to "\uD83C\uDF4B",        // 🍋
    "lima" to "\uD83C\uDF4B",
    "naranja" to "\uD83C\uDF4A",      // 🍊
    "mandarina" to "\uD83C\uDF4A",
    "toronja" to "\uD83C\uDF4A",
    "mango" to "\uD83E\uDD6D",        // 🥭
    "durazno" to "\uD83C\uDF51",      // 🍑
    "melocoton" to "\uD83C\uDF51",
    "pera" to "\uD83C\uDF50",         // 🍐
    "cereza" to "\uD83C\uDF52",       // 🍒
    "kiwi" to "\uD83E\uDD5D",         // 🥝
    "coco" to "\uD83E\uDD65",         // 🥥
    "manzana" to "\uD83C\uDF4E",      // 🍎

    // Carnes, huevos y mariscos
    "huevo" to "\uD83E\uDD5A",        // 🥚
    "clara" to "\uD83E\uDD5A",
    "pollo" to "\uD83C\uDF57",        // 🍗
    "pechuga" to "\uD83C\uDF57",
    "muslo" to "\uD83C\uDF57",
    "alita" to "\uD83C\uDF57",
    "pavo" to "\uD83C\uDF57",
    "tocino" to "\uD83E\uDD53",       // 🥓
    "jamon" to "\uD83E\uDD53",
    "salchicha" to "\uD83E\uDD53",
    "chorizo" to "\uD83E\uDD53",
    "salami" to "\uD83E\uDD53",
    "pepperoni" to "\uD83E\uDD53",
    "longaniza" to "\uD83E\uDD53",
    "carne" to "\uD83E\uDD69",        // 🥩
    "res" to "\uD83E\uDD69",
    "bistec" to "\uD83E\uDD69",
    "arrachera" to "\uD83E\uDD69",
    "cerdo" to "\uD83E\uDD69",
    "chuleta" to "\uD83E\uDD69",
    "filete" to "\uD83E\uDD69",
    "atun" to "\uD83D\uDC1F",         // 🐟
    "pescado" to "\uD83D\uDC1F",
    "salmon" to "\uD83D\uDC1F",
    "tilapia" to "\uD83D\uDC1F",
    "mojarra" to "\uD83D\uDC1F",
    "sardina" to "\uD83D\uDC1F",
    "camaron" to "\uD83C\uDF64",      // 🍤
    "langostino" to "\uD83C\uDF64",

    // Despensa, granos, pan, condimentos y bebidas
    "pan" to "\uD83C\uDF5E",          // 🍞
    "bolillo" to "\uD83E\uDD56",      // 🥖
    "baguette" to "\uD83E\uDD56",
    "tortilla" to "\uD83E\uDED3",     // 🫓
    "tostada" to "\uD83E\uDED3",
    "totopo" to "\uD83E\uDED3",
    "croissant" to "\uD83E\uDD50",    // 🥐
    "galleta" to "\uD83C\uDF6A",      // 🍪
    "arroz" to "\uD83C\uDF5A",        // 🍚
    "pasta" to "\uD83C\uDF5D",        // 🍝
    "espagueti" to "\uD83C\uDF5D",
    "spaghetti" to "\uD83C\uDF5D",
    "fettuccine" to "\uD83C\uDF5D",
    "macarron" to "\uD83C\uDF5D",
    "fideo" to "\uD83C\uDF5D",
    "lasana" to "\uD83C\uDF5D",
    "aceite" to "\uD83E\uDED2",       // 🫒
    "vinagre" to "\uD83E\uDED9",      // 🫙
    "salsa" to "\uD83E\uDED9",
    "catsup" to "\uD83E\uDED9",
    "ketchup" to "\uD83E\uDED9",
    "mayonesa" to "\uD83E\uDED9",
    "mostaza" to "\uD83E\uDED9",
    "mermelada" to "\uD83E\uDED9",
    "aderezo" to "\uD83E\uDED9",
    "pure" to "\uD83E\uDED9",
    "miel" to "\uD83C\uDF6F",         // 🍯
    "maple" to "\uD83C\uDF6F",
    "sal" to "\uD83E\uDDC2",          // 🧂
    "pimienta" to "\uD83E\uDDC2",
    "azucar" to "\uD83E\uDDC2",
    "harina" to "\uD83E\uDDC2",
    "canela" to "\uD83E\uDDC2",
    "comino" to "\uD83E\uDDC2",
    "oregano" to "\uD83E\uDDC2",
    "vainilla" to "\uD83E\uDDC2",
    "cafe" to "\u2615",               // ☕
    "te" to "\uD83C\uDF75",           // 🍵
    "manzanilla" to "\uD83C\uDF75",
    "chocolate" to "\uD83C\uDF6B",    // 🍫
    "cacao" to "\uD83C\uDF6B",
    "nuez" to "\uD83E\uDD5C",         // 🥜
    "almendra" to "\uD83E\uDD5C",
    "cacahuate" to "\uD83E\uDD5C",
    "pistache" to "\uD83E\uDD5C",
    "avena" to "\uD83E\uDD63",        // 🥣
    "cereal" to "\uD83E\uDD63",
    "agua" to "\uD83D\uDCA7",         // 💧
    "jugo" to "\uD83E\uDDC3",         // 🧃
    "nectar" to "\uD83E\uDDC3",
    "refresco" to "\uD83E\uDD64",     // 🥤
    "soda" to "\uD83E\uDD64",
    "lata" to "\uD83E\uDD6B",         // 🥫
    "enlatado" to "\uD83E\uDD6B"
)

fun normalizarTextoVisual(texto: String): String {
    val sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
        .replace(REGEX_ACENTOS, "")
    return sinAcentos.lowercase(Locale.ROOT).trim()
}

private fun tokenizar(textoNorm: String): List<String> =
    textoNorm.split(REGEX_SEPARADOR).filter { it.isNotEmpty() }

private fun singularizar(token: String): String {
    if (token.endsWith("ces") && token.length > 4) return token.dropLast(3) + "z"
    if (token.endsWith("es") && token.length > 4 && !token.endsWith("tes") && !token.endsWith("ses")) {
        return token.dropLast(2)
    }
    if (token.endsWith("s") && token.length > 3) return token.dropLast(1)
    return token
}

@DrawableRes
fun drawableIngrediente(nombre: String): Int? {
    val n = normalizarTextoVisual(nombre)
    val tokens = tokenizar(n)
    val bases = tokens.map(::singularizar)
    val esProcesadoTomate = bases.any { it in PALABRAS_PROCESADO_TOMATE }

    return when {
        ("tomate" in bases || "jitomate" in bases) && !esProcesadoTomate -> R.drawable.ing_tomate
        "zanahoria" in bases -> R.drawable.ing_zanahoria
        "lechuga" in bases -> R.drawable.ing_lechuga
        "brocoli" in bases -> R.drawable.ing_brocoli
        "maiz" in bases || "elote" in bases -> R.drawable.ing_elote
        "pepino" in bases || "calabacita" in bases || "calabacin" in bases || "zucchini" in bases ->
            R.drawable.ing_pepino
        else -> null
    }
}

fun emojiCategoria(categoria: String): String {
    val cat = normalizarTextoVisual(categoria)
    return when {
        cat.startsWith("verdur") -> "\uD83E\uDD57"   // 🥗
        cat.startsWith("frut") -> "\uD83C\uDF4E"     // 🍎
        cat.startsWith("lacte") -> "\uD83E\uDDC0"    // 🧀
        cat.startsWith("carn") -> "\uD83E\uDD69"     // 🥩
        cat.startsWith("enlat") -> "\uD83E\uDD6B"    // 🥫
        else -> "\uD83C\uDF7D\uFE0F"                 // 🍽️
    }
}

fun emojiIngrediente(nombre: String, categoria: String): String {
    val n = normalizarTextoVisual(nombre)
    if (n.isBlank()) return emojiCategoria(categoria)

    for ((frase, emoji) in FRASES_INGREDIENTE_EMOJI) {
        if (Regex("\\b${Regex.escape(frase)}\\b").containsMatchIn(n)) {
            return emoji
        }
    }

    val tokens = tokenizar(n)
    for (token in tokens) {
        PALABRAS_INGREDIENTE_EMOJI[token]?.let { return it }
        val base = singularizar(token)
        PALABRAS_INGREDIENTE_EMOJI[base]?.let { return it }
    }

    return emojiCategoria(categoria)
}

/**
 * Resuelve la foto local solo cuando corresponde realmente al platillo para evitar
 * que varias recetas muestren la misma sopa por tener imagenKey duplicada o genérica.
 */
@DrawableRes
fun drawableRecetaEspecifico(
    imagenKey: String,
    titulo: String = "",
    categoria: String = ""
): Int? {
    val t = normalizarTextoVisual(titulo)
    val cat = normalizarTextoVisual(categoria)

    // 1. Coincidencia directa por título real de la receta
    if (t.isNotBlank()) {
        when {
            "lenteja" in t -> return R.drawable.receta_sopa_lentejas
            "quesadilla" in t -> return R.drawable.receta_quesadillas
            "chilaquil" in t -> return R.drawable.receta_chilaquiles_verdes
            "mantequilla" in t && "pasta" in t -> return R.drawable.receta_pasta_mantequilla
            "papa" in t -> return R.drawable.receta_papas_limon
            "sandwich" in t -> return R.drawable.receta_sandwich_queso
            "pollo" in t && "limon" in t -> return R.drawable.receta_pollo_limon
            "carlota" in t -> return R.drawable.receta_carlota_limon
            "arroz con leche" in t -> return R.drawable.receta_arroz_leche
            "sopa" in t || "caldo" in t || "crema" in t || "pozole" in t -> return null
            "cesar" in t -> return R.drawable.receta_ensalada_cesar
            "omelette" in t || "tortilla de huevo" in t -> return R.drawable.receta_omelette_queso
            "camaron" in t -> return R.drawable.receta_camarones_roca
            "alfredo" in t || "fettuccine" in t -> return R.drawable.receta_pasta_alfredo
            "salpicon" in t || "atun" in t -> return R.drawable.receta_salpicon_atun
            "taco" in t || "fajita" in t -> return R.drawable.receta_tacos_pollo
            "pasta" in t || "espagueti" in t || "spaghetti" in t || "tallarin" in t ->
                return R.drawable.receta_pasta_verduras
            "ensalada" in t -> return R.drawable.receta_ensalada_cesar
        }

        // Si el título ya describe claramente otro tipo de plato (sopas distintas a lentejas,
        // postres, desayunos, pollo/carne sin tacos, etc.), evitamos forzar una foto incorrecta.
        val esOtroPlatilloDefinido =
            "sopa" in t || "caldo" in t || "crema" in t || "pozole" in t ||
                "arroz" in t || "hotcake" in t || "panqueque" in t || "flan" in t ||
                "pastel" in t || "pay" in t || "gelatina" in t || "licuado" in t ||
                "smoothie" in t || "avena" in t || "chilaquil" in t || "mollete" in t ||
                "sandwich" in t || "tostada" in t || "quesadilla" in t || "enchilada" in t ||
                "pollo" in t || "bistec" in t || "carne" in t || "pescado" in t ||
                "salmon" in t || "huevo" in t || cat == "postres" || cat == "sopas"
        if (esOtroPlatilloDefinido) return null
    }

    // 2. Respaldo por imagenKey solo si no es una sopa genérica aplicada a otra categoría
    return when (imagenKey) {
        "receta_ensalada_cesar" -> R.drawable.receta_ensalada_cesar
        "receta_omelette_queso" -> R.drawable.receta_omelette_queso
        "receta_camarones_roca" -> R.drawable.receta_camarones_roca
        "receta_tacos_pollo" -> R.drawable.receta_tacos_pollo
        "receta_pasta_alfredo" -> R.drawable.receta_pasta_alfredo
        "receta_salpicon_atun" -> R.drawable.receta_salpicon_atun
        "receta_quesadillas" -> R.drawable.receta_quesadillas
        "receta_pasta_mantequilla" -> R.drawable.receta_pasta_mantequilla
        "receta_papas_limon" -> R.drawable.receta_papas_limon
        "receta_sandwich_queso" -> R.drawable.receta_sandwich_queso
        "receta_pollo_limon" -> R.drawable.receta_pollo_limon
        "receta_carlota_limon" -> R.drawable.receta_carlota_limon
        "receta_chilaquiles_verdes" -> R.drawable.receta_chilaquiles_verdes
        "receta_arroz_leche" -> R.drawable.receta_arroz_leche
        "receta_sopa_lentejas" -> if (t.isBlank() || "lenteja" in t) R.drawable.receta_sopa_lentejas else null
        "receta_pasta_verduras" -> if (t.isBlank() || "pasta" in t) R.drawable.receta_pasta_verduras else null
        else -> null
    }
}

fun estiloFallbackReceta(titulo: String, categoria: String): EstiloRecetaFallback {
    val t = normalizarTextoVisual(titulo)
    val cat = normalizarTextoVisual(categoria)

    return when {
        "licuado" in t || "smoothie" in t || "malteada" in t || "jugo" in t ->
            EstiloRecetaFallback("\uD83E\uDD64", 0xFFFCE4EC, 0xFFF8BBD0, 0xFFFFFFFF) // 🥤
        "arroz con leche" in t || "flan" in t || "natilla" in t || "pudin" in t ->
            EstiloRecetaFallback("\uD83C\uDF6E", 0xFFFFF3E0, 0xFFFFE0B2, 0xFFFFFFFF) // 🍮
        "hotcake" in t || "panqueque" in t || "crepa" in t || "waffle" in t ->
            EstiloRecetaFallback("\uD83E\uDD5E", 0xFFFFF8E1, 0xFFFFECB3, 0xFFFFFFFF) // 🥞
        "pastel" in t || "pay" in t || "tarta" in t || "brownie" in t || "galleta" in t || cat == "postres" ->
            EstiloRecetaFallback("\uD83C\uDF70", 0xFFFCE4EC, 0xFFFFE0B2, 0xFFFFFFFF) // 🍰
        "crema" in t ->
            EstiloRecetaFallback("\uD83E\uDD63", 0xFFFFF3E0, 0xFFFFCCBC, 0xFFFFFFFF) // 🥣
        "sopa" in t || "caldo" in t || "pozole" in t || "consome" in t || cat == "sopas" ->
            EstiloRecetaFallback("\uD83C\uDF72", 0xFFE8F5E9, 0xFFC8E6C9, 0xFFFFFFFF) // 🍲
        "avena" in t || "cereal" in t || "yogur" in t ->
            EstiloRecetaFallback("\uD83E\uDD63", 0xFFF1F8E9, 0xFFDCEDC8, 0xFFFFFFFF) // 🥣
        "chilaquil" in t || "huevo" in t || "huevos" in t ->
            EstiloRecetaFallback("\uD83C\uDF73", 0xFFFFF8E1, 0xFFFFE082, 0xFFFFFFFF) // 🍳
        "sandwich" in t || "torta" in t || "mollete" in t || "baguette" in t || "panini" in t ->
            EstiloRecetaFallback("\uD83E\uDD6A", 0xFFFFF3E0, 0xFFFFE0B2, 0xFFFFFFFF) // 🥪
        "quesadilla" in t || "enchilada" in t || "burrito" in t || "tostada" in t ->
            EstiloRecetaFallback("\uD83C\uDF2E", 0xFFE8F5E9, 0xFFFFE0B2, 0xFFFFFFFF) // 🌮
        "pollo" in t || "pechuga" in t || "muslo" in t ->
            EstiloRecetaFallback("\uD83C\uDF57", 0xFFFFF3E0, 0xFFFFCC80, 0xFFFFFFFF) // 🍗
        "carne" in t || "bistec" in t || "res" in t || "cerdo" in t || "chuleta" in t ->
            EstiloRecetaFallback("\uD83E\uDD69", 0xFFFFEBEE, 0xFFFFCDD2, 0xFFFFFFFF) // 🥩
        "pescado" in t || "salmon" in t || "tilapia" in t || "filete" in t ->
            EstiloRecetaFallback("\uD83D\uDC1F", 0xFFE0F7FA, 0xFFB2EBF2, 0xFFFFFFFF) // 🐟
        "arroz" in t || "risotto" in t || "paella" in t ->
            EstiloRecetaFallback("\uD83C\uDF5B", 0xFFFFFDE7, 0xFFFFF59D, 0xFFFFFFFF) // 🍛
        "ensalada" in t || cat == "ensaladas" ->
            EstiloRecetaFallback("\uD83E\uDD57", 0xFFE8F5E9, 0xFFC8E6C9, 0xFFFFFFFF) // 🥗
        cat == "desayunos" ->
            EstiloRecetaFallback("\uD83C\uDF73", 0xFFFFF8E1, 0xFFFFE0B2, 0xFFFFFFFF) // 🍳
        cat == "cenas" ->
            EstiloRecetaFallback("\uD83E\uDD59", 0xFFE8F5E9, 0xFFDCEDC8, 0xFFFFFFFF) // 🥙
        else ->
            EstiloRecetaFallback("\uD83C\uDF7D\uFE0F", 0xFFE8F5E9, 0xFFFFF3E0, 0xFFFFFFFF) // 🍽️
    }
}

fun esPasoHervirPasta(
    tituloReceta: String,
    tituloPaso: String,
    descripcionPaso: String
): Boolean {
    val recetaNorm = normalizarTextoVisual(tituloReceta)
    val pasoNorm = normalizarTextoVisual("$tituloPaso $descripcionPaso")
    val esRecetaPasta = "pasta" in recetaNorm || "espagueti" in recetaNorm ||
        "spaghetti" in recetaNorm || "fettuccine" in recetaNorm || "fideo" in recetaNorm
    val mencionaPasta = "pasta" in pasoNorm || "espagueti" in pasoNorm || "spaghetti" in pasoNorm
    return esRecetaPasta || mencionaPasta
}

