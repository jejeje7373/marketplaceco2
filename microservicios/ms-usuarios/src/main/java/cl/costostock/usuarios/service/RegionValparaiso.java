package cl.costostock.usuarios.service;

import java.util.Set;

/**
 * Alcance geográfico del proyecto. Usa las mismas comunas y el mismo contorno que la app y ms-ofertas.
 * Está repetido a propósito: cada microservicio es independiente y no comparte código con los demás.
 */
final class RegionValparaiso {

    private static final Set<String> COMUNAS = Set.of(
            "Valparaíso", "Viña del Mar", "Concón", "Quilpué", "Villa Alemana", "Limache",
            "Quillota", "La Calera", "Casablanca", "San Antonio", "Los Andes", "San Felipe");

    /** Contorno aproximado {latitud, longitud}. Un rectángulo no sirve porque incluiría Santiago. */
    private static final double[][] CONTORNO = {
            {-32.02, -71.85}, {-32.10, -70.95}, {-32.30, -70.35}, {-32.85, -69.98},
            {-33.00, -70.40}, {-33.00, -70.80}, {-33.05, -71.05}, {-33.25, -71.15},
            {-33.55, -71.30}, {-33.95, -71.45}, {-33.95, -71.85}
    };

    private RegionValparaiso() {
    }

    static boolean esComuna(String comuna) {
        return comuna != null && COMUNAS.contains(comuna);
    }

    /** Indica si el punto está dentro del contorno (algoritmo de ray casting). */
    static boolean contiene(double latitud, double longitud) {
        boolean dentro = false;
        for (int i = 0, j = CONTORNO.length - 1; i < CONTORNO.length; j = i++) {
            double latA = CONTORNO[i][0], lonA = CONTORNO[i][1];
            double latB = CONTORNO[j][0], lonB = CONTORNO[j][1];
            boolean cruza = (latA > latitud) != (latB > latitud)
                    && longitud < (lonB - lonA) * (latitud - latA) / (latB - latA) + lonA;
            if (cruza) dentro = !dentro;
        }
        return dentro;
    }
}
