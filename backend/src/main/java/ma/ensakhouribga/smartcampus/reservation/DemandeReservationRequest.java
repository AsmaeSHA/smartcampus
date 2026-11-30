package ma.ensakhouribga.smartcampus.reservation;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record DemandeReservationRequest(
        @NotNull(message = "L'identifiant de l'espace est obligatoire") Long espaceId,
        @NotNull(message = "La date de début est obligatoire") LocalDateTime debut,
        @NotNull(message = "La date de fin est obligatoire") LocalDateTime fin) {
}
