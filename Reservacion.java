// Código de Castillo Ruiz Dafne Iris
// Clase reserva
public class Reservacion {
    // Otra vez los atributos String
    private String idReservacion;
    private String idEquipo;
    private String matriculaAlumno;
    private String fecha;       
    private String horaInicio;  
    private String horaFin;     
    private String laboratorio; // el servicio del profesor pide el campo "laboratorio" en cada reservación
    private boolean deMuestra;  // true = dato de demostración: NO se publica en el servicio del profesor

    // Crear una reservación vacía es un constructor vacío 
    public Reservacion() {
    }

    // Inicializar los atributos
    public Reservacion(String idReservacion, String idEquipo, String matriculaAlumno, String fecha, String horaInicio, String horaFin) {
        this.idReservacion = idReservacion;
        this.idEquipo = idEquipo;
        this.matriculaAlumno = matriculaAlumno;
        this.fecha = fecha;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
    }

    // Get y Set
    public String getIdReservacion() { return idReservacion; }
    public void setIdReservacion(String idReservacion) { this.idReservacion = idReservacion; }

    public String getIdEquipo() { return idEquipo; }
    public void setIdEquipo(String idEquipo) { this.idEquipo = idEquipo; }

    public String getMatriculaAlumno() { return matriculaAlumno; }
    public void setMatriculaAlumno(String matriculaAlumno) { this.matriculaAlumno = matriculaAlumno; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getHoraInicio() { return horaInicio; }
    public void setHoraInicio(String horaInicio) { this.horaInicio = horaInicio; }

    public String getLaboratorio() { return laboratorio; }
    public void setLaboratorio(String laboratorio) { this.laboratorio = laboratorio; }

    public boolean isDeMuestra() { return deMuestra; }
    public void setDeMuestra(boolean deMuestra) { this.deMuestra = deMuestra; }

    public String getHoraFin() { return horaFin; }
    public void setHoraFin(String horaFin) { this.horaFin = horaFin; }

    /* 4 filtros para validar la regla RN-D04:
       1. Si 'otra' o sus campos clave son null, no chocan (evita error).
       2. Si son equipos distintos, no chocan.
       3. Si son fechas distintas, no chocan.
       4. Si es mismo equipo y fecha, revisa que los horarios no se crucen (devuelve true si hay empalme). */
    public boolean seEmpalmaCon(Reservacion otra) {
        if (otra == null || this.idEquipo == null || this.fecha == null
                || this.horaInicio == null || this.horaFin == null
                || otra.idEquipo == null || otra.fecha == null
                || otra.horaInicio == null || otra.horaFin == null) {
            return false;
        }
        if (!this.idEquipo.trim().equalsIgnoreCase(otra.idEquipo.trim())) return false;
        if (!this.fecha.trim().equals(otra.fecha.trim())) return false;
        return this.horaInicio.trim().compareTo(otra.horaFin.trim()) < 0
                && otra.horaInicio.trim().compareTo(this.horaFin.trim()) < 0;
    }

    // Sirve para poder sobrescribir y el return último ya da los datos si cumplió todos los requisitos
    @Override
    public String toString() {
        return "Reservacion{idReservacion='" + idReservacion + "', idEquipo='" + idEquipo
                + "', matriculaAlumno='" + matriculaAlumno + "', fecha='" + fecha
                + "', horaInicio='" + horaInicio + "', horaFin='" + horaFin + "'}";
    }
}
