package ma.ensakhouribga.smartcampus.annonce;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import ma.ensakhouribga.smartcampus.auth.UtilisateurCourant;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestController
public class AnnoncePublicController {

    private final AnnonceService annonceService;
    private final UtilisateurCourant utilisateurCourant;

    public AnnoncePublicController(AnnonceService annonceService, UtilisateurCourant utilisateurCourant) {
        this.annonceService = annonceService;
        this.utilisateurCourant = utilisateurCourant;
    }

    @PostMapping("/api/annonces")
    public ResponseEntity<AnnonceResume> publier(
            @Valid @RequestBody CreerAnnonceRequest demande,
            HttpServletRequest request) {
        User utilisateur = utilisateurCourant.depuis(request)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (utilisateur.getRole() != Role.ADMINISTRATEUR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès réservé à l'administrateur");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(annonceService.publier(demande, utilisateur));
    }

    @GetMapping("/api/annonces")
    public List<AnnonceResume> listerPourAccueil(HttpServletRequest request) {
        User utilisateur = utilisateurCourant.depuis(request)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        PublicValeurAnnonce publicValeur = switch (utilisateur.getRole()) {
            case ETUDIANT -> PublicValeurAnnonce.ETUDIANT;
            case ENSEIGNANT -> PublicValeurAnnonce.ENSEIGNANT;
            case ADMINISTRATEUR -> null;
        };
        return annonceService.listerActivesPour(publicValeur);
    }

    @ExceptionHandler(AnnonceInvalideException.class)
    ResponseEntity<Map<String, String>> annonceInvalide(AnnonceInvalideException exception) {
        return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> requeteInvalide(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .findFirst()
                .orElse("Données invalides");
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }
}
