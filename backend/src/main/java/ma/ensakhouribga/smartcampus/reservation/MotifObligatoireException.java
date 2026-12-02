package ma.ensakhouribga.smartcampus.reservation;

/** Un refus ou une annulation par l'administrateur sans motif (réponse 400). */
public class MotifObligatoireException extends RuntimeException {

    public MotifObligatoireException(String message) {
        super(message);
    }
}
