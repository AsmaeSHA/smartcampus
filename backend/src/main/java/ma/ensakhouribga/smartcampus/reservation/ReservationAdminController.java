package ma.ensakhouribga.smartcampus.reservation;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import ma.ensakhouribga.smartcampus.espace.EspaceIntrouvableException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class ReservationAdminController {

    private final ReservationService reservationService;

    public ReservationAdminController(ReservationService reservationService) {
        this.reservationService = reservationService;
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
            @Valid @RequestBody ChangerReservationStatutRequest demande) {
        return ResponseEntity.ok(reservationService.changerStatut(id, demande.statut()));
    }
}
