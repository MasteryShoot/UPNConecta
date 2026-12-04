"""
Carga datos de demostración en la API de Campus Conecta (local o Render).

Uso:
    python cargar_datos_demo.py                      -> API publicada en Render
    python cargar_datos_demo.py http://localhost:8080/api

Crea cuentas de prueba con contraseña (ingreso alternativo), evaluaciones de áreas,
sugerencias y reseñas de docentes. Es idempotente: si algo ya existe, la API responde
409 y el script sigue con lo demás.

Cuenta para la demostración (alumno UPN, sede Los Olivos):
    correo: n00999001@upn.pe   contraseña: CampusDemo2026
"""
import json
import sys
import urllib.error
import urllib.request

API = (sys.argv[1] if len(sys.argv) > 1 else "https://upnconecta-backend.onrender.com/api").rstrip("/")
CLAVE = "CampusDemo2026"
SEDE = "los_olivos"

# (correo, nombre) - los N00... son alumnos y el resto docentes (RN02)
CUENTAS = [
    ("n00999001@upn.pe", "Cuenta Demo Alumno"),
    ("n00999002@upn.pe", "Valeria Campos Ruiz"),
    ("n00999003@upn.pe", "Diego Salas Prado"),
    ("n00999004@upn.pe", "Camila Rojas Vera"),
    ("n00999005@upn.pe", "Renato Lazo Pinto"),
    ("demo.docente@upn.edu.pe", "Patricia Núñez Soto"),
]

# Criterios por área según V2 (ids en orden de inserción)
CRITERIOS = {"infraestructura": [1, 2, 3], "limpieza": [4, 5, 6], "gestion": [7, 8, 9], "sostenibilidad": [10, 11, 12]}

# (cuenta, área, puntajes, experiencia, comentario o None, anónima, sin reciclaje)
RESENAS = [
    (1, "infraestructura", [4, 4, 3], 4, "Las aulas del pabellón C tienen buen proyector, pero en los laboratorios faltan enchufes para todos.", False, False),
    (2, "infraestructura", [5, 4, 4], 4, None, False, False),
    (3, "infraestructura", [3, 3, 2], 3, "Los laboratorios de cómputo se llenan en la noche y algunas máquinas tardan mucho en encender.", True, False),
    (5, "infraestructura", [4, 5, 4], 4, None, False, False),
    (1, "limpieza", [2, 4, 3], 3, "Los baños del segundo piso se quedan sin papel ni jabón después de las seis de la tarde.", False, False),
    (2, "limpieza", [3, 4, 4], 4, None, False, False),
    (4, "limpieza", [2, 3, 3], 3, None, True, False),
    (5, "limpieza", [4, 4, 4], 4, "Las áreas comunes están limpias casi siempre; el personal pasa varias veces durante la mañana.", False, False),
    (2, "gestion", [3, 4, 2], 3, "Soporte técnico demora en responder los tickets del aula virtual, a veces más de dos días.", False, False),
    (3, "gestion", [4, 4, 3], 4, None, False, False),
    (5, "gestion", [4, 5, 4], 4, None, False, False),
    (2, "sostenibilidad", [2, 2, 3], 2, "Casi no hay tachos para separar plástico y papel cerca de la cafetería del primer piso.", False, True),
    (3, "sostenibilidad", [3, 2, 2], 3, None, True, True),
    (5, "sostenibilidad", [3, 3, 3], 3, None, False, False),
]

SUGERENCIAS = [
    (3, "limpieza", "Sería útil poner dispensadores de jabón con sensor en los baños del pabellón B, se acaban muy rápido.", False),
    (4, "sostenibilidad", "Propongo colocar puntos de segregación con señalización clara en cada piso, no solo en el patio principal.", True),
    (5, "infraestructura", "Faltan más mesas con tomacorrientes en la biblioteca para estudiar con la laptop en época de exámenes.", False),
]

# (cuenta, docente, [metodología, puntualidad, dominio, respeto], comentario, anónima)
DOCENTES = [
    (2, "D003", [5, 4, 5, 5], "Explica con ejemplos reales de apps y revisa los avances del proyecto en cada clase.", True),
    (3, "D003", [4, 5, 4, 5], None, True),
    (4, "D001", [4, 3, 5, 4], "Domina el tema y responde las dudas en el foro, aunque a veces empieza tarde la clase.", True),
    (1, "D002", [5, 5, 4, 5], None, True),
]


def llamar(metodo, ruta, cuerpo=None, token=None):
    datos = json.dumps(cuerpo).encode("utf-8") if cuerpo is not None else None
    req = urllib.request.Request(API + ruta, data=datos, method=metodo)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=120) as r:
            return r.status, json.loads(r.read() or b"null")
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read() or b"null")


def main():
    print("API:", API)
    print("Estado:", llamar("GET", "/estado")[0])
    tokens = {}
    for i, (correo, nombre) in enumerate(CUENTAS):
        llamar("POST", "/auth/registro", {"nombreCompleto": nombre, "correo": correo, "sedeCodigo": SEDE, "clave": CLAVE})
        estado, cuenta = llamar("POST", "/auth/login", {"correo": correo, "clave": CLAVE})
        if estado != 200:
            print("No se pudo iniciar sesión con", correo, estado, cuenta)
            continue
        tokens[i] = cuenta["token"]
        llamar("PUT", "/usuarios/me/terminos", token=tokens[i])
    print("Cuentas listas:", len(tokens))

    for (c, area, puntajes, exp, comentario, anonima, sin_reciclaje) in RESENAS:
        cuerpo = {
            "codigoSede": SEDE, "area": area, "experiencia": exp, "comentario": comentario,
            "esAnonima": anonima, "sinReciclaje": sin_reciclaje,
            "calificaciones": [{"idCriterio": i, "puntaje": p} for i, p in zip(CRITERIOS[area], puntajes)],
        }
        print("Reseña", area, llamar("POST", "/resenas", cuerpo, tokens[c])[0])

    for (c, area, texto, anonima) in SUGERENCIAS:
        cuerpo = {"codigoSede": SEDE, "area": area, "texto": texto, "esAnonima": anonima}
        print("Sugerencia", area, llamar("POST", "/sugerencias", cuerpo, tokens[c])[0])

    for (c, docente, p, comentario, anonima) in DOCENTES:
        cuerpo = {"metodologia": p[0], "puntualidad": p[1], "dominioTema": p[2], "respeto": p[3],
                  "comentario": comentario, "esAnonima": anonima}
        print("Docente", docente, llamar("POST", f"/docentes/{docente}/evaluaciones", cuerpo, tokens[c])[0])

    print("Resumen limpieza:", llamar("GET", f"/resenas/resumen?sede={SEDE}&area=limpieza")[1])


if __name__ == "__main__":
    main()
