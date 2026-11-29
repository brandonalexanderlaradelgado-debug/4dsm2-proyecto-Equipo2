import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class ConectorServicios {
    // La URL base está en UN SOLO LUGAR: cambiando solo este valor, todo el programa usa otro servicio
    static final String URL_BASE = "https://servicios-proyecto-ed.vercel.app/api/v1";
    static final String URL_INSCRITOS = URL_BASE + "/inscritos_practicas";
    static final String URL_RESULTADOS = URL_BASE + "/resultados_practicas";
    static final String URL_REPORTES = URL_BASE + "/reporte_accidentes";
    static final String URL_RESERVACIONES = URL_BASE + "/reservaciones";
    private static final List<JSONObject> RESERVAS_PENDIENTES = new CopyOnWriteArrayList<>();
    // Folios que ya llegaron al servicio (para no enviar dos veces lo mismo)
    private static final Set<String> RESERVAS_ENVIADAS = ConcurrentHashMap.newKeySet();
    private static final HttpClient CLIENTE = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    // Último aviso del servicio, para mostrarlo en el menú o en la ventana
    private static volatile String ultimoMensaje = "";

    private ConectorServicios() {
    }

    // Error HTTP con su código: así se distingue "el servicio rechazó el envío" (4xx)
    // de "el servicio no respondió o falló" (red caída o 5xx)
    private static final class ErrorHttp extends IOException {
        private static final long serialVersionUID = 1L;
        final int codigo;

        ErrorHttp(int codigo, String detalle) {
            super("La API respondió con HTTP " + codigo + (detalle == null || detalle.isEmpty() ? "" : ": " + detalle));
            this.codigo = codigo;
        }
    }

    static JSONObject consultarInscritosPracticas() throws IOException, InterruptedException, JSONException {
        return enviarSolicitud(URL_INSCRITOS, null);
    }

    static JSONArray consultarResultadosPracticas() throws IOException, InterruptedException, JSONException {
        return enviarSolicitud(URL_RESULTADOS, null).getJSONArray("datos");
    }

    static JSONArray consultarReportes() throws IOException, InterruptedException, JSONException {
        return enviarSolicitud(URL_REPORTES, null).getJSONArray("datos");
    }

    // Convierte una Reservacion al JSON EXACTO del servicio del profesor:
    // folio_reservacion, laboratorio, clave_equipo, fecha, hora_inicio, hora_fin, matricula
    // (nombres en minúsculas con guion bajo, fechas AAAA-MM-DD y horas HH:MM)
    static JSONObject reservacionAJson(Reservacion r) {
        JSONObject datos = new JSONObject();
        datos.put("folio_reservacion", r.getIdReservacion());
        datos.put("laboratorio", r.getLaboratorio() != null ? r.getLaboratorio() : JSONObject.NULL);
        datos.put("clave_equipo", r.getIdEquipo());
        datos.put("fecha", r.getFecha());
        datos.put("hora_inicio", r.getHoraInicio());
        datos.put("hora_fin", r.getHoraFin());
        datos.put("matricula", r.getMatriculaAlumno());
        return datos;
    }

    // Publica UNA reservación (POST). Si el servicio responde 409 (ya existe) la sustituye con PUT.
    // Si el servicio no responde, queda en la lista de pendientes y el programa NO se detiene.
    static CompletableFuture<Boolean> publicarReservacion(JSONObject datos) {
        return CompletableFuture.supplyAsync(() -> enviarReservacion(datos));
    }

    private static boolean enviarReservacion(JSONObject datos) {
        String folio = datos.optString("folio_reservacion");
        try {
            try {
                enviarSolicitud("POST", URL_RESERVACIONES, datos);
            } catch (ErrorHttp e) {
                if (e.codigo != 409) {
                    throw e;
                }
                enviarSolicitud("PUT", URL_RESERVACIONES + "/" + folio, datos);
            }
            quitarPendiente(folio);
            RESERVAS_ENVIADAS.add(folio);
            ultimoMensaje = "[Servicio] Reservación " + folio + " publicada correctamente en " + URL_RESERVACIONES;
            return true;
        } catch (ErrorHttp e) {
            if (e.codigo >= 400 && e.codigo < 500) {
                // El servicio SÍ respondió y rechazó el envío: reintentar igual no lo arregla
                quitarPendiente(folio);
                String pista = (e.codigo == 404) ? " (ese recurso no existe en el servicio)"
                        : (e.codigo == 422) ? " (revise los nombres y tipos de los campos)" : "";
                ultimoMensaje = "[Servicio] La reservación " + folio + " fue RECHAZADA por el servicio: HTTP "
                        + e.codigo + pista + ". No se reintentará.";
                return false;
            }
            agregarPendiente(datos);
            ultimoMensaje = "[Servicio] El servicio falló (HTTP " + e.codigo + "). La reservación " + folio
                    + " quedó pendiente (" + RESERVAS_PENDIENTES.size() + "); el programa continúa.";
            return false;
        } catch (Exception e) {
            agregarPendiente(datos);
            ultimoMensaje = "[Servicio] No respondió (" + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName())
                    + "). La reservación " + folio + " quedó pendiente (" + RESERVAS_PENDIENTES.size()
                    + "); el programa continúa.";
            return false;
        }
    }

    // DELETE de una reservación (404 si no existe)
    static boolean borrarReservacion(String folio) {
        try {
            enviarSolicitud("DELETE", URL_RESERVACIONES + "/" + folio, null);
            RESERVAS_ENVIADAS.remove(folio);
            quitarPendiente(folio);
            ultimoMensaje = "[Servicio] Reservación " + folio + " borrada del servicio.";
            return true;
        } catch (Exception e) {
            ultimoMensaje = "[Servicio] No se pudo borrar " + folio + ": " + e.getMessage();
            return false;
        }
    }

    static int totalReservasPendientes() {
        return RESERVAS_PENDIENTES.size();
    }

    static String getUltimoMensaje() {
        return ultimoMensaje;
    }

    // Reintenta los envíos que quedaron pendientes. Devuelve cuántos llegaron bien.
    static synchronized int reintentarReservasPendientes() {
        List<JSONObject> copia = new ArrayList<>(RESERVAS_PENDIENTES);
        int enviadas = 0;
        for (JSONObject datos : copia) {
            if (enviarReservacion(datos)) {
                enviadas++;
            }
        }
        return enviadas;
    }

    // Opción "Enviar al servicio": reintenta pendientes y publica las reservaciones reales que aún no se enviaron.
    // Las reservaciones de demostración (deMuestra) NO se publican para no ensuciar los datos compartidos.
    // Se envían de una en una: la lista completa {"datos": [...]} REEMPLAZARÍA lo que publiquen otros equipos.
    static synchronized List<String> sincronizarReservaciones(List<Reservacion> reservaciones) {
        List<String> mensajes = new ArrayList<>();
        int pendientesAntes = RESERVAS_PENDIENTES.size();
        int reintentadas = reintentarReservasPendientes();
        if (reintentadas > 0) {
            mensajes.add("[Servicio] Se reenviaron " + reintentadas + " reservación(es) que estaban pendientes.");
        }
        if (pendientesAntes > reintentadas) {
            mensajes.add("[Servicio] " + (pendientesAntes - reintentadas) + " envío(s) siguen pendientes. " + ultimoMensaje);
        }
        int nuevas = 0;
        for (Reservacion r : reservaciones) {
            if (r.isDeMuestra() || RESERVAS_ENVIADAS.contains(r.getIdReservacion()) || estaPendiente(r.getIdReservacion())) {
                continue;
            }
            enviarReservacion(reservacionAJson(r));
            mensajes.add(ultimoMensaje);
            nuevas++;
        }
        if (nuevas == 0 && pendientesAntes == 0) {
            mensajes.add("[Servicio] No hay reservaciones nuevas por enviar (las de demostración no se publican).");
        }
        mensajes.add("[Servicio] Reservaciones pendientes: " + RESERVAS_PENDIENTES.size());
        return mensajes;
    }

    private static boolean estaPendiente(String folio) {
        for (JSONObject p : RESERVAS_PENDIENTES) {
            if (folio != null && folio.equals(p.optString("folio_reservacion"))) {
                return true;
            }
        }
        return false;
    }

    private static void agregarPendiente(JSONObject datos) {
        quitarPendiente(datos.optString("folio_reservacion")); // sin duplicados: queda la versión más reciente
        RESERVAS_PENDIENTES.add(datos);
    }

    private static void quitarPendiente(String folio) {
        RESERVAS_PENDIENTES.removeIf(p -> folio != null && folio.equals(p.optString("folio_reservacion")));
    }

    static void publicarResultado(JSONObject datos) {
        CompletableFuture.runAsync(() -> {
            try {
                enviarSolicitud(URL_RESULTADOS, datos);
            } catch (Exception ignored) {
            }
        });
    }

    static void publicarReporte(JSONObject datos) {
        CompletableFuture.runAsync(() -> {
            try {
                enviarSolicitud(URL_REPORTES, datos);
            } catch (Exception ignored) {
            }
        });
    }

    private static JSONObject enviarSolicitud(String url, JSONObject datos)
            throws IOException, InterruptedException, JSONException {
        return enviarSolicitud(datos == null ? "GET" : "POST", url, datos);
    }

    private static JSONObject enviarSolicitud(String metodo, String url, JSONObject datos)
            throws IOException, InterruptedException, JSONException {
        HttpRequest.Builder solicitud = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json");

        if ("GET".equals(metodo)) {
            solicitud.GET();
        } else if ("DELETE".equals(metodo)) {
            solicitud.DELETE();
        } else {
            solicitud.header("Content-Type", "application/json")
                    .method(metodo, HttpRequest.BodyPublishers.ofString(datos.toString()));
        }

        HttpResponse<String> respuesta = CLIENTE.send(solicitud.build(), HttpResponse.BodyHandlers.ofString());
        int codigo = respuesta.statusCode();
        if (codigo < 200 || codigo >= 300) {
            String cuerpo = respuesta.body() == null ? "" : respuesta.body();
            throw new ErrorHttp(codigo, cuerpo.length() > 120 ? cuerpo.substring(0, 120) + "..." : cuerpo);
        }
        if (!"GET".equals(metodo)) {
            // Al publicar, basta con el código 2xx; el cuerpo de la respuesta puede venir vacío o no ser JSON
            try {
                return new JSONObject(respuesta.body());
            } catch (JSONException e) {
                return new JSONObject();
            }
        }
        return new JSONObject(respuesta.body());
    }
}
