package com.example.data.model

data class GeoPoint(val lat: Double, val lon: Double)

data class VenezuelanCity(
    val id: String,
    val name: String,
    val state: String,
    val shortCode: String,
    val lat: Double,
    val lon: Double,
    val isGps: Boolean = false
)

data class FaultLine(
    val id: String,
    val name: String,
    val description: String,
    val points: List<GeoPoint>
)

object VenezuelaGeoData {
    // Bounding box focused strictly on Venezuela & immediate coastal seismic zones
    const val MIN_LAT = 0.45
    const val MAX_LAT = 12.65
    const val MIN_LON = -73.65
    const val MAX_LON = -59.55

    // Query bounding box sent to USGS FDSN API
    const val QUERY_MIN_LAT = 0.6
    const val QUERY_MAX_LAT = 12.6
    const val QUERY_MIN_LON = -73.5
    const val QUERY_MAX_LON = -59.8

    val cities: List<VenezuelanCity> = listOf(
        VenezuelanCity("caracas", "Caracas", "Distrito Capital", "CCS", 10.4806, -66.9036),
        VenezuelanCity("maracaibo", "Maracaibo", "Zulia", "MAR", 10.6427, -71.6125),
        VenezuelanCity("valencia", "Valencia", "Carabobo", "VLN", 10.1579, -67.9972),
        VenezuelanCity("barquisimeto", "Barquisimeto", "Lara", "BRM", 10.0678, -69.3474),
        VenezuelanCity("maracay", "Maracay", "Aragua", "MYC", 10.2469, -67.5958),
        VenezuelanCity("ciudad_guayana", "Ciudad Guayana", "Bolívar", "CGU", 8.3512, -62.6410),
        VenezuelanCity("barcelona", "Barcelona", "Anzoátegui", "BLA", 10.1363, -64.6862),
        VenezuelanCity("maturin", "Maturín", "Monagas", "MUN", 9.7457, -63.1832),
        VenezuelanCity("merida", "Mérida", "Mérida", "MRD", 8.5983, -71.1449),
        VenezuelanCity("san_cristobal", "San Cristóbal", "Táchira", "STD", 7.7669, -72.2250),
        VenezuelanCity("cumana", "Cumaná", "Sucre", "CUM", 10.4539, -64.1826),
        VenezuelanCity("guiria", "Güiria", "Sucre", "GUI", 10.5782, -62.2983),
        VenezuelanCity("porlamar", "Porlamar", "Nueva Esparta", "PMV", 10.9577, -63.8697),
        VenezuelanCity("coro", "Coro", "Falcón", "CZE", 11.4045, -69.6734),
        VenezuelanCity("punto_fijo", "Punto Fijo", "Falcón", "PFJ", 11.6915, -70.1997),
        VenezuelanCity("la_guaira", "La Guaira", "La Guaira", "LGU", 10.5990, -66.9331),
        VenezuelanCity("los_teques", "Los Teques", "Miranda", "LTQ", 10.3445, -67.0432),
        VenezuelanCity("trujillo", "Trujillo", "Trujillo", "TRJ", 9.3667, -70.4369),
        VenezuelanCity("barinas", "Barinas", "Barinas", "BNS", 8.6226, -70.2075),
        VenezuelanCity("guanare", "Guanare", "Portuguesa", "GUQ", 9.0418, -69.7421),
        VenezuelanCity("san_felipe", "San Felipe", "Yaracuy", "SNF", 10.3399, -68.7425),
        VenezuelanCity("san_juan", "San Juan de los Morros", "Guárico", "SJM", 9.9115, -67.3538),
        VenezuelanCity("san_fernando", "San Fernando", "Apure", "SFD", 7.8878, -67.4724),
        VenezuelanCity("tucupita", "Tucupita", "Delta Amacuro", "TUV", 9.0581, -62.0500),
        VenezuelanCity("san_carlos", "San Carlos", "Cojedes", "SCA", 9.6612, -68.5827),
        VenezuelanCity("puerto_ayacucho", "Puerto Ayacucho", "Amazonas", "PYH", 5.6639, -67.6236),
        VenezuelanCity("el_vigia", "El Vigía", "Mérida", "VIG", 8.6137, -71.6528),
        VenezuelanCity("carupano", "Carúpano", "Sucre", "CUP", 10.6678, -63.2585),
        VenezuelanCity("irapa", "Irapa", "Sucre", "IRA", 10.5699, -62.5800),
        VenezuelanCity("yaguaraparo", "Yaguaraparo", "Sucre", "YAG", 10.5680, -62.8280),
        VenezuelanCity("valera", "Valera", "Trujillo", "VLV", 9.3178, -70.6036),
        VenezuelanCity("cabimas", "Cabimas", "Zulia", "CBS", 10.3883, -71.4397),
        VenezuelanCity("acarigua", "Acarigua", "Portuguesa", "AGV", 9.5545, -69.1956),
        VenezuelanCity("anaco", "Anaco", "Anzoátegui", "AAO", 9.4389, -64.4728),
        VenezuelanCity("el_tigre", "El Tigre", "Anzoátegui", "ETG", 8.8875, -64.2454),
        VenezuelanCity("la_victoria", "La Victoria", "Aragua", "LVI", 10.2278, -67.3335),
        VenezuelanCity("cagua", "Cagua", "Aragua", "CAG", 10.1864, -67.4594),
        VenezuelanCity("turmero", "Turmero", "Aragua", "TUR", 10.2286, -67.4742),
        VenezuelanCity("guarenas", "Guarenas", "Miranda", "GRN", 10.4675, -66.6067),
        VenezuelanCity("guatire", "Guatire", "Miranda", "GTR", 10.4762, -66.5427),
        VenezuelanCity("san_antonio_altos", "San Antonio de los Altos", "Miranda", "SAA", 10.3736, -66.9531),
        VenezuelanCity("charallave", "Charallave", "Miranda", "CHR", 10.2425, -66.8572),
        VenezuelanCity("puerto_cabello", "Puerto Cabello", "Carabobo", "PBL", 10.4731, -68.0125),
        VenezuelanCity("carora", "Carora", "Lara", "CRR", 10.1756, -70.0827),
        VenezuelanCity("el_tocuyo", "El Tocuyo", "Lara", "TOC", 9.7872, -69.7929),
        VenezuelanCity("tucacas", "Tucacas", "Falcón", "TUC", 10.7931, -68.3267),
        VenezuelanCity("valle_pascua", "Valle de la Pascua", "Guárico", "VDP", 9.2155, -66.0073),
        VenezuelanCity("calabozo", "Calabozo", "Guárico", "CLZ", 8.9242, -67.4293),
        VenezuelanCity("upata", "Upata", "Bolívar", "UPA", 8.0086, -62.3989),
        VenezuelanCity("ciudad_bolivar", "Ciudad Bolívar", "Bolívar", "CBL", 8.1222, -63.5497)
    )

