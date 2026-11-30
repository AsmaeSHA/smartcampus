package ma.ensakhouribga.smartcampus.annonce;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record CreerAnnonceRequest(
        @NotBlank(message = "Le titre est obligatoire")
        @Size(max = 200, message = "Le titre ne peut pas dépasser 200 caractères")
        String titre,
        @NotBlank(message = "Le contenu est obligatoire")
        String contenu,
        @NotNull(message = "Le type de public est obligatoire")
        PublicTypeAnnonce publicType,
        PublicValeurAnnonce publicValeur,
        @NotNull(message = "La date d'expiration est obligatoire")
        LocalDateTime expireLe) {
}
