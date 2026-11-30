package ma.ensakhouribga.smartcampus.reservation;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import ma.ensakhouribga.smartcampus.auth.UtilisateurCourant;
import ma.ensakhouribga.smartcampus.user.User;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ReservationController {

    private final ReservationService reservationService;
    private final UtilisateurCourant utilisateurCourant;

    public ReservationController(
            ReservationService reservationService,
            UtilisateurCourant utilisateurCourant) {
        this.reservationService = reservationService;
        this.utilisateurCourant = utilisateurCourant;
    }

    @PostMapping("/api/reservations")
    public ResponseEntity<ReservationResume> demander(
            @Valid @RequestBody DemandeReservationRequest demande,
            HttpServletRequest request) {
        User utilisateur = utilisateurCourant.depuis(request)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reservationService.demander(demande, utilisateur));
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
}
