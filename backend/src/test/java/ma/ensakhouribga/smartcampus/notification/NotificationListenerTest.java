package ma.ensakhouribga.smartcampus.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import ma.ensakhouribga.smartcampus.evenement.SignalementCreeEvent;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import ma.ensakhouribga.smartcampus.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class NotificationListenerTest {

    private UserRepository users;
    private NotificationService notifications;
    private NotificationListener listener;

    @BeforeEach
    void preparer() {
        users = mock(UserRepository.class);
        notifications = mock(NotificationService.class);
        listener = new NotificationListener(users, notifications);
    }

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

    private User admin(Long id, boolean actif) {
        User user = new User("admin" + id + "@ensakh.ma", "hash", "Admin", "Test", Role.ADMINISTRATEUR, actif);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}