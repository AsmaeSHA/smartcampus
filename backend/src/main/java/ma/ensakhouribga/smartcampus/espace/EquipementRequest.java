package ma.ensakhouribga.smartcampus.espace;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EquipementRequest(
        @NotBlank(message = "Le nom de l'équipement est obligatoire")
        @Size(max = 100, message = "Le nom de l'équipement fait au plus 100 caractères") String nom,
        @NotNull(message = "La quantité est obligatoire")
        @Min(value = 1, message = "La quantité doit être comprise entre 1 et 999")
        @Max(value = 999, message = "La quantité doit être comprise entre 1 et 999") Integer quantite) {
}
