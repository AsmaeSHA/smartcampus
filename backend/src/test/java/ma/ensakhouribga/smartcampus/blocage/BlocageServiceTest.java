package ma.ensakhouribga.smartcampus.blocage;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.espace.EspaceRepository;
import ma.ensakhouribga.smartcampus.espace.TypeEspace;
import ma.ensakhouribga.smartcampus.notification.NotificationService;
import ma.ensakhouribga.smartcampus.reservation.ReservationRepository;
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
}
