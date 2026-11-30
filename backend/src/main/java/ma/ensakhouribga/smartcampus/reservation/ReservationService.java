package ma.ensakhouribga.smartcampus.reservation;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import ma.ensakhouribga.smartcampus.blocage.BlocageRepository;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.espace.EspaceIntrouvableException;
import ma.ensakhouribga.smartcampus.espace.StatutEspace;
import ma.ensakhouribga.smartcampus.espace.EspaceRepository;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationService {

    private static final List<ReservationStatut> STATUTS_OCCUPANTS =
            List.of(ReservationStatut.DEMANDEE, ReservationStatut.CONFIRMEE);

    private final ReservationRepository reservations;
    private final EspaceRepository espaces;
    private final BlocageRepository blocages;

    public ReservationService(
            ReservationRepository reservations,
            EspaceRepository espaces,
            BlocageRepository blocages) {
        this.reservations = reservations;
        this.espaces = espaces;
        this.blocages = blocages;
    }

    @Transactional
    public ReservationResume demander(DemandeReservationRequest demande, User demandeur) {
        verifierPeriode(demande.debut(), demande.fin());
        if (!demande.debut().isAfter(LocalDateTime.now())) {
            throw new ReservationPeriodeInvalideException(
                    "La date de début de la réservation doit être dans le futur");
        }
        if (demandeur.getRole() == Role.ADMINISTRATEUR) {
            throw new ReservationRoleException(
                    "Seuls les étudiants et les enseignants peuvent demander une réservation");
        }

        Espace espace = espaces.trouverPourBlocage(demande.espaceId())
                .orElseThrow(() -> new EspaceIntrouvableException("Cet espace n'existe pas"));
        verifierReservable(espace);
        verifierNonBloque(espace.getId(), demande.debut(), demande.fin());
        if (reservations.existeChevauchement(
                espace.getId(), STATUTS_OCCUPANTS, demande.debut(), demande.fin())) {
            throw new ReservationChevauchementException(
                    "Cette période chevauche une demande ou une réservation existante");
        }

        Reservation reservation = new Reservation(espace, demandeur, demande.debut(), demande.fin());
        return ReservationResume.depuis(reservations.saveAndFlush(reservation));
    }

    @Transactional
    public ReservationResume changerStatut(Long reservationId, ReservationStatut nouveauStatut) {
        if (nouveauStatut != ReservationStatut.CONFIRMEE && nouveauStatut != ReservationStatut.REFUSEE) {
            throw new ReservationTransitionInvalideException(
                    "Le statut doit être CONFIRMEE ou REFUSEE");
        }
        Reservation existante = reservations.findById(reservationId)
                .orElseThrow(() -> new ReservationIntrouvableException("Cette réservation n'existe pas"));
        Espace espace = espaces.trouverPourBlocage(existante.getEspace().getId())
                .orElseThrow(() -> new EspaceIntrouvableException("Cet espace n'existe pas"));
        Reservation reservation = reservations.trouverPourDecision(reservationId)
                .orElseThrow(() -> new ReservationIntrouvableException("Cette réservation n'existe pas"));

        if (nouveauStatut == ReservationStatut.CONFIRMEE) {
            verifierReservable(espace);
            verifierNonBloque(espace.getId(), reservation.getDebut(), reservation.getFin());
            if (reservations.existeAutreConfirmeeChevauchante(
                    espace.getId(), reservationId, reservation.getDebut(), reservation.getFin())) {
                throw new ReservationChevauchementException(
                        "Cette période chevauche une réservation déjà confirmée");
            }
            reservation.confirmer();
        } else {
            reservation.refuser();
        }
        return ReservationResume.depuis(reservations.saveAndFlush(reservation));
    }

    @Transactional(readOnly = true)
    public List<ReservationResume> listerConfirmees(Long espaceId, LocalDateTime debut, LocalDateTime fin) {
        verifierPeriode(debut, fin);
        if (!espaces.existsById(espaceId)) {
            throw new EspaceIntrouvableException("Cet espace n'existe pas");
        }
        return reservations.trouverConfirmeesChevauchant(espaceId, debut, fin).stream()
                .map(ReservationResume::depuis)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResume> listerDemandes(Long espaceId) {
        if (!espaces.existsById(espaceId)) {
            throw new EspaceIntrouvableException("Cet espace n'existe pas");
        }
        return reservations.findByEspaceIdAndStatutOrderByDebutAsc(
                        espaceId, ReservationStatut.DEMANDEE)
                .stream()
                .map(ReservationResume::depuis)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DisponibiliteResume> disponibilites(Long espaceId, LocalDateTime debut, LocalDateTime fin) {
        verifierPeriode(debut, fin);
        Espace espace = espaces.findById(espaceId)
                .orElseThrow(() -> new EspaceIntrouvableException("Cet espace n'existe pas"));

        List<DisponibiliteResume> resultats = new ArrayList<>();
        blocages.trouverActifsChevauchant(espaceId, debut, fin).forEach(blocage ->
                resultats.add(new DisponibiliteResume(
                        "BLOQUE", blocage.getDebut(), blocage.getFin(), blocage.getMotif())));
        reservations.trouverConfirmeesChevauchant(espaceId, debut, fin).forEach(reservation ->
                resultats.add(new DisponibiliteResume(
                        "RESERVEE", reservation.getDebut(), reservation.getFin(), null)));
        if (espace.getStatut() != StatutEspace.ACTIVE) {
            resultats.add(new DisponibiliteResume(
                    espace.getStatut().name(), debut, fin, null));
        }
        resultats.sort(Comparator.comparing(DisponibiliteResume::debut));
        return resultats;
    }

    private void verifierReservable(Espace espace) {
        if (!espace.estReservable()) {
            throw new ReservationEspaceIndisponibleException(
                    "Cet espace n'est pas réservable (" + espace.getStatut().name() + ")");
        }
    }

    private void verifierNonBloque(Long espaceId, LocalDateTime debut, LocalDateTime fin) {
        if (blocages.existeBlocageActif(espaceId, debut, fin)) {
            throw new ReservationEspaceIndisponibleException(
                    "Cette période est bloquée pour cet espace");
        }
    }

    private void verifierPeriode(LocalDateTime debut, LocalDateTime fin) {
        if (debut == null || fin == null || !debut.isBefore(fin)) {
            throw new ReservationPeriodeInvalideException(
                    "La date de début doit précéder la date de fin");
        }
    }
}
