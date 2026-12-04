package pe.edu.idat.essaludmiconsulta.exception;

// Se lanza cuando se intenta cancelar o reprogramar una cita que ya ocurrió.
public class PoliticaCancelacionException extends RuntimeException {
    public PoliticaCancelacionException(String mensaje) {
        super(mensaje);
    }
}
