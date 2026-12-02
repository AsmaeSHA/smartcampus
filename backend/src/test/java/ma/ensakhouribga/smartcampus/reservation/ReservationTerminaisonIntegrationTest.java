package ma.ensakhouribga.smartcampus.reservation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import ma.ensakhouribga.smartcampus.blocage.BlocageRepository;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.espace.EspaceRepository;
import ma.ensakhouribga.smartcampus.espace.TypeEspace;
import ma.ensakhouribga.smartcampus.notification.NotificationRepository;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import ma.ensakhouribga.smartcampus.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** SC-131 : passage automatique des réservations confirmées passées au statut TERMINEE. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:smartcampus-terminaison-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ReservationTerminaisonIntegrationTest {

    @Autowired private ReservationService reservationService;
    @Autowired private ReservationRepository reservations;
    @Autowired private EspaceRepository espaces;
    @Autowired private BlocageRepository blocages;
    @Autowired private NotificationRepository notifications;
    @Autowired private UserRepository users;

    private Espace espace;
    private User etudiant;
    private User admin;

    @BeforeEach
    void preparer() {
        notifications.deleteAll();
        reservations.deleteAll();
        blocages.deleteAll();
        espaces.deleteAll();
        users.deleteAll();
        etudiant = users.save(new User("etudiant.fin@usms.ac.ma", "hash", "Sara", "Fin", Role.ETUDIANT, true));
        admin = users.save(new User("admin.fin@ensakh.ma", "hash", "Amal", "Fin", Role.ADMINISTRATEUR, true));
        espace = espaces.saveAndFlush(new Espace("FIN-TEST", "Salle fin", TypeEspace.SALLE_COURS));
    }

    @Test
    void seulesLesReservationsConfirmeesPasseesSontTerminees() {
        LocalDateTime maintenant = LocalDateTime.of(2026, 12, 10, 12, 0);
        Long passee = confirmee(maintenant.minusHours(3), maintenant.minusHours(1));
        Long enCours = confirmee(maintenant.minusHours(1), maintenant.plusHours(1));
        Long future = confirmee(maintenant.plusDays(1), maintenant.plusDays(1).plusHours(2));
        Long attentePassee = reservations.saveAndFlush(new Reservation(
                espace, etudiant, maintenant.minusHours(5), maintenant.minusHours(4), "Révision")).getId();

        assertEquals(1, reservationService.terminerReservationsPassees(maintenant));

        assertEquals(StatutReservation.TERMINEE, statut(passee));
        assertEquals(StatutReservation.CONFIRMEE, statut(enCours));
        assertEquals(StatutReservation.CONFIRMEE, statut(future));
        assertEquals(StatutReservation.EN_ATTENTE, statut(attentePassee));

        // Une deuxième exécution ne change plus rien.
        assertEquals(0, reservationService.terminerReservationsPassees(maintenant));
    }

    private Long confirmee(LocalDateTime debut, LocalDateTime fin) {
        Reservation reservation = new Reservation(espace, etudiant, debut, fin, "Cours");
        reservation.confirmer(admin);
        return reservations.saveAndFlush(reservation).getId();
    }

    private StatutReservation statut(Long id) {
        return reservations.findById(id).orElseThrow().getStatut();
    }
}
