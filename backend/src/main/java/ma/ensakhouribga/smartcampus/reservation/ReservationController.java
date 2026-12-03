package ma.ensakhouribga.smartcampus.reservation;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import ma.ensakhouribga.smartcampus.auth.UtilisateurCourant;
import ma.ensakhouribga.smartcampus.espace.EspaceIntrouvableException;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReservationController {

    private final ReservationService reservationService;
    private final UtilisateurCourant utilisateurCourant;

    public ReservationController(ReservationService reservationService, UtilisateurCourant utilisateurCourant) {
        this.reservationService = reservationService;
        this.utilisateurCourant = utilisateurCourant;
    }

    @PostMapping("/api/reservations")
    public ResponseEntity<?> creer(
            @Valid @RequestBody CreerReservationRequest demande,
            HttpServletRequest request) {
        User demandeur = utilisateurCourant.depuis(request).orElse(null);
        if (demandeur == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter");
        }
        if (demandeur.getRole() != Role.ETUDIANT && demandeur.getRole() != Role.ENSEIGNANT) {
            return erreur(HttpStatus.FORBIDDEN, "Seuls les étudiants et les enseignants peuvent réserver");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationService.creer(demande, demandeur));
    }

    @GetMapping("/api/reservations/mes")
    public ResponseEntity<List<ReservationResume>> mesReservations(HttpServletRequest request) {
        User demandeur = utilisateurCourant.depuis(request).orElse(null);
        if (demandeur == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(reservationService.mesReservations(demandeur));
    }

    @GetMapping("/api/reservations/historique")
    public ResponseEntity<List<ReservationResume>> historique(HttpServletRequest request) {
        User lecteur = utilisateurCourant.depuis(request).orElse(null);
        if (lecteur == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        return ResponseEntity.ok(reservationService.historique(lecteur));
    }

    @PostMapping("/api/reservations/{id}/annuler")
    public ResponseEntity<?> annuler(
            @PathVariable Long id,
            @Valid @RequestBody AnnulerReservationRequest demande,
            HttpServletRequest request) {
        User demandeur = utilisateurCourant.depuis(request).orElse(null);
        if (demandeur == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter");
        }
        return ResponseEntity.ok(reservationService.annuler(id, demande.raison(), demandeur));
    }

    @GetMapping("/api/espaces/{espaceId}/disponibilites")
    public ResponseEntity<List<DisponibiliteResume>> disponibilites(
            @PathVariable Long espaceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin,
            HttpServletRequest request) {
        if (utilisateurCourant.depuis(request).isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(reservationService.disponibilites(espaceId, debut, fin));
    }

    @ExceptionHandler(ReservationIntrouvableException.class)
    ResponseEntity<Map<String, String>> introuvable(ReservationIntrouvableException exception) {
        return erreur(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(EspaceIntrouvableException.class)
    ResponseEntity<Map<String, String>> espaceIntrouvable(EspaceIntrouvableException exception) {
        return erreur(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(ReservationInvalideException.class)
    ResponseEntity<Map<String, String>> invalide(ReservationInvalideException exception) {
        return erreur(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> validation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .findFirst()
                .orElse("Données invalides");
        return erreur(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(Map.of("message", message));
    }
}
