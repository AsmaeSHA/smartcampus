package ma.ensakhouribga.smartcampus.notification;

import ma.ensakhouribga.smartcampus.evenement.SignalementCreeEvent;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import ma.ensakhouribga.smartcampus.user.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Écouteurs du module F : transforment les événements en notifications.
 * Les nouvelles demandes de réservation sont notifiées par ReservationNotificationListener (Ikram).
 */
@Component
public class NotificationListener {

    private final UserRepository users;
    private final NotificationService notifications;

    public NotificationListener(UserRepository users, NotificationService notifications) {
        this.users = users;
        this.notifications = notifications;
    }

    /** SC-198 : chaque administrateur actif est prévenu d'un nouveau signalement. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void signalementCree(SignalementCreeEvent event) {
        String message = "Nouveau signalement : " + event.espaceNom();
        users.findByRole(Role.ADMINISTRATEUR).stream()
                .filter(User::isActive)
                .forEach(admin -> notifications.notifier(
                        admin.getId(), message, TypeObjet.SIGNALEMENT, event.signalementId()));
    }
}