    val defaultCity: VenezuelanCity = cities.first() // Caracas

    // High-accuracy simplified mainland Venezuela border polygon (clockwise from Gulf of Venezuela / Zulia)
    val mainlandPolygon: List<GeoPoint> = listOf(
        GeoPoint(11.85, -71.35), // Castilletes / Guajira VE border
        GeoPoint(11.45, -71.75),
        GeoPoint(11.00, -71.95),
        GeoPoint(10.80, -71.65), // Gulf of Venezuela opening
        GeoPoint(11.15, -71.15),
        GeoPoint(11.40, -70.25), // Paraguaná west
        GeoPoint(12.20, -70.05), // Cabo San Román
        GeoPoint(12.05, -69.75),
        GeoPoint(11.55, -69.30),
        GeoPoint(11.18, -68.25), // Tucacas / Falcón east
        GeoPoint(10.65, -68.20),
        GeoPoint(10.48, -67.95), // Puerto Cabello
        GeoPoint(10.52, -67.55),
        GeoPoint(10.60, -66.93), // La Guaira
        GeoPoint(10.63, -66.30), // Higuerote / Miranda
        GeoPoint(10.35, -65.95),
        GeoPoint(10.12, -65.35), // Puerto Píritu
        GeoPoint(10.17, -64.70), // Barcelona / Puerto La Cruz
        GeoPoint(10.46, -64.18), // Cumaná
        GeoPoint(10.55, -64.05), // Araya Peninsula
        GeoPoint(10.68, -63.25), // Carúpano
        GeoPoint(10.72, -62.55),
        GeoPoint(10.69, -61.88), // Paria tip
        GeoPoint(10.45, -62.28),
        GeoPoint(10.05, -62.65), // Gulf of Paria inner coast
        GeoPoint(9.75, -62.10),
        GeoPoint(9.55, -61.35),  // Orinoco Delta north
        GeoPoint(9.00, -60.65),
        GeoPoint(8.55, -60.05),  // Punta Playa / Delta east
        GeoPoint(7.90, -60.35),
        GeoPoint(7.40, -60.85),
        GeoPoint(6.65, -61.10),
        GeoPoint(6.05, -61.35),
        GeoPoint(5.25, -60.75),  // Gran Sabana / Roraima
        GeoPoint(4.55, -61.05),
        GeoPoint(4.35, -61.80),
        GeoPoint(4.15, -62.75),
        GeoPoint(3.90, -63.55),
        GeoPoint(3.35, -64.00),
        GeoPoint(2.70, -64.10),
        GeoPoint(2.15, -63.40),
        GeoPoint(1.55, -63.95),
        GeoPoint(1.25, -65.05),
        GeoPoint(0.70, -66.15),  // Southern Amazonas
        GeoPoint(1.05, -66.90),
        GeoPoint(1.65, -67.10),
        GeoPoint(2.65, -67.50),
        GeoPoint(3.55, -67.85),
        GeoPoint(4.65, -67.85),
        GeoPoint(5.65, -67.62),  // Puerto Ayacucho
        GeoPoint(6.15, -67.45),
        GeoPoint(6.20, -68.30),
        GeoPoint(6.10, -69.50),  // Apure / Arauca border
        GeoPoint(6.75, -70.65),
        GeoPoint(7.05, -71.85),
        GeoPoint(7.40, -72.35),  // Táchira border
        GeoPoint(8.20, -72.45),
        GeoPoint(9.10, -72.75),  // Sierra de Perijá
        GeoPoint(10.00, -72.95),
        GeoPoint(10.85, -72.75),
        GeoPoint(11.35, -72.10),
        GeoPoint(11.85, -71.35)
    )

