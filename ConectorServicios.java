import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class ConectorServicios {
    static final String URL_BASE = "https://servicios-proyecto-ed.vercel.app/api/v1";
    static final String URL_INSCRITOS = URL_BASE + "/inscritos_practicas";
    static final String URL_RESULTADOS = URL_BASE + "/resultados_practicas";
    static final String URL_REPORTES = URL_BASE + "/reporte_accidentes";
    static final String URL_RESERVACIONES = URL_BASE + "/reservaciones";
    private static final List<JSONObject> RESERVAS_PENDIENTES = new CopyOnWriteArrayList<>();
    private static final HttpClient CLIENTE = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private ConectorServicios() {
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

    static CompletableFuture<Boolean> publicarReservacion(JSONObject datos) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                enviarSolicitud(URL_RESERVACIONES, datos);
                return true;
            } catch (Exception e) {
                RESERVAS_PENDIENTES.add(datos);
                return false;
            }
        });
    }

    static int totalReservasPendientes() {
        return RESERVAS_PENDIENTES.size();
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
        HttpRequest.Builder solicitud = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json");

        if (datos == null) {
            solicitud.GET();
        } else {
            solicitud.header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(datos.toString()));
        }

        HttpResponse<String> respuesta = CLIENTE.send(solicitud.build(), HttpResponse.BodyHandlers.ofString());
        if (respuesta.statusCode() < 200 || respuesta.statusCode() >= 300) {
            throw new IOException("La API respondió con HTTP " + respuesta.statusCode());
        }
        return new JSONObject(respuesta.body());
    }
}
