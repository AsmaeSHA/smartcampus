package ma.ensakhouribga.smartcampus.reservation;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import ma.ensakhouribga.smartcampus.auth.UtilisateurCourant;
import ma.ensakhouribga.smartcampus.espace.EspaceIntrouvableException;
import ma.ensakhouribga.smartcampus.user.User;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class ReservationAdminController {

    private final ReservationService reservationService;
    private final UtilisateurCourant utilisateurCourant;

    public ReservationAdminController(
            ReservationService reservationService, UtilisateurCourant utilisateurCourant) {
        this.reservationService = reservationService;
        this.utilisateurCourant = utilisateurCourant;
    }

    /** Onglet « Réservations » : toutes les réservations, ou seulement celles d'un statut. */
    @GetMapping("/reservations")
    public List<ReservationResume> lister(@RequestParam(required = false) StatutReservation statut) {
        return reservationService.listerPourAdmin(statut);
    }

    @GetMapping("/espaces/{espaceId}/reservations-confirmees")
    public List<ReservationResume> listerConfirmees(
            @PathVariable Long espaceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
        return reservationService.listerConfirmees(espaceId, debut, fin);
    }

    @GetMapping("/espaces/{espaceId}/demandes-reservation")
    public List<ReservationResume> listerDemandes(@PathVariable Long espaceId) {
        return reservationService.listerDemandes(espaceId);
    }

    @PatchMapping("/reservations/{id}/statut")
    public ResponseEntity<ReservationResume> changerStatut(
            @PathVariable Long id,
            @Valid @RequestBody ChangerReservationStatutRequest demande,
            HttpServletRequest request) {
        return ResponseEntity.ok(
                reservationService.changerStatutAdmin(
                        id, demande.statut(), demande.motif(), administrateur(request)));
    }

    /** SC-118 : annuler une réservation confirmée avec un motif (corps : {"raison": "..."}). */
    @PostMapping("/reservations/{id}/annuler")
    public ReservationResume annuler(
            @PathVariable Long id,
            @Valid @RequestBody AnnulerReservationRequest demande,
            HttpServletRequest request) {
        return reservationService.annulerParAdmin(id, demande.raison(), administrateur(request));
    }

    private User administrateur(HttpServletRequest request) {
        return utilisateurCourant.depuis(request).orElseThrow();
    }

    @ExceptionHandler(MotifObligatoireException.class)
    ResponseEntity<Map<String, String>> motifObligatoire(MotifObligatoireException exception) {
        return erreur(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(DecisionInterditeException.class)
    ResponseEntity<Map<String, String>> decisionInterdite(DecisionInterditeException exception) {
        return erreur(HttpStatus.FORBIDDEN, exception.getMessage());
    }

    @ExceptionHandler(ReservationIntrouvableException.class)
    ResponseEntity<Map<String, String>> reservationIntrouvable(ReservationIntrouvableException exception) {
        return erreur(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(EspaceIntrouvableException.class)
    ResponseEntity<Map<String, String>> espaceIntrouvable(EspaceIntrouvableException exception) {
        return erreur(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(ReservationInvalideException.class)
    ResponseEntity<Map<String, String>> reservationInvalide(ReservationInvalideException exception) {
        return erreur(HttpStatus.CONFLICT, exception.getMessage());
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
