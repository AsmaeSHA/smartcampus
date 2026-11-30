package ma.ensakhouribga.smartcampus.reservation;

public class ReservationIntrouvableException extends RuntimeException {
    public ReservationIntrouvableException() {
        super("Réservation introuvable");
    }

    public ReservationIntrouvableException(String message) {
        super(message);
    }
}
