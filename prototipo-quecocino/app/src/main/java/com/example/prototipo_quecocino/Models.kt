package com.example.prototipo_quecocino

data class UsuarioPerfil(
    val id: Long = 0L,
    val nombre: String = "",
    val correo: String = "",
    val avatarKey: String = "avatar_1",
    val plan: String = "gratuito",
    val estadoMembresia: String = "activa",
    val notificacionesNoLeidas: Int = 0
)

data class IngredienteDespensa(
    val id: Long = 0L,
    val nombre: String,
    val cantidad: Int,
    val unidad: String = "piezas",
    val categoria: String = "Otros",
    val caducidad: String? = null,
    val diasRestantes: Int? = null,
    val origen: String = "manual",
    val imagenKey: String = "ing_generico"
)

data class IngredienteReceta(
    val nombre: String,
    val cantidad: Int,
    val unidad: String,
    val disponible: Boolean,
    val diasCaducidad: Int? = null
)

data class PasoReceta(
    val orden: Int,
    val titulo: String,
    val descripcion: String,
    val necesitas: List<String>,
    val temporizadorSeg: Int,
    val fuego: String
)

data class CaducaProntoInfo(
    val nombre: String,
    val diasRestantes: Int
)

data class Receta(
    val id: String,
    val titulo: String,
    val categoria: String,
    val tiempoMin: Int,
    val dificultad: String,
    val porciones: Int,
    val premium: Boolean,
    val imagenKey: String,
    val esFavorita: Boolean,
    val tienenCount: Int,
    val totalIngredientes: Int,
    val faltanCount: Int,
    val disponibilidad: String,
    val caducanPronto: List<CaducaProntoInfo> = emptyList(),
    val faltantes: List<String> = emptyList(),
    val ingredientes: List<IngredienteReceta> = emptyList(),
    val pasos: List<PasoReceta> = emptyList()
)

data class DescuentoDespensa(
    val nombre: String,
    val descontado: String
)

data class ResumenRecetaTerminada(
    val mensaje: String,
    val titulo: String,
    val tiempoRealMin: Int,
    val descontados: List<DescuentoDespensa>,
    val caducabanPronto: List<String>
)

data class NotificacionItem(
    val id: Long,
    val tipo: String,
    val titulo: String,
    val mensaje: String,
    val accionTexto: String? = null,
    val accionRuta: String? = null,
    val leida: Boolean = false,
    val createdAt: String = ""
)

data class ConfigNotificaciones(
    val caducidadActiva: Boolean = true,
    val diasAviso: Int = 2,
    val recetaDiaActiva: Boolean = true,
    val horaAviso: String = "08:00",
    val agotadosActiva: Boolean = true,
    val recordatorioEscaner: Boolean = false
)

data class MembresiaInfo(
    val plan: String = "gratuito",
    val estado: String = "activa",
    val esPremium: Boolean = false,
    val metodoPago: String? = null,
    val ultimos4: String? = null,
    val fechaActivacion: String? = null,
    val proximoCobro: String? = null,
    val renovacionAuto: Boolean = false,
    val escaneosHoy: Int = 0,
    val limiteEscaneos: Int = 5
)

data class ResultadoPago(
    val estadoPago: String,
    val referencia: String,
    val montoMxn: Double,
    val membresia: MembresiaInfo
)

data class RespaldoInfo(
    val id: Long,
    val nombreArchivo: String,
    val estado: String,
    val createdAt: String,
    val snapshotJson: String? = null
)

data class ResultadoRestauracion(
    val ingredientesRestaurados: Int,
    val favoritosRestaurados: Int
)
