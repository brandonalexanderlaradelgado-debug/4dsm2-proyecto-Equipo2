// Autor: Jiménez Castro Josué Santiago
// Sprint 2 - HU-D05: Ordenamiento por fecha/hora y validación RN-D04 (sin empalmes)

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GestorReservaciones {
    private List<Reservacion> reservaciones;

    public GestorReservaciones() {
        this.reservaciones = new ArrayList<>();
    }

    /**
     * Regla RN-D04: Dos reservaciones del mismo equipo no se empalman en fecha y hora.
     * Devuelve true si se registró, o false si hubo empalme.
     */
    public boolean registrarReservacion(Reservacion nueva) {
        if (nueva == null) {
            System.out.println("[Error]: La reservación no puede ser nula.");
            return false;
        }

        // Formato del JSON del proyecto: fecha AAAA-MM-DD y horas HH:MM (24 horas)
        if (!esFechaValida(nueva.getFecha())) {
            System.out.println("Error: La fecha '" + nueva.getFecha() + "' no es válida. Use el formato AAAA-MM-DD (ej. 2026-11-25).");
            return false;
        }
        if (!esHoraValida(nueva.getHoraInicio()) || !esHoraValida(nueva.getHoraFin())) {
            System.out.println("Error: Las horas deben tener formato HH:MM de 24 horas (ej. 08:00). Recibido: "
                    + nueva.getHoraInicio() + " - " + nueva.getHoraFin());
            return false;
        }
        if (nueva.getIdEquipo() == null || nueva.getIdEquipo().trim().isEmpty()) {
            System.out.println("Error: La reservación debe indicar el equipo.");
            return false;
        }
        if (nueva.getIdReservacion() == null || nueva.getIdReservacion().trim().isEmpty()) {
            System.out.println("Error: La reservación debe tener un ID.");
            return false;
        }
        if (buscarReservacionPorId(nueva.getIdReservacion()) != null) {
            System.out.println("Error: Ya existe una reservación con el ID " + nueva.getIdReservacion() + ".");
            return false;
        }

        if (nueva.getHoraInicio() == null || nueva.getHoraFin() == null
                || nueva.getHoraInicio().compareTo(nueva.getHoraFin()) >= 0) {
            System.out.println("Error: La hora de inicio (" + nueva.getHoraInicio()
                    + ") debe ser anterior a la hora de fin (" + nueva.getHoraFin() + ").");
            return false;
        }

        for (Reservacion actual : reservaciones) {
            if (nueva.seEmpalmaCon(actual)) {
                System.out.println("\n❌ Conflicto [RN-D04]: El equipo " + nueva.getIdEquipo()
                        + " ya está reservado el " + nueva.getFecha() + " durante ese horario.");
                System.out.println("   (Empalma con reservación " + actual.getIdReservacion()
                        + ": " + actual.getHoraInicio() + " - " + actual.getHoraFin()
                        + " por matrícula " + actual.getMatriculaAlumno() + ")");
                return false;
            }
        }

        reservaciones.add(nueva);
        ordenarPorFechaHora();
        return true;
    }

    /**
     * Algoritmo de ordenamiento por inserción propio (sin Collections.sort ni Arrays.sort).
     * Ordena ascendentemente por fecha (AAAA-MM-DD) y luego por hora (HH:MM).
     */
    public void ordenarPorFechaHora() {
        for (int i = 1; i < reservaciones.size(); i++) {
            Reservacion actual = reservaciones.get(i);
            int j = i - 1;

            while (j >= 0 && compararCronologicamente(reservaciones.get(j), actual) > 0) {
                reservaciones.set(j + 1, reservaciones.get(j));
                j--;
            }
            reservaciones.set(j + 1, actual);
        }
    }

    private int compararCronologicamente(Reservacion a, Reservacion b) {
        if (a.getFecha() == null || b.getFecha() == null) return 0;
        int cmpFecha = a.getFecha().compareTo(b.getFecha());
        if (cmpFecha != 0) {
            return cmpFecha;
        }
        if (a.getHoraInicio() == null || b.getHoraInicio() == null) return 0;
        return a.getHoraInicio().compareTo(b.getHoraInicio());
    }

    public List<Reservacion> getReservacionesOrdenadas() {
        ordenarPorFechaHora();
        // Vista de solo lectura: nadie fuera de esta clase puede alterar el orden ni saltarse RN-D04
        return Collections.unmodifiableList(reservaciones);
    }

    // Fecha estricta AAAA-MM-DD (ej. 2026-11-25) y que exista en el calendario
    public static boolean esFechaValida(String fecha) {
        if (fecha == null || !fecha.trim().matches("\\d{4}-\\d{2}-\\d{2}")) return false;
        try {
            LocalDate.parse(fecha.trim());
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    // Hora estricta HH:MM de 24 horas (ej. 08:00, 14:30). Con ceros a la izquierda el orden por texto es correcto.
    public static boolean esHoraValida(String hora) {
        if (hora == null || !hora.trim().matches("\\d{2}:\\d{2}")) return false;
        try {
            LocalTime.parse(hora.trim());
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    public Reservacion buscarReservacionPorId(String idRes) {
        if (idRes == null || idRes.trim().isEmpty()) return null;
        String buscado = idRes.trim();
        for (Reservacion r : reservaciones) {
            if (r.getIdReservacion() != null && r.getIdReservacion().equalsIgnoreCase(buscado)) {
                return r;
            }
        }
        return null;
    }

    public void mostrarReservaciones() {
        ordenarPorFechaHora();
        if (reservaciones.isEmpty()) {
            System.out.println("\nNo hay reservaciones registradas en el sistema.");
            return;
        }
        System.out.println("\n=== RESERVACIONES ORDENADAS POR FECHA Y HORA (INSERCIÓN) ===");
        int idx = 1;
        for (Reservacion r : reservaciones) {
            System.out.println("  " + idx + ". [" + r.getIdReservacion() + "] Equipo: " + r.getIdEquipo()
                    + " | Matrícula: " + r.getMatriculaAlumno()
                    + " | Fecha: " + r.getFecha()
                    + " | Horario: " + r.getHoraInicio() + " - " + r.getHoraFin());
            idx++;
        }
        System.out.println("Total de reservaciones activas: " + reservaciones.size());
    }
}
