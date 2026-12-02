package ma.ensakhouribga.smartcampus.espace;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import ma.ensakhouribga.smartcampus.auth.UtilisateurCourant;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** SC-202 : GET /api/espaces/recherche, ouvert à tout utilisateur connecté. */
@RestController
@RequestMapping("/api/espaces/recherche")
public class RechercheEspaceController {

    private final RechercheEspaceService rechercheService;
    private final UtilisateurCourant utilisateurCourant;

    public RechercheEspaceController(RechercheEspaceService rechercheService, UtilisateurCourant utilisateurCourant) {
        this.rechercheService = rechercheService;
        this.utilisateurCourant = utilisateurCourant;
    }

    @GetMapping
    public ResponseEntity<List<EspaceResume>> rechercher(
            @RequestParam(required = false) TypeEspace type,
            @RequestParam(required = false) String equipement,
            @RequestParam(required = false) Integer quantiteMin,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin,
            HttpServletRequest request) {
        if (utilisateurCourant.profilDepuis(request).isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(rechercheService.rechercher(type, equipement, quantiteMin, debut, fin));
    }

    @ExceptionHandler(RechercheInvalideException.class)
    ResponseEntity<Map<String, String>> rechercheInvalide(RechercheInvalideException exception) {
        return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<Map<String, String>> critereIllisible() {
        return ResponseEntity.badRequest().body(Map.of("message", "Critère de recherche invalide"));
    }
}