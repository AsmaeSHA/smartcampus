package ma.ensakhouribga.smartcampus.reservation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.espace.TypeEspace;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import org.junit.jupiter.api.Test;

/** SC-195 : le modèle de décision de l'entité Reservation (qui décide, quand, avec quel motif). */
class ReservationTest {

    private final Espace espace = new Espace("S-201", "Salle 201", TypeEspace.SALLE_COURS);
    private final User etudiant = new User("etudiant@usms.ac.ma", "hash", "Sam", "Test", Role.ETUDIANT, true);
    private final User admin = new User("admin@ensakh.ma", "hash", "Ada", "Admin", Role.ADMINISTRATEUR, true);

    private Reservation nouvelle() {
        LocalDateTime debut = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);
        return new Reservation(espace, etudiant, debut, debut.plusHours(1), "Révision en groupe");
    }

    @Test
    void confirmerEnregistreLAdministrateurEtLaDate() {
        Reservation reservation = nouvelle();
        reservation.confirmer(admin);
        assertEquals(StatutReservation.CONFIRMEE, reservation.getStatut());
        assertSame(admin, reservation.getDecidePar());
        assertNotNull(reservation.getDecideLe());
        assertNull(reservation.getMotifDecision());
    }

    @Test
    void refuserEnregistreLeMotif() {
        Reservation reservation = nouvelle();
        reservation.refuser(admin, "  Salle réservée pour un examen  ");
        assertEquals(StatutReservation.REFUSEE, reservation.getStatut());
        assertSame(admin, reservation.getDecidePar());
        assertNotNull(reservation.getDecideLe());
        assertEquals("Salle réservée pour un examen", reservation.getMotifDecision());
    }

    @Test
    void refuserSansMotifEstImpossible() {
        Reservation reservation = nouvelle();
        assertThrows(ReservationInvalideException.class, () -> reservation.refuser(admin, " "));
        assertEquals(StatutReservation.EN_ATTENTE, reservation.getStatut());
    }

    @Test
    void uneDemandeDejaTraiteeNeSeDecidePlus() {
        Reservation reservation = nouvelle();
        reservation.confirmer(admin);
        assertThrows(ReservationInvalideException.class, () -> reservation.refuser(admin, "Trop tard"));
        assertThrows(ReservationInvalideException.class, () -> reservation.confirmer(admin));
    }

    @Test
    void annulerGardeLAuteur() {
        Reservation reservation = nouvelle();
        reservation.confirmer(admin);
        reservation.annuler("Salle bloquée", admin);
        assertEquals(StatutReservation.ANNULEE, reservation.getStatut());
        assertSame(admin, reservation.getAnnulePar());
        assertEquals("Salle bloquée", reservation.getRaisonAnnulation());
        assertNotNull(reservation.getAnnuleeLe());
    }

    @Test
    void seuleUneReservationConfirmeePeutEtreTerminee() {
        Reservation enAttente = nouvelle();
        assertThrows(ReservationInvalideException.class, enAttente::terminer);

        Reservation confirmee = nouvelle();
        confirmee.confirmer(admin);
        confirmee.terminer();
        assertEquals(StatutReservation.TERMINEE, confirmee.getStatut());
        assertThrows(ReservationInvalideException.class, () -> confirmee.annuler("Après coup"));
    }

    @Test
    void lesAnciennesMethodesFonctionnentToujours() {
        Reservation reservation = nouvelle();
        reservation.confirmer();
        reservation.annuler("Changement de planning");
        assertEquals(StatutReservation.ANNULEE, reservation.getStatut());
        assertNull(reservation.getAnnulePar());
    }
}
