package ma.ensakhouribga.smartcampus.reservation;

/** R8 : un administrateur ne traite jamais sa propre demande (réponse 403). */
public class DecisionInterditeException extends RuntimeException {

    public DecisionInterditeException(String message) {
        super(message);
    }
}
