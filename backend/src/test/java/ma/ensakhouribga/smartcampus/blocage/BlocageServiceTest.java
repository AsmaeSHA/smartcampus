package ma.ensakhouribga.smartcampus.blocage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.espace.EspaceRepository;
import ma.ensakhouribga.smartcampus.espace.TypeEspace;
import ma.ensakhouribga.smartcampus.notification.NotificationService;
import ma.ensakhouribga.smartcampus.notification.TypeObjet;
import ma.ensakhouribga.smartcampus.reservation.Reservation;
import ma.ensakhouribga.smartcampus.reservation.ReservationRepository;
import ma.ensakhouribga.smartcampus.reservation.StatutReservation;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BlocageServiceTest {

    @Mock
    private BlocageRepository blocages;

    @Mock
    private EspaceRepository espaces;

    @Mock
    private ReservationRepository reservations;

    @Mock
    private NotificationService notifications;

    @InjectMocks
    private BlocageService service;

    @Test
    void refuseUnBlocageQuiChevaucheUnePeriodeDejaActive() {
        Long espaceId = 42L;
        LocalDateTime debut = LocalDateTime.of(2026, 11, 27, 10, 30);
        LocalDateTime fin = LocalDateTime.of(2026, 11, 27, 11, 30);
        when(espaces.trouverPourBlocage(espaceId))
                .thenReturn(Optional.of(new Espace("B42", "Salle 42", TypeEspace.SALLE_COURS)));
        when(blocages.existeBlocageActif(espaceId, debut, fin)).thenReturn(true);

        assertThrows(BlocageChevauchementException.class, () -> service.creer(
                espaceId,
                new CreerBlocageRequest(debut, fin, "Travaux"),
                new User("admin@ensakh.ma", "hash", "Admin", "Test", Role.ADMINISTRATEUR, true)));

        verify(blocages, never()).saveAndFlush(org.mockito.ArgumentMatchers.any(Blocage.class));
    }

    @Test
    void annuleEtAttribueALadministrateurLesReservationsConfirmeesChevauchantesSeulement() {
        Long espaceId = 42L;
        LocalDateTime debutBlocage = LocalDateTime.of(2026, 11, 27, 10, 0);
        LocalDateTime finBlocage = LocalDateTime.of(2026, 11, 27, 12, 0);
        Espace espace = new Espace("B42", "Salle 42", TypeEspace.SALLE_COURS);
        User administrateur =
                new User("admin@ensakh.ma", "hash", "Admin", "Test", Role.ADMINISTRATEUR, true);
        User demandeur1 = new User("etudiant1@usms.ac.ma", "hash", "Etudiant", "Un", Role.ETUDIANT, true);
        User demandeur2 = new User("etudiant2@usms.ac.ma", "hash", "Etudiant", "Deux", Role.ETUDIANT, true);
        User demandeurHorsPeriode =
                new User("etudiant3@usms.ac.ma", "hash", "Etudiant", "Trois", Role.ETUDIANT, true);

        Reservation premiere = reservationConfirmee(
                espace, demandeur1, LocalDateTime.of(2026, 11, 27, 10, 15));
        Reservation deuxieme = reservationConfirmee(
                espace, demandeur2, LocalDateTime.of(2026, 11, 27, 11, 15));
        Reservation horsPeriode = reservationConfirmee(
                espace, demandeurHorsPeriode, LocalDateTime.of(2026, 11, 27, 12, 0));
        when(espaces.trouverPourBlocage(espaceId)).thenReturn(Optional.of(espace));
        when(blocages.existeBlocageActif(espaceId, debutBlocage, finBlocage)).thenReturn(false);
        when(reservations.trouverConfirmeesChevauchant(espaceId, debutBlocage, finBlocage))
                .thenReturn(List.of(premiere, deuxieme));
        when(blocages.saveAndFlush(any(Blocage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.creer(
                espaceId,
                new CreerBlocageRequest(debutBlocage, finBlocage, "Travaux"),
                administrateur);

        for (Reservation reservation : List.of(premiere, deuxieme)) {
            assertEquals(StatutReservation.ANNULEE, reservation.getStatut());
            assertEquals("salle bloquée", reservation.getRaisonAnnulation());
            assertSame(administrateur, reservation.getAnnulePar());
        }
        assertEquals(StatutReservation.CONFIRMEE, horsPeriode.getStatut());
        assertNull(horsPeriode.getAnnulePar());
        verify(reservations).saveAllAndFlush(List.of(premiere, deuxieme));
        verify(notifications, times(2)).notifier(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.eq(
                        "Votre réservation a été annulée car la salle est bloquée."),
                org.mockito.ArgumentMatchers.eq(TypeObjet.RESERVATION),
                org.mockito.ArgumentMatchers.any());
    }

    private Reservation reservationConfirmee(
            Espace espace, User demandeur, LocalDateTime debut) {
        Reservation reservation = new Reservation(
                espace, demandeur, debut, debut.plusMinutes(30), "Cours");
        reservation.confirmer();
        return reservation;
    }
}
