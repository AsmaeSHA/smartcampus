package ma.ensakhouribga.smartcampus.reservation;

public class ReservationTransitionInvalideException extends RuntimeException {
    public ReservationTransitionInvalideException(String message) {
        super(message);
    }
}
