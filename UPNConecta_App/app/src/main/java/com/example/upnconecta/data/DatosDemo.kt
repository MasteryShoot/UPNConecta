package com.example.upnconecta.data

/**
 * Datos fijos de la app: las cuatro áreas evaluables y el ciclo actual. Las sedes y los
 * docentes llegan del backend (ver Catalogo); las listas de la UPN quedan solo como respaldo
 * si no hay internet ni copia guardada. Desde el Examen Final los puntajes, opiniones y
 * sorteos salen de la API; ya no hay datos de ejemplo.
 */
object DatosDemo {

    const val CICLO_ACTUAL = "2026-2"

    // Ubicación referencial de cada campus (direcciones publicadas por la UPN)
    val sedes = listOf(
        Sede("los_olivos", "Los Olivos", "Lima", "Av. Alfredo Mendiola 6062", -11.9942, -77.0617, "sede_los_olivos"),
        Sede("brena", "Breña", "Lima", "Av. Tingo María 1122", -12.0625, -77.0527, "sede_brena"),
        Sede("comas", "Comas", "Lima", "Av. Andrés Belaunde cdra. 10", -11.9395, -77.0560, "sede_comas"),
        Sede("sjl", "San Juan de Lurigancho", "Lima", "Av. El Sol 461", -12.0262, -77.0040, "sede_sjl"),
        Sede("chorrillos", "Chorrillos", "Lima", "Av. Guardia Peruana 890", -12.1730, -77.0130, "sede_chorrillos"),
        Sede("el_molino", "Trujillo El Molino", "Trujillo", "Av. El Ejército 920", -8.1030, -79.0307, "sede_el_molino"),
        Sede("san_isidro", "Trujillo San Isidro", "Trujillo", "Urb. Deán Saavedra, El Cortijo", -8.0870, -79.0340, "sede_san_isidro"),
        Sede("cajamarca", "Cajamarca", "Cajamarca", "Vía de Evitamiento Norte cdra. 15", -7.1476, -78.5080, "sede_cajamarca")
    )

    // Áreas y criterios según las historias de usuario de la PC 04
    val areas = listOf(
        Area(
            "infraestructura", "Infraestructura", "ESTADO FÍSICO",
            "Pabellones, aulas y laboratorios de la sede",
            listOf("Pabellones", "Aulas", "Laboratorios")
        ),
        Area(
            "limpieza", "Limpieza", "HIGIENE",
            "Baños, áreas comunes y cafeterías",
            listOf("Baños", "Áreas comunes", "Cafeterías")
        ),
        Area(
            "gestion", "Gestión administrativa", "ATENCIÓN",
            "Secretaría, bienestar y soporte técnico",
            listOf("Secretaría", "Bienestar", "Soporte técnico")
        ),
        Area(
            "sostenibilidad", "Sostenibilidad", "ODS 12",
            "Reciclaje y segregación de residuos",
            listOf("Tachos de reciclaje", "Puntos de segregación", "Señalización ambiental")
        )
    )

    val docentes = listOf(
        Docente("D001", "Carlos Gómez Ríos", "Programación Orientada a Objetos", "Ingeniería", "los_olivos"),
        Docente("D002", "Ana Torres Salazar", "Base de Datos", "Ingeniería", "los_olivos"),
        Docente("D003", "Luis Ramírez Vega", "Desarrollo de Aplicaciones Móviles", "Ingeniería", "los_olivos"),
        Docente("D004", "María García Paredes", "Cálculo I", "Ingeniería", "brena"),
        Docente("D005", "Jorge García Luna", "Contabilidad General", "Negocios", "comas"),
        Docente("D006", "Rosa Huamán Quispe", "Psicología del Desarrollo", "Salud", "sjl"),
        Docente("D007", "Pedro Castillo Ñique", "Derecho Constitucional", "Derecho", "el_molino"),
        Docente("D008", "Lucía Mendoza Ortiz", "Arquitectura de Software", "Ingeniería", "cajamarca")
    )

    fun sede(id: String?): Sede = sedes.firstOrNull { it.id == id } ?: sedes.first()

    fun area(id: String?): Area = areas.firstOrNull { it.id == id } ?: areas.first()

    fun docente(codigo: String?): Docente? = docentes.firstOrNull { it.codigo == codigo }
}
