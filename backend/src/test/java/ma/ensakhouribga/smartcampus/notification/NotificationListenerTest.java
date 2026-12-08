package ma.ensakhouribga.smartcampus.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import ma.ensakhouribga.smartcampus.evenement.ReservationAnnuleeEvent;
import ma.ensakhouribga.smartcampus.evenement.ReservationDecideeEvent;
import ma.ensakhouribga.smartcampus.evenement.SignalementCreeEvent;
import ma.ensakhouribga.smartcampus.evenement.SignalementStatutChangeEvent;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import ma.ensakhouribga.smartcampus.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class NotificationListenerTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2026, 12, 2, 10, 0);

    private UserRepository users;
    private NotificationService notifications;
    private NotificationListener listener;

    @BeforeEach
    void preparer() {
        users = mock(UserRepository.class);
        notifications = mock(NotificationService.class);
        listener = new NotificationListener(users, notifications);
    }

    // ---------- SC-198 ----------

    @Test
    void unNouveauSignalementNotifieChaqueAdministrateurActif() {
        when(users.findByRole(Role.ADMINISTRATEUR)).thenReturn(List.of(admin(1L, true), admin(2L, true)));

        listener.signalementCree(new SignalementCreeEvent(7L, "Amphi A"));

        verify(notifications).notifier(1L, "Nouveau signalement : Amphi A", TypeObjet.SIGNALEMENT, 7L);
        verify(notifications).notifier(2L, "Nouveau signalement : Amphi A", TypeObjet.SIGNALEMENT, 7L);
    }

    @Test
    void unAdministrateurDesactiveNEstPasNotifie() {
        when(users.findByRole(Role.ADMINISTRATEUR)).thenReturn(List.of(admin(3L, false)));

        listener.signalementCree(new SignalementCreeEvent(7L, "Amphi A"));

        verify(notifications, never()).notifier(eq(3L), anyString(), any(), anyLong());
    }

    // ---------- SC-139 ----------

    @Test
    void uneDemandeConfirmeeNotifieLeDemandeur() {
        listener.reservationDecidee(new ReservationDecideeEvent(5L, 20L, "Salle TD 3", DEBUT, "CONFIRMEE"));

        verify(notifications).notifier(20L, "Votre réservation de Salle TD 3 du 02/12/2026 à 10:00 est confirmée",
                TypeObjet.RESERVATION, 5L);
    }

    @Test
    void uneDemandeRefuseeNotifieLeDemandeur() {
        listener.reservationDecidee(new ReservationDecideeEvent(5L, 20L, "Salle TD 3", DEBUT, "REFUSEE"));

        verify(notifications).notifier(20L, "Votre réservation de Salle TD 3 du 02/12/2026 à 10:00 est refusée",
                TypeObjet.RESERVATION, 5L);
    }

    @Test
    void uneAnnulationParLAdministrateurNotifieLeDemandeur() {
        listener.reservationAnnulee(new ReservationAnnuleeEvent(5L, 20L, "Salle TD 3", DEBUT, true));

        verify(notifications).notifier(20L,
                "Votre réservation de Salle TD 3 du 02/12/2026 à 10:00 a été annulée par l'administration",
                TypeObjet.RESERVATION, 5L);
    }

    @Test
    void uneAnnulationParLeDemandeurNeNotifiePas() {
        listener.reservationAnnulee(new ReservationAnnuleeEvent(5L, 20L, "Salle TD 3", DEBUT, false));

        verifyNoInteractions(notifications);
    }

    @Test
    void unSignalementEnCoursNotifieLAuteur() {
        listener.signalementStatutChange(new SignalementStatutChangeEvent(7L, 30L, "Amphi A", "EN_COURS"));

        verify(notifications).notifier(30L, "Votre signalement sur Amphi A est en cours de traitement",
                TypeObjet.SIGNALEMENT, 7L);
    }

    @Test
    void unSignalementResoluNotifieLAuteur() {
        listener.signalementStatutChange(new SignalementStatutChangeEvent(7L, 30L, "Amphi A", "RESOLU"));

        verify(notifications).notifier(30L, "Votre signalement sur Amphi A est résolu",
                TypeObjet.SIGNALEMENT, 7L);
    }

    @Test
    void unSignalementFermeNeNotifiePas() {
        listener.signalementStatutChange(new SignalementStatutChangeEvent(7L, 30L, "Amphi A", "FERME"));

        verifyNoInteractions(notifications);
    }

    private User admin(Long id, boolean actif) {
        User user = new User("admin" + id + "@ensakh.ma", "hash", "Admin", "Test", Role.ADMINISTRATEUR, actif);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}