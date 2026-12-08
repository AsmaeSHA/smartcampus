package ma.ensakhouribga.smartcampus.reservation;

public enum StatutReservation {
    EN_ATTENTE,
    CONFIRMEE,
    REFUSEE,
    ANNULEE,
    /** Réservation confirmée dont l'heure de fin est passée (SC-131). */
    TERMINEE
}
