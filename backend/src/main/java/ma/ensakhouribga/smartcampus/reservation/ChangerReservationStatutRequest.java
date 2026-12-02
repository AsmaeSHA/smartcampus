package ma.ensakhouribga.smartcampus.reservation;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Décision de l'administrateur. Le motif est obligatoire pour un refus (SC-23), ignoré pour une validation. */
public record ChangerReservationStatutRequest(
        @NotNull(message = "Le statut est obligatoire") StatutReservation statut,
        @Size(max = 500, message = "Le motif fait au plus 500 caractères") String motif) {

    public ChangerReservationStatutRequest(StatutReservation statut) {
        this(statut, null);
    }
}
