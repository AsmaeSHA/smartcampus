package ma.ensakhouribga.smartcampus.blocage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record CreerBlocageRequest(
        @NotNull(message = "La date de début est obligatoire") LocalDateTime debut,
        @NotNull(message = "La date de fin est obligatoire") LocalDateTime fin,
        @NotBlank(message = "Le motif est obligatoire")
        @Size(max = 500, message = "Le motif ne peut pas dépasser 500 caractères")
        String motif) {
}
