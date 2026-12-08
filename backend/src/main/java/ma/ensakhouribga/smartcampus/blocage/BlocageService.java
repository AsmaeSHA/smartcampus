package ma.ensakhouribga.smartcampus.blocage;

import java.util.List;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.espace.EspaceIntrouvableException;
import ma.ensakhouribga.smartcampus.espace.EspaceRepository;
import ma.ensakhouribga.smartcampus.notification.NotificationService;
import ma.ensakhouribga.smartcampus.notification.TypeObjet;
import ma.ensakhouribga.smartcampus.reservation.Reservation;
import ma.ensakhouribga.smartcampus.reservation.ReservationRepository;
import ma.ensakhouribga.smartcampus.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BlocageService {

    private final BlocageRepository blocages;
    private final EspaceRepository espaces;
    private final ReservationRepository reservations;
    private final NotificationService notifications;

    public BlocageService(
            BlocageRepository blocages,
            EspaceRepository espaces,
            ReservationRepository reservations,
            NotificationService notifications) {
        this.blocages = blocages;
        this.espaces = espaces;
        this.reservations = reservations;
        this.notifications = notifications;
    }

    @Transactional
    public BlocageResume creer(Long espaceId, CreerBlocageRequest demande, User administrateur) {
        if (!demande.debut().isBefore(demande.fin())) {
            throw new BlocagePeriodeInvalideException("La date de début doit précéder la date de fin");
        }

        Espace espace = espaces.trouverPourBlocage(espaceId)
                .orElseThrow(() -> new EspaceIntrouvableException("Cet espace n'existe pas"));
        if (blocages.existeBlocageActif(espaceId, demande.debut(), demande.fin())) {
            throw new BlocageChevauchementException("Un blocage actif chevauche déjà cette période");
        }

        List<Reservation> reservationsAnnulees =
                reservations.trouverConfirmeesChevauchant(espaceId, demande.debut(), demande.fin());
        Blocage blocage = new Blocage(
                espace,
                administrateur,
                demande.debut(),
                demande.fin(),
                demande.motif().trim());
        Blocage enregistre = blocages.saveAndFlush(blocage);
        for (Reservation reservation : reservationsAnnulees) {
            reservation.annuler("salle bloquée", administrateur);
            notifications.notifier(
                    reservation.getDemandeur().getId(),
                    "Votre réservation a été annulée car la salle est bloquée.",
                    TypeObjet.RESERVATION,
                    reservation.getId());
        }
        reservations.saveAllAndFlush(reservationsAnnulees);
        return BlocageResume.depuis(enregistre);
    }

    @Transactional(readOnly = true)
    public List<BlocageResume> lister(Long espaceId) {
        if (!espaces.existsById(espaceId)) {
            throw new EspaceIntrouvableException("Cet espace n'existe pas");
        }
        return blocages.findByEspaceIdOrderByDebutAsc(espaceId).stream()
                .map(BlocageResume::depuis)
                .toList();
    }

    @Transactional
    public BlocageResume lever(Long blocageId) {
        Blocage blocage = blocages.trouverPourLever(blocageId)
                .orElseThrow(() -> new BlocageIntrouvableException("Ce blocage n'existe pas"));
        blocage.lever();
        return BlocageResume.depuis(blocages.saveAndFlush(blocage));
    }
}
