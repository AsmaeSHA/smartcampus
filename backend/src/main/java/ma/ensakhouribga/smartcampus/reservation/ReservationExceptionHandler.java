package ma.ensakhouribga.smartcampus.reservation;

import java.util.Map;
import ma.ensakhouribga.smartcampus.espace.EspaceIntrouvableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ReservationExceptionHandler {

    @ExceptionHandler(ReservationPeriodeInvalideException.class)
    ResponseEntity<Map<String, String>> periodeInvalide(ReservationPeriodeInvalideException exception) {
        return erreur(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(ReservationEspaceIndisponibleException.class)
    ResponseEntity<Map<String, String>> espaceIndisponible(ReservationEspaceIndisponibleException exception) {
        return erreur(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(ReservationChevauchementException.class)
    ResponseEntity<Map<String, String>> chevauchement(ReservationChevauchementException exception) {
        return erreur(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler({ReservationIntrouvableException.class, EspaceIntrouvableException.class})
    ResponseEntity<Map<String, String>> introuvable(RuntimeException exception) {
        return erreur(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(ReservationTransitionInvalideException.class)
    ResponseEntity<Map<String, String>> transitionInvalide(ReservationTransitionInvalideException exception) {
        return erreur(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(ReservationRoleException.class)
    ResponseEntity<Map<String, String>> roleInterdit(ReservationRoleException exception) {
        return erreur(HttpStatus.FORBIDDEN, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> requeteInvalide(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .findFirst()
                .orElse("Données invalides");
        return erreur(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
