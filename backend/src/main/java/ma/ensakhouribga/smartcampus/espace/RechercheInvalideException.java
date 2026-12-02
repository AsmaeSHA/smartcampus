package ma.ensakhouribga.smartcampus.espace;

/** SC-202 : critères de recherche incohérents (400). */
public class RechercheInvalideException extends RuntimeException {
    public RechercheInvalideException(String message) {
        super(message);
    }
}