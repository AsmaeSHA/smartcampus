package ma.ensakhouribga.smartcampus.notification;

import java.time.format.DateTimeFormatter;
import ma.ensakhouribga.smartcampus.evenement.ReservationAnnuleeEvent;
import ma.ensakhouribga.smartcampus.evenement.ReservationDecideeEvent;
import ma.ensakhouribga.smartcampus.evenement.SignalementCreeEvent;
import ma.ensakhouribga.smartcampus.evenement.SignalementStatutChangeEvent;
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

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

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

    /** SC-139 : le demandeur est prévenu quand sa demande est confirmée ou refusée. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void reservationDecidee(ReservationDecideeEvent event) {
        String decision = "CONFIRMEE".equals(event.statut()) ? "confirmée" : "refusée";
        String message = "Votre réservation de " + event.espaceNom() + " du "
                + event.debut().format(FORMAT) + " est " + decision;
        notifications.notifier(event.demandeurId(), message, TypeObjet.RESERVATION, event.reservationId());
    }

    /** SC-139 : seulement l'annulation par l'administrateur (le blocage est notifié par Chaymae). */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void reservationAnnulee(ReservationAnnuleeEvent event) {
        if (!event.parAdministrateur()) {
            return;
        }
        String message = "Votre réservation de " + event.espaceNom() + " du "
                + event.debut().format(FORMAT) + " a été annulée par l'administration";
        notifications.notifier(event.demandeurId(), message, TypeObjet.RESERVATION, event.reservationId());
    }

    /** SC-139 : l'auteur est prévenu quand son signalement passe à EN_COURS ou RESOLU. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void signalementStatutChange(SignalementStatutChangeEvent event) {
        String etat = switch (event.statut()) {
            case "EN_COURS" -> "est en cours de traitement";
            case "RESOLU" -> "est résolu";
            default -> null;
        };
        if (etat == null) {
            return;
        }
        String message = "Votre signalement sur " + event.espaceNom() + " " + etat;
        notifications.notifier(event.signaleurId(), message, TypeObjet.SIGNALEMENT, event.signalementId());
    }
}