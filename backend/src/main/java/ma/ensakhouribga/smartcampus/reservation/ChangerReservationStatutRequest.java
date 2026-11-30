package ma.ensakhouribga.smartcampus.reservation;

import jakarta.validation.constraints.NotNull;

public record ChangerReservationStatutRequest(
        @NotNull(message = "Le statut est obligatoire") ReservationStatut statut) {
}