    // Isla de Margarita
    val margaritaPolygon: List<GeoPoint> = listOf(
        GeoPoint(11.15, -63.85),
        GeoPoint(11.02, -63.78),
        GeoPoint(10.88, -63.90),
        GeoPoint(10.95, -64.15),
        GeoPoint(11.06, -64.40),
        GeoPoint(11.05, -64.10),
        GeoPoint(11.15, -63.85)
    )

    // Lake Maracaibo cutout (drawn as water inside Zulia)
    val lakeMaracaiboPolygon: List<GeoPoint> = listOf(
        GeoPoint(10.75, -71.60),
        GeoPoint(10.55, -71.42),
        GeoPoint(10.05, -71.15),
        GeoPoint(9.50, -71.05),
        GeoPoint(9.10, -71.45),
        GeoPoint(9.30, -71.85),
        GeoPoint(9.85, -72.05),
        GeoPoint(10.45, -71.75),
        GeoPoint(10.75, -71.60)
    )

    // Venezuela's three major active tectonic fault systems (Caribbean–South American plate boundary)
    val faultLines: List<FaultLine> = listOf(
        FaultLine(
            id = "bocono",
            name = "Falla de Boconó",
            description = "Sistema andino principal que atraviesa Táchira, Mérida, Trujillo y Lara.",
            points = listOf(
                GeoPoint(7.45, -72.45),
                GeoPoint(7.85, -72.10),
                GeoPoint(8.35, -71.60),
                GeoPoint(8.62, -71.15),
                GeoPoint(9.05, -70.65),
                GeoPoint(9.35, -70.20),
                GeoPoint(9.85, -69.65),
                GeoPoint(10.18, -69.10),
                GeoPoint(10.52, -68.45)
            )
        ),
        FaultLine(
            id = "san_sebastian",
            name = "Falla de San Sebastián",
            description = "Borde costero central frente a Carabobo, Aragua, La Guaira, Caracas y Miranda.",
            points = listOf(
                GeoPoint(10.52, -68.45),
                GeoPoint(10.58, -67.80),
                GeoPoint(10.64, -67.15),
                GeoPoint(10.66, -66.55),
                GeoPoint(10.63, -65.95),
                GeoPoint(10.58, -65.30),
                GeoPoint(10.56, -64.65)
            )
        ),
        FaultLine(
            id = "el_pilar",
            name = "Falla de El Pilar",
            description = "Zona de alta sismicidad en el oriente: Sucre, Cumaná, Carúpano y Golfo de Paria.",
            points = listOf(
                GeoPoint(10.48, -64.55),
                GeoPoint(10.50, -63.95),
                GeoPoint(10.56, -63.35),
                GeoPoint(10.60, -62.75),
                GeoPoint(10.62, -62.10),
                GeoPoint(10.62, -61.35)
            )
        )
    )

