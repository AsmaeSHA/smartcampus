package ma.ensakhouribga.smartcampus.reservation;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import ma.ensakhouribga.smartcampus.blocage.BlocageRepository;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.espace.EspaceIntrouvableException;
import ma.ensakhouribga.smartcampus.espace.EspaceRepository;
import ma.ensakhouribga.smartcampus.espace.StatutEspace;
import ma.ensakhouribga.smartcampus.evenement.ReservationAnnuleeEvent;
import ma.ensakhouribga.smartcampus.evenement.ReservationCreeeEvent;
import ma.ensakhouribga.smartcampus.evenement.ReservationDecideeEvent;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationService {

    private static final LocalTime OUVERTURE = LocalTime.of(8, 0);
    private static final LocalTime FERMETURE = LocalTime.of(20, 0);
    /** R5 : une demande se fait au moins 8 heures avant le début, et au plus 30 jours à l'avance. */
    private static final int DELAI_MINIMUM_HEURES = 8;
    private static final int AVANCE_MAXIMUM_JOURS = 30;
    /**
     * R9 : plusieurs demandes en attente peuvent viser le même créneau ; seule une réservation
     * confirmée occupe l'espace. Quand l'administrateur en valide une, les autres sont refusées.
     */
    private static final List<StatutReservation> STATUTS_OCCUPANTS =
            List.of(StatutReservation.CONFIRMEE);
    /** Motif enregistré sur les demandes refusées automatiquement (R9). */
    static final String MOTIF_CRENEAU_CONFIRME = "Créneau déjà confirmé";

    private final ReservationRepository reservations;
    private final EspaceRepository espaces;
    private final BlocageRepository blocages;
    private final ApplicationEventPublisher evenements;

    public ReservationService(
            ReservationRepository reservations,
            EspaceRepository espaces,
            BlocageRepository blocages,
            ApplicationEventPublisher evenements) {
        this.reservations = reservations;
        this.espaces = espaces;
        this.blocages = blocages;
        this.evenements = evenements;
    }

    @Transactional
    public ReservationResume creer(CreerReservationRequest demande, User demandeur) {
        if (demandeur.getRole() != Role.ETUDIANT && demandeur.getRole() != Role.ENSEIGNANT) {
            throw new ReservationInvalideException(
                    "Seuls les étudiants et les enseignants peuvent réserver un espace");
        }
        verifierCreneau(demande.debut(), demande.fin());
        String justification = demande.justification().trim();
        if (justification.isEmpty()) {
            throw new ReservationInvalideException("La justification est obligatoire");
        }

        Espace espace = espaces.verrouillerParId(demande.espaceId())
                .orElseThrow(() -> new EspaceIntrouvableException("Cet espace n'existe pas"));
        verifierEspaceReservable(espace);
        verifierPeriodeNonBloquee(espace.getId(), demande.debut(), demande.fin());
        if (reservations.existeChevauchement(
                espace.getId(), STATUTS_OCCUPANTS, demande.debut(), demande.fin())) {
            throw new ReservationInvalideException("Cet espace est déjà réservé sur ce créneau");
        }

        Reservation reservation = reservations.saveAndFlush(new Reservation(
                espace, demandeur, demande.debut(), demande.fin(), justification));
        evenements.publishEvent(new ReservationCreeeEvent(
                reservation.getId(), espace.getNom(), reservation.getDebut()));
        return ReservationResume.depuis(reservation);
    }

    @Transactional(readOnly = true)
    public List<ReservationResume> mesReservations(User demandeur) {
        return reservations.findByDemandeurIdOrderByCreeLeDesc(demandeur.getId()).stream()
                .map(ReservationResume::depuis)
                .toList();
    }

    /** SC-26 : l'administration voit tout l'historique, les autres utilisateurs le leur. */
    @Transactional(readOnly = true)
    public List<ReservationResume> historique(User lecteur) {
        List<Reservation> historique = lecteur.getRole() == Role.ADMINISTRATEUR
                ? reservations.findAllByOrderByCreeLeDesc()
                : reservations.findByDemandeurIdOrderByCreeLeDesc(lecteur.getId());
        return historique.stream().map(ReservationResume::depuis).toList();
    }

    /** SC-20 : créneaux horaires d'une heure en tenant compte des réservations et des blocages. */
    @Transactional(readOnly = true)
    public List<CreneauResume> creneaux(Long espaceId, LocalDate date) {
        Espace espace = espaces.findById(espaceId)
                .orElseThrow(() -> new EspaceIntrouvableException("Cet espace n'existe pas"));
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new ReservationInvalideException("Les réservations ne sont pas autorisées le dimanche");
        }

        LocalDateTime debutJournee = date.atTime(OUVERTURE);
        LocalDateTime finJournee = date.atTime(FERMETURE);
        List<Reservation> occupantes = reservations
                .findByEspaceIdAndStatutInAndDebutLessThanAndFinGreaterThanOrderByDebutAsc(
                        espaceId, STATUTS_OCCUPANTS, finJournee, debutJournee);
        List<ma.ensakhouribga.smartcampus.blocage.Blocage> plagesBloquees =
                blocages.trouverActifsChevauchant(espaceId, debutJournee, finJournee);

        List<CreneauResume> resultat = new ArrayList<>();
        LocalDateTime maintenant = LocalDateTime.now();
        LocalDateTime limiteMinimale = maintenant.plusHours(DELAI_MINIMUM_HEURES);
        LocalDateTime limiteMaximale = maintenant.plusDays(AVANCE_MAXIMUM_JOURS);
        for (LocalTime heure = OUVERTURE; heure.isBefore(FERMETURE); heure = heure.plusHours(1)) {
            LocalDateTime debut = date.atTime(heure);
            LocalDateTime fin = debut.plusHours(1);
            boolean occupe = occupantes.stream().anyMatch(r -> r.getDebut().isBefore(fin) && r.getFin().isAfter(debut));
            boolean bloque = plagesBloquees.stream().anyMatch(b -> b.getDebut().isBefore(fin) && b.getFin().isAfter(debut));
            boolean dansDelai = !debut.isBefore(limiteMinimale) && !debut.isAfter(limiteMaximale);
            resultat.add(new CreneauResume(debut, fin, espace.estReservable() && !occupe && !bloque && dansDelai));
        }
        return resultat;
    }

    @Transactional
    public ReservationResume annuler(Long reservationId, String raison, User demandeur) {
        Reservation reservation = reservations.findByIdAndDemandeurId(reservationId, demandeur.getId())
                .orElseThrow(ReservationIntrouvableException::new);
        if (reservation.getStatut() != StatutReservation.EN_ATTENTE
                && reservation.getStatut() != StatutReservation.CONFIRMEE) {
            throw new ReservationInvalideException("Cette réservation ne peut plus être annulée");
        }
        if (LocalDateTime.now().isAfter(reservation.getDebut().minusHours(24))) {
            throw new ReservationInvalideException(
                    "L'annulation doit être effectuée au moins 24 heures avant le début");
        }
        String motif = raison == null ? "" : raison.trim();
        if (motif.isEmpty()) {
            throw new ReservationInvalideException("La raison de l'annulation est obligatoire");
        }

        reservation.annuler(motif);
        Reservation enregistree = reservations.saveAndFlush(reservation);
        evenements.publishEvent(new ReservationAnnuleeEvent(
                enregistree.getId(),
                demandeur.getId(),
                enregistree.getEspace().getNom(),
                enregistree.getDebut(),
                false));
        return ReservationResume.depuis(enregistree);
    }

    /**
     * SC-118 : l'administrateur annule une réservation confirmée, à tout moment avant sa fin
     * (pas de délai de 24 heures pour lui, R10). Le motif est obligatoire et le demandeur est prévenu.
     */
    @Transactional
    public ReservationResume annulerParAdmin(Long reservationId, String motif, User administrateur) {
        String raison = motif == null ? "" : motif.trim();
        if (raison.isEmpty()) {
            throw new MotifObligatoireException("Le motif de l'annulation est obligatoire");
        }
        Reservation reservation = reservations.findById(reservationId)
                .orElseThrow(ReservationIntrouvableException::new);
        if (reservation.getStatut() != StatutReservation.CONFIRMEE) {
            throw new ReservationInvalideException(
                    "Seule une réservation confirmée peut être annulée par l'administration");
        }
        if (!reservation.getFin().isAfter(LocalDateTime.now())) {
            throw new ReservationInvalideException("Cette réservation est déjà terminée");
        }

        reservation.annuler(raison, administrateur);
        Reservation annulee = reservations.saveAndFlush(reservation);
        evenements.publishEvent(new ReservationAnnuleeEvent(
                annulee.getId(),
                annulee.getDemandeur().getId(),
                annulee.getEspace().getNom(),
                annulee.getDebut(),
                true));
        return ReservationResume.depuis(annulee);
    }

    /** SC-131 : les réservations confirmées dont la fin est passée deviennent TERMINEE. */
    @Transactional
    public int terminerReservationsPassees(LocalDateTime maintenant) {
        List<Reservation> passees = reservations.findByStatutAndFinBefore(StatutReservation.CONFIRMEE, maintenant);
        passees.forEach(Reservation::terminer);
        reservations.saveAll(passees);
        return passees.size();
    }

    @Transactional(readOnly = true)
    public List<ReservationResume> listerPourAdmin(StatutReservation statut) {
        List<Reservation> resultat = statut == null
                ? reservations.findAllByOrderByDebutDesc()
                : reservations.findByStatutOrderByDebutAsc(statut);
        return resultat.stream().map(ReservationResume::depuis).toList();
    }

    @Transactional
    public ReservationResume changerStatutAdmin(
            Long reservationId, StatutReservation nouveauStatut, String motif, User administrateur) {
        if (nouveauStatut != StatutReservation.CONFIRMEE && nouveauStatut != StatutReservation.REFUSEE) {
            throw new ReservationInvalideException("Le statut doit être CONFIRMEE ou REFUSEE");
        }
        if (nouveauStatut == StatutReservation.REFUSEE && (motif == null || motif.isBlank())) {
            throw new MotifObligatoireException("Le motif du refus est obligatoire");
        }
        Reservation initiale = reservations.findById(reservationId)
                .orElseThrow(ReservationIntrouvableException::new);
        Espace espace = espaces.verrouillerParId(initiale.getEspace().getId())
                .orElseThrow(() -> new EspaceIntrouvableException("Cet espace n'existe pas"));
        Reservation reservation = reservations.trouverPourDecision(reservationId)
                .orElseThrow(ReservationIntrouvableException::new);
        if (administrateur.getId() != null
                && administrateur.getId().equals(reservation.getDemandeur().getId())) {
            throw new DecisionInterditeException("Vous ne pouvez pas traiter votre propre demande");
        }

        if (nouveauStatut == StatutReservation.CONFIRMEE) {
            verifierEspaceReservable(espace);
            verifierPeriodeNonBloquee(espace.getId(), reservation.getDebut(), reservation.getFin());
            if (reservations.existeAutreConfirmeeChevauchante(
                    espace.getId(), reservationId, reservation.getDebut(), reservation.getFin())) {
                throw new ReservationInvalideException(
                        "Cette période chevauche une réservation déjà confirmée");
            }
            reservation.confirmer(administrateur);
            Reservation confirmee = reservations.saveAndFlush(reservation);
            publierDecision(confirmee);
            refuserDemandesConcurrentes(confirmee, administrateur);
            return ReservationResume.depuis(confirmee);
        }
        // SC-23 : refus avec motif ; le demandeur le voit dans son historique.
        reservation.refuser(administrateur, motif);
        Reservation refusee = reservations.saveAndFlush(reservation);
        publierDecision(refusee);
        return ReservationResume.depuis(refusee);
    }

    /** R9 : les demandes en attente qui chevauchent une réservation confirmée sont refusées. */
    private void refuserDemandesConcurrentes(Reservation confirmee, User administrateur) {
        List<Reservation> concurrentes = reservations.trouverAutresEnAttenteChevauchant(
                confirmee.getEspace().getId(), confirmee.getId(), confirmee.getDebut(), confirmee.getFin());
        for (Reservation concurrente : concurrentes) {
            concurrente.refuser(administrateur, MOTIF_CRENEAU_CONFIRME);
            publierDecision(reservations.saveAndFlush(concurrente));
        }
    }

    /** Hasnae écoute cet événement pour prévenir le demandeur (espace, date et statut seulement). */
    private void publierDecision(Reservation reservation) {
        evenements.publishEvent(new ReservationDecideeEvent(
                reservation.getId(),
                reservation.getDemandeur().getId(),
                reservation.getEspace().getNom(),
                reservation.getDebut(),
                reservation.getStatut().name()));
    }

    @Transactional(readOnly = true)
    public List<ReservationResume> listerConfirmees(Long espaceId, LocalDateTime debut, LocalDateTime fin) {
        verifierPeriode(debut, fin);
        verifierEspaceExiste(espaceId);
        return reservations.trouverConfirmeesChevauchant(espaceId, debut, fin).stream()
                .map(ReservationResume::depuis)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResume> listerDemandes(Long espaceId) {
        verifierEspaceExiste(espaceId);
        return reservations.findByEspaceIdAndStatutOrderByDebutAsc(espaceId, StatutReservation.EN_ATTENTE).stream()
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
            resultats.add(new DisponibiliteResume(espace.getStatut().name(), debut, fin, null));
        }
        resultats.sort(Comparator.comparing(DisponibiliteResume::debut));
        return resultats;
    }

    private void verifierEspaceExiste(Long espaceId) {
        if (!espaces.existsById(espaceId)) {
            throw new EspaceIntrouvableException("Cet espace n'existe pas");
        }
    }

    private void verifierEspaceReservable(Espace espace) {
        if (!espace.estReservable()) {
            throw new ReservationInvalideException("Cet espace n'est pas disponible à la réservation");
        }
    }

    private void verifierPeriodeNonBloquee(Long espaceId, LocalDateTime debut, LocalDateTime fin) {
        if (blocages.existeBlocageActif(espaceId, debut, fin)) {
            throw new ReservationInvalideException("Cette période est bloquée pour cet espace");
        }
    }

    private void verifierCreneau(LocalDateTime debut, LocalDateTime fin) {
        LocalDateTime maintenant = LocalDateTime.now();
        if (debut == null || fin == null || debut.isBefore(maintenant.plusHours(DELAI_MINIMUM_HEURES))) {
            throw new ReservationInvalideException(
                    "La réservation doit être demandée au moins 8 heures à l'avance");
        }
        if (debut.isAfter(maintenant.plusDays(AVANCE_MAXIMUM_JOURS))) {
            throw new ReservationInvalideException(
                    "La réservation ne peut pas être demandée plus de 30 jours à l'avance");
        }
        if (!fin.isAfter(debut)) {
            throw new ReservationInvalideException("La fin doit être postérieure au début");
        }
        if (!debut.toLocalDate().equals(fin.toLocalDate())) {
            throw new ReservationInvalideException("Une réservation doit commencer et se terminer le même jour");
        }
        if (debut.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new ReservationInvalideException("Les réservations ne sont pas autorisées le dimanche");
        }
        if (debut.toLocalTime().isBefore(OUVERTURE) || fin.toLocalTime().isAfter(FERMETURE)) {
            throw new ReservationInvalideException("Les réservations sont possibles entre 08:00 et 20:00");
        }
    }

    private void verifierPeriode(LocalDateTime debut, LocalDateTime fin) {
        if (debut == null || fin == null || !debut.isBefore(fin)) {
            throw new ReservationInvalideException("La date de début doit précéder la date de fin");
        }
    }
}
