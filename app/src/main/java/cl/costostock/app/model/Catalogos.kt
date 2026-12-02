package cl.costostock.app.model

/** Listas fijas usadas por filtros y formularios. */
object Catalogos {

    const val TODAS_CATEGORIAS = "Todas las categorías"

    val categorias = listOf(
        "Alimentos",
        "Despensa",
        "Hogar y Muebles",
        "Juguetería y Bebés",
        "Limpieza",
        "Mascotas",
        "Moda y Calzado",
        "Tecnología",
        "Otros"
    )

    /**
     * Comunas de la Región de Valparaíso (alcance del proyecto) con el centro aproximado
     * de cada una. Solo se puede publicar y comprar en estas comunas.
     */
    val comunas: Map<String, Coordenada> = linkedMapOf(
        "Valparaíso" to Coordenada(-33.0472, -71.6127),
        "Viña del Mar" to Coordenada(-33.0245, -71.5518),
        "Concón" to Coordenada(-32.9230, -71.5190),
        "Quilpué" to Coordenada(-33.0475, -71.4425),
        "Villa Alemana" to Coordenada(-33.0422, -71.3733),
        "Limache" to Coordenada(-32.9845, -71.2760),
        "Quillota" to Coordenada(-32.8833, -71.2489),
        "La Calera" to Coordenada(-32.7870, -71.1890),
        "Casablanca" to Coordenada(-33.3196, -71.4093),
        "San Antonio" to Coordenada(-33.5933, -71.6217),
        "Los Andes" to Coordenada(-32.8337, -70.5983),
        "San Felipe" to Coordenada(-32.7500, -70.7250)
    )

    val nombresComunas: List<String> get() = comunas.keys.toList()

    /** Direcciones ficticias para autocompletar. Todas llevan numeración para pasar la validación. */
    val direccionesSugeridas = listOf(
        DireccionSugerida("Av. Libertad 1150", "Viña del Mar", Coordenada(-33.0126, -71.5495)),
        DireccionSugerida("Av. Libertad 500", "Viña del Mar", Coordenada(-33.0189, -71.5515)),
        DireccionSugerida("San Martín 400", "Viña del Mar", Coordenada(-33.0203, -71.5572)),
        DireccionSugerida("Av. Pedro Montt 2010", "Valparaíso", Coordenada(-33.0472, -71.6127)),
        DireccionSugerida("Blanco 1131", "Valparaíso", Coordenada(-33.0412, -71.6243)),
        DireccionSugerida("Av. Los Carrera 880", "Quilpué", Coordenada(-33.0475, -71.4425)),
        DireccionSugerida("Av. Borgoño 21300", "Concón", Coordenada(-32.9310, -71.5432)),
        DireccionSugerida("Av. Valparaíso 650", "Villa Alemana", Coordenada(-33.0422, -71.3733)),
        DireccionSugerida("O'Higgins 220", "Quillota", Coordenada(-32.8803, -71.2489)),
        DireccionSugerida("Av. Urmeneta 400", "Limache", Coordenada(-32.9845, -71.2760))
    )

    fun esComunaDeLaRegion(comuna: String): Boolean = comuna in comunas
}

/** Dirección con su numeración y la comuna a la que pertenece. */
data class DireccionSugerida(
    val direccion: String,
    val comuna: String,
    val coordenada: Coordenada? = null
)
