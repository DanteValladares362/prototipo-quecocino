package com.example.prototipo_quecocino

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodVisualMapperTest {

    @Test
    fun verdurasEspecificas_tienenIconosPropiosYNoTodasLechuga() {
        assertEquals(R.drawable.ing_tomate, drawableIngrediente("Tomate"))
        assertEquals(R.drawable.ing_brocoli, drawableIngrediente("Brócoli"))
        assertEquals(R.drawable.ing_elote, drawableIngrediente("Maíz / Elote"))
        assertEquals(R.drawable.ing_pepino, drawableIngrediente("Calabacita"))

        assertNull(drawableIngrediente("Salsa de tomate"))
        assertEquals("\uD83E\uDED9", emojiIngrediente("Salsa de tomate", "Enlatados"))

        assertEquals("\uD83E\uDDC5", emojiIngrediente("Cebolla morada", "Verdura"))
        assertEquals("\uD83E\uDDC4", emojiIngrediente("Ajo", "Verdura"))
        assertEquals("\uD83E\uDD54", emojiIngrediente("Papas", "Verdura"))
        assertEquals("\uD83C\uDF36\uFE0F", emojiIngrediente("Chile jalapeño", "Verdura"))
        assertEquals("\uD83E\uDED1", emojiIngrediente("Pimiento morrón", "Verdura"))
        assertEquals("\uD83E\uDD51", emojiIngrediente("Aguacate", "Verdura"))
        assertEquals("\uD83C\uDF44", emojiIngrediente("Champiñones", "Verdura"))
        assertEquals("\uD83C\uDF3F", emojiIngrediente("Espinaca", "Verdura"))
        assertEquals("\uD83C\uDF83", emojiIngrediente("Calabaza", "Verdura"))
        assertNotEquals("\uD83E\uDD6C", emojiIngrediente("Verdura sorpresa", "Verdura"))
    }

    @Test
    fun lacteosEspecificos_noTodosMuestranLeche() {
        assertEquals("\uD83E\uDD5B", emojiIngrediente("Leche deslactosada", "Lácteos"))
        assertEquals("\uD83E\uDDC0", emojiIngrediente("Queso panela", "Lácteos"))
        assertEquals("\uD83E\uDDC0", emojiIngrediente("Queso Oaxaca", "Lácteos"))
        assertEquals("\uD83E\uDDC8", emojiIngrediente("Mantequilla", "Lácteos"))
        assertEquals("\uD83E\uDD63", emojiIngrediente("Yogurt natural", "Lácteos"))
        assertEquals("\uD83E\uDED9", emojiIngrediente("Crema ácida", "Lácteos"))
        assertEquals("\uD83C\uDF68", emojiIngrediente("Helado de vainilla", "Lácteos"))
    }

    @Test
    fun sinFalsosPositivosEnSubcadenas() {
        assertEquals("\uD83C\uDF53", emojiIngrediente("Fresa", "Fruta"))
        assertEquals("\uD83E\uDED9", emojiIngrediente("Salsa verde", "Enlatados"))
        assertEquals("\uD83E\uDD69", emojiIngrediente("Bistec de res", "Carnes"))
        assertEquals("\uD83D\uDC1F", emojiIngrediente("Atún", "Enlatados"))
        assertEquals("\uD83C\uDF5E", emojiIngrediente("Pan integral", "Otros"))
    }

    @Test
    fun recetasNoMuestranSopaPorDefectoCuandoNoSonSopaDeLentejas() {
        assertEquals(
            R.drawable.receta_sopa_lentejas,
            drawableRecetaEspecifico("receta_sopa_lentejas", "Sopa de lentejas", "Sopas")
        )
        assertEquals(
            R.drawable.receta_ensalada_cesar,
            drawableRecetaEspecifico("receta_sopa_lentejas", "Ensalada César", "Ensaladas")
        )
        assertEquals(
            R.drawable.receta_tacos_pollo,
            drawableRecetaEspecifico("receta_sopa_lentejas", "Tacos de pollo", "Comidas")
        )
        assertEquals(
            R.drawable.receta_pasta_alfredo,
            drawableRecetaEspecifico("receta_pasta_alfredo", "Pasta Alfredo", "Comidas")
        )

        // Incluso si la base de datos devolviera imagenKey = "receta_sopa_lentejas",
        // otros platillos no deben usar la foto de sopa de lentejas.
        assertNull(drawableRecetaEspecifico("receta_sopa_lentejas", "Arroz con leche", "Postres"))
        assertNull(drawableRecetaEspecifico("receta_sopa_lentejas", "Sopa de verduras", "Sopas"))
        assertNull(drawableRecetaEspecifico("receta_sopa_lentejas", "Pollo a la plancha", "Comidas"))
        assertNull(drawableRecetaEspecifico("receta_sopa_lentejas", "Sopa de pasta", "Sopas"))

        assertEquals("\uD83C\uDF6E", estiloFallbackReceta("Arroz con leche", "Postres").emoji)
        assertEquals("\uD83C\uDF72", estiloFallbackReceta("Sopa de verduras", "Sopas").emoji)
        assertEquals("\uD83C\uDF57", estiloFallbackReceta("Pollo a la plancha", "Comidas").emoji)
        assertEquals("\uD83E\uDD5E", estiloFallbackReceta("Hotcakes de avena", "Desayunos").emoji)
    }

    @Test
    fun pasoHervirPastaSoloAplicaAPasta() {
        assertTrue(esPasoHervirPasta("Pasta con verduras", "Prepara los ingredientes", "Hierve agua"))
        assertFalse(esPasoHervirPasta("Ensalada César", "Lava la lechuga", "Corta en trozos"))
    }
}
