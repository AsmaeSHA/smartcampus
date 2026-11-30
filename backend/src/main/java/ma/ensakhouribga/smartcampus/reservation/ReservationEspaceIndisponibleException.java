package ma.ensakhouribga.smartcampus.reservation;

public class ReservationEspaceIndisponibleException extends RuntimeException {
    public ReservationEspaceIndisponibleException(String message) {
        super(message);
    }
}
