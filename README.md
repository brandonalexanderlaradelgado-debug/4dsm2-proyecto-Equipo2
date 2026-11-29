# 4dsm2-proyecto-Equipo2

Proyecto D · Laboratorios y talleres · **Equipo 2 (Módulo Equipo)** · Sprints 1 y 2

| Historia | Estructura | Archivos |
|---|---|---|
| HU-D04 (sprint 1) Formarse en espera de un equipo ocupado | Cola FIFO propia | `ColaEspera.java`, `NodoCola.java` |
| HU-D05 (sprint 2) Reservaciones ordenadas por fecha y hora, sin empalmes (RN-D04) | Ordenamiento por inserción propio | `GestorReservaciones.java`, `Reservacion.java`, `ValidadorReglas.java` |
| HU-D06 (sprint 2) Equipo organizado por laboratorio | Árbol propio (Raíz → Laboratorios → Equipos) | `ArbolEquipos.java`, `NodoArbol.java` |

Modelos: `Alumno.java`, `Equipo.java`, `Reservacion.java`. Integración: `MainEquipo2.java` (menú de consola) e `InterfazEquipo2.java` (ventana).

## URL base del servicio
`https://servicios-proyecto-ed.vercel.app/api/v1` — está en **un solo lugar**: `ConectorServicios.URL_BASE`.

- **Lee** (GET): `/inscritos_practicas`.
- **Publica** (POST, PUT, DELETE) el recurso de su tema (Servicios internos · D): `/reservaciones`
  y un registro en `/reservaciones/{folio_reservacion}`.
  Campos: `folio_reservacion`, `laboratorio`, `clave_equipo`, `fecha`, `hora_inicio`, `hora_fin`, `matricula`.
  Se envía **de una en una** (la lista completa reemplazaría lo que publiquen otros equipos).
  Las reservaciones de demostración (RES-01 a RES-03) no se publican.
- Si el servicio no responde, el envío queda en una **lista de pendientes** y se reintenta desde la opción 8
  del menú (o el botón de la pestaña "Servicios externos"). El programa no se detiene.
- Nuestro grupo no levanta servidor: el profesor publica los datos. Se comprueba abriendo `{BASE}/reservaciones`.

## Cómo compilar y correr
Requiere Java 17 o superior y `json-20260814.jar` en la misma carpeta.

```
javac -encoding UTF-8 -cp json-20260814.jar *.java
java -cp ".;json-20260814.jar" MainEquipo2        (Windows, menú de consola)
java -cp ".:json-20260814.jar" MainEquipo2        (Linux / Mac)
java -cp ".;json-20260814.jar" InterfazEquipo2    (ventana)
```

## Integrantes
Brandon Alexander Lara Delgado · Ángel Donnovan Flores Alvirde · Josué Santiago Jiménez Castro ·
Dafne Iris Castillo Ruiz · Emmanuel Morales
