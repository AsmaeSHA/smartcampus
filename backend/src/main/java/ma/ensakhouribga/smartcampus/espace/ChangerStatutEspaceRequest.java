package ma.ensakhouribga.smartcampus.espace;

import jakarta.validation.constraints.NotNull;

public record ChangerStatutEspaceRequest(@NotNull(message = "Le statut est obligatoire") StatutEspace statut) {
}
