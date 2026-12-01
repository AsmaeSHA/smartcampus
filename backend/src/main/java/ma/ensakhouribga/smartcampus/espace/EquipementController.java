package ma.ensakhouribga.smartcampus.espace;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * SC-201 : équipements d'un espace. La lecture est ouverte à tout utilisateur connecté ;
 * l'ajout, la modification et la suppression sont réservés à l'administrateur (AdminInterceptor sur /api/espaces/**).
 */
@RestController
@RequestMapping("/api/espaces/{espaceId}/equipements")
public class EquipementController {

    private final EquipementService equipementService;

    public EquipementController(EquipementService equipementService) {
        this.equipementService = equipementService;
    }

    @GetMapping
    public List<EquipementResume> lister(@PathVariable Long espaceId) {
        return equipementService.lister(espaceId);
    }

    @PostMapping
    public ResponseEntity<EquipementResume> ajouter(
            @PathVariable Long espaceId, @Valid @RequestBody EquipementRequest demande) {
        return ResponseEntity.status(HttpStatus.CREATED).body(equipementService.ajouter(espaceId, demande));
    }

    @PutMapping("/{equipementId}")
    public EquipementResume modifier(
            @PathVariable Long espaceId,
            @PathVariable Long equipementId,
            @Valid @RequestBody EquipementRequest demande) {
        return equipementService.modifier(espaceId, equipementId, demande);
    }

    @DeleteMapping("/{equipementId}")
    public ResponseEntity<Void> supprimer(@PathVariable Long espaceId, @PathVariable Long equipementId) {
        equipementService.supprimer(espaceId, equipementId);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler({EspaceIntrouvableException.class, EquipementIntrouvableException.class})
    ResponseEntity<Map<String, String>> introuvable(RuntimeException exception) {
        return erreur(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler({EquipementExistantException.class, EspaceArchiveException.class})
    ResponseEntity<Map<String, String>> conflit(RuntimeException exception) {
        return erreur(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(EquipementInvalideException.class)
    ResponseEntity<Map<String, String>> invalide(EquipementInvalideException exception) {
        return erreur(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> champInvalide(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .findFirst()
                .orElse("Données invalides");
        return erreur(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, String>> requeteIllisible() {
        return erreur(HttpStatus.BAD_REQUEST, "Requête invalide : vérifiez le nom et la quantité");
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
