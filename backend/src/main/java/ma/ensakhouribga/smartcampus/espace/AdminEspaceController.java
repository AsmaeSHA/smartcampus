package ma.ensakhouribga.smartcampus.espace;

import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/espaces")
public class AdminEspaceController {

    private final EspaceService espaceService;

    public AdminEspaceController(EspaceService espaceService) {
        this.espaceService = espaceService;
    }

    @PatchMapping("/{id}/statut")
    public EspaceResume changerStatut(
            @PathVariable Long id,
            @Valid @RequestBody ChangerStatutEspaceRequest demande) {
        return espaceService.changerStatut(id, demande.statut());
    }

    @ExceptionHandler(EspaceArchiveException.class)
    ResponseEntity<Map<String, String>> espaceArchive(EspaceArchiveException exception) {
        return erreur(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(StatutEspaceInvalideException.class)
    ResponseEntity<Map<String, String>> statutInvalide(StatutEspaceInvalideException exception) {
        return erreur(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(EspaceIntrouvableException.class)
    ResponseEntity<Map<String, String>> espaceIntrouvable(EspaceIntrouvableException exception) {
        return erreur(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
