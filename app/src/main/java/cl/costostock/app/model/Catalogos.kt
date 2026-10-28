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

    val direccionesSugeridas = listOf(
        "Av. Libertad 1150, Viña del Mar",
        "Av. Valparaíso 650, Villa Alemana",
        "Av. Pedro Montt 2010, Valparaíso",
        "Blanco 1131, Valparaíso",
        "Av. Los Carrera 880, Quilpué",
        "Av. Borgoño 21300, Concón",
        "O'Higgins 220, Quillota",
        "Av. Urmeneta 400, Limache",
        "Esmeralda 900, Quillota",
        "San Martín 400, Viña del Mar"
    )

    fun esComunaDeLaRegion(comuna: String): Boolean = comuna in comunas
}
