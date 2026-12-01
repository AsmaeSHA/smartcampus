package ma.ensakhouribga.smartcampus.espace;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Création ou modification d'un espace. La liste des équipements (SC-201) est facultative
 * et n'est prise en compte qu'à la création ; ensuite on les gère depuis la fiche de l'espace.
 */
public record CreerEspaceRequest(
        @NotBlank(message = "Le code est obligatoire") String code,
        @NotBlank(message = "Le nom est obligatoire") String nom,
        @NotNull(message = "Le type est obligatoire") TypeEspace typeEspace,
        @Size(max = 50, message = "50 équipements au plus à la création")
        List<@Valid @NotNull(message = "Équipement invalide") EquipementRequest> equipements) {

    public CreerEspaceRequest {
        equipements = equipements == null ? List.of() : List.copyOf(equipements);
    }

    public CreerEspaceRequest(String code, String nom, TypeEspace typeEspace) {
        this(code, nom, typeEspace, List.of());
    }
}
