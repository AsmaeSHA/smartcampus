package ma.ensakhouribga.smartcampus.annonce;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import ma.ensakhouribga.smartcampus.auth.UtilisateurCourant;
import ma.ensakhouribga.smartcampus.user.User;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/annonces")
public class AnnonceAdminController {

    private final AnnonceService annonceService;
    private final UtilisateurCourant utilisateurCourant;

    public AnnonceAdminController(AnnonceService annonceService, UtilisateurCourant utilisateurCourant) {
        this.annonceService = annonceService;
        this.utilisateurCourant = utilisateurCourant;
    }

    @PostMapping
    public ResponseEntity<AnnonceResume> publier(
            @Valid @RequestBody CreerAnnonceRequest demande,
            HttpServletRequest request) {
        User auteur = utilisateurCourant.depuis(request)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return ResponseEntity.status(HttpStatus.CREATED).body(annonceService.publier(demande, auteur));
    }

    @GetMapping
    public List<AnnonceResume> lister() {
        return annonceService.lister();
    }

    @PutMapping("/{id}")
    public AnnonceResume modifier(@PathVariable Long id, @Valid @RequestBody CreerAnnonceRequest demande) {
        return annonceService.modifier(id, demande);
    }

    @PostMapping("/{id}/retirer")
    public AnnonceResume retirer(@PathVariable Long id) {
        return annonceService.retirer(id);
    }

    @ExceptionHandler(AnnonceIntrouvableException.class)
    ResponseEntity<Map<String, String>> annonceIntrouvable(AnnonceIntrouvableException exception) {
        return erreur(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(AnnonceInvalideException.class)
    ResponseEntity<Map<String, String>> annonceInvalide(AnnonceInvalideException exception) {
        return erreur(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> requeteInvalide(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .findFirst()
                .orElse("Données invalides");
        return erreur(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, String>> requeteIllisible() {
        return erreur(HttpStatus.BAD_REQUEST, "Requête invalide : vérifiez les champs de l'annonce");
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
