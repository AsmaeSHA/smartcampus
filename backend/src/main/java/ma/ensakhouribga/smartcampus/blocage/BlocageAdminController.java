package ma.ensakhouribga.smartcampus.blocage;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import ma.ensakhouribga.smartcampus.auth.UtilisateurCourant;
import ma.ensakhouribga.smartcampus.espace.EspaceIntrouvableException;
import ma.ensakhouribga.smartcampus.user.User;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin")
public class BlocageAdminController {

    private final BlocageService blocageService;
    private final UtilisateurCourant utilisateurCourant;

    public BlocageAdminController(BlocageService blocageService, UtilisateurCourant utilisateurCourant) {
        this.blocageService = blocageService;
        this.utilisateurCourant = utilisateurCourant;
    }

    @PostMapping("/espaces/{espaceId}/blocages")
    public ResponseEntity<BlocageResume> creer(
            @PathVariable Long espaceId,
            @Valid @RequestBody CreerBlocageRequest demande,
            HttpServletRequest request) {
        User administrateur = utilisateurCourant.depuis(request)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(blocageService.creer(espaceId, demande, administrateur));
    }

    @GetMapping("/espaces/{espaceId}/blocages")
    public List<BlocageResume> lister(@PathVariable Long espaceId) {
        return blocageService.lister(espaceId);
    }

    @PostMapping("/blocages/{id}/lever")
    public BlocageResume lever(@PathVariable Long id) {
        return blocageService.lever(id);
    }

    @ExceptionHandler(BlocageChevauchementException.class)
    ResponseEntity<Map<String, String>> chevauchement(BlocageChevauchementException exception) {
        return erreur(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(BlocageDejaLeveException.class)
    ResponseEntity<Map<String, String>> dejaLeve(BlocageDejaLeveException exception) {
        return erreur(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(BlocagePeriodeInvalideException.class)
    ResponseEntity<Map<String, String>> periodeInvalide(BlocagePeriodeInvalideException exception) {
        return erreur(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(BlocageIntrouvableException.class)
    ResponseEntity<Map<String, String>> blocageIntrouvable(BlocageIntrouvableException exception) {
        return erreur(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(EspaceIntrouvableException.class)
    ResponseEntity<Map<String, String>> espaceIntrouvable(EspaceIntrouvableException exception) {
        return erreur(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> requeteInvalide(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .findFirst()
                .orElse("Données invalides");
        return erreur(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
