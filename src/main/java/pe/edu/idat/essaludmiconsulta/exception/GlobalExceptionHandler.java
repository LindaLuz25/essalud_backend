package pe.edu.idat.essaludmiconsulta.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Centraliza el formato de error que recibe el frontend (React) para
 * cualquier excepción de negocio o de validación, en vez de dejar que
 * Spring devuelva su página de error HTML por defecto.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(CupoNoDisponibleException.class)
    public ResponseEntity<Map<String, Object>> manejarCupoNoDisponible(CupoNoDisponibleException ex) {
        return construirRespuesta(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(PoliticaCancelacionException.class)
    public ResponseEntity<Map<String, Object>> manejarPoliticaCancelacion(PoliticaCancelacionException ex) {
        return construirRespuesta(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(AfiliacionInactivaException.class)
    public ResponseEntity<Map<String, Object>> manejarAfiliacionInactiva(AfiliacionInactivaException ex) {
        return construirRespuesta(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> manejarAccesoDenegado(AccessDeniedException ex) {
        return construirRespuesta(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> manejarArgumentoInvalido(IllegalArgumentException ex) {
        return construirRespuesta(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    // Respaldo de la restricción única del correo en la BD (por si dos
    // registros con el mismo correo llegan al mismo tiempo).
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> manejarDatoDuplicado(
            org.springframework.dao.DataIntegrityViolationException ex) {
        String detalle = String.valueOf(ex.getMostSpecificCause().getMessage());
        String mensaje = detalle.contains("uq_paciente_correo")
                ? "Ese correo electrónico ya está registrado en otra cuenta."
                : "La operación no se pudo completar porque los datos entran en conflicto con registros existentes.";
        return construirRespuesta(HttpStatus.CONFLICT, mensaje);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> manejarValidacion(MethodArgumentNotValidException ex) {
        String detalle = ex.getBindingResult().getFieldErrors().stream()
                // Solo el mensaje: el nombre técnico del campo no le dice
                // nada al asegurado que ve el error en pantalla.
                .map(e -> e.getDefaultMessage())
                .distinct()
                .collect(Collectors.joining(" | "));
        return construirRespuesta(HttpStatus.BAD_REQUEST, detalle);
    }

    // Último recurso: cualquier excepción no controlada explícitamente
    // (ej. errores de SQL/JDBC) devuelve un JSON claro con 500 en vez de
    // dejar que Spring haga el forward interno a "/error", que en este
    // proyecto termina devolviendo un 401 confuso (la ruta /error no
    // está permitAll en SecurityConfig y no reautentica el forward).
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> manejarErrorNoControlado(Exception ex) {
        return construirRespuesta(HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno no controlado: " + ex.getMessage());
    }

    private ResponseEntity<Map<String, Object>> construirRespuesta(HttpStatus status, String mensaje) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("mensaje", mensaje);
        return ResponseEntity.status(status).body(body);
    }
}