    // Key map labels to keep radar clean and readable
    val mapLabelCities: List<VenezuelanCity> = listOf(
        cities.first { it.id == "caracas" },
        cities.first { it.id == "maracaibo" },
        cities.first { it.id == "valencia" },
        cities.first { it.id == "barquisimeto" },
        cities.first { it.id == "merida" },
        cities.first { it.id == "san_cristobal" },
        cities.first { it.id == "cumana" },
        cities.first { it.id == "ciudad_guayana" },
        cities.first { it.id == "maturin" },
        cities.first { it.id == "coro" },
        cities.first { it.id == "puerto_ayacucho" },
        cities.first { it.id == "porlamar" }
    )

    /**
     * Strict geographic check to keep ONLY earthquakes relevant to Venezuela and its
     * immediate coastal/border seismic zones, excluding distant Colombia, Brazil, or Guyana events.
     */
    fun isVenezuelaRelevant(lat: Double, lon: Double, rawPlace: String): Boolean {
        val lower = rawPlace.lowercase()
        // Always include explicitly labeled Venezuela events (including EMSC flynn_region names)
        if (lower.contains("venezuela") ||
            lower.contains("gulf of paria") ||
            lower.contains("golfo de paria") ||
            lower.contains("aragua") ||
            lower.contains("la victoria") ||
            lower.contains("carabobo") ||
            lower.contains("caracas") ||
            lower.contains("miranda") ||
            lower.contains("sucre") ||
            lower.contains("mérida") || lower.contains("merida") ||
            lower.contains("táchira") || lower.contains("tachira") ||
            lower.contains("zulia") ||
            lower.contains("falcón") || lower.contains("falcon") ||
            lower.contains("margarita") ||
            lower.contains("lara")
        ) {
            return true
        }
        // Exclude explicitly foreign inland regions far from Venezuela's borders
        if (lower.contains("brazil") || lower.contains("brasil") ||
            lower.contains("guyana") && !lower.contains("venezuela") ||
            lower.contains("trinidad") && lon > -61.2 ||
            lower.contains("grenada") || lower.contains("barbados") ||
            lower.contains("saint vincent") || lower.contains("aruba") && lat > 12.4 ||
            lower.contains("bonaire") && lat > 12.2 || lower.contains("curacao") && lat > 12.2
        ) {
            return false
        }
        // Exclude Colombian interior (e.g., Bucaramanga / Santander / Arauca deep inland)
        if (lower.contains("colombia")) {
            // Only keep border-adjacent Colombian events right next to Táchira/Zulia/Apure
            return lon >= -72.8 && lat in 6.8..11.9
        }
        // Keep events inside Venezuela bounding polygon with narrow maritime margin
        return lat in MIN_LAT..MAX_LAT && lon in MIN_LON..MAX_LON && pointInVenezuelaZone(lat, lon)
    }

    private fun pointInVenezuelaZone(lat: Double, lon: Double): Boolean {
        // Quick ray-cast against slightly expanded Venezuela envelope
        val polygon = mainlandPolygon
        var inside = false
        var j = polygon.size - 1
        for (i in polygon.indices) {
            val pi = polygon[i]
            val pj = polygon[j]
            val intersects = ((pi.lat > lat) != (pj.lat > lat)) &&
                (lon < (pj.lon - pi.lon) * (lat - pi.lat) / ((pj.lat - pi.lat) + 1e-9) + pi.lon)
            if (intersects) inside = !inside
            j = i
        }
        if (inside) return true
        // Allow Venezuelan Caribbean waters & Gulf of Paria offshore epicenters (San Sebastián / El Pilar / Falcón)
        return (lat in 10.1..12.1 && lon in -71.5..-61.5)
    }

    fun nearestCity(lat: Double, lon: Double): VenezuelanCity {
        return cities.minByOrNull { GeoMath.haversineKm(lat, lon, it.lat, it.lon) } ?: defaultCity
    }
}
