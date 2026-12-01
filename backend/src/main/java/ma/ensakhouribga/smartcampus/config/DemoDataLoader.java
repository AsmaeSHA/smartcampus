package ma.ensakhouribga.smartcampus.config;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import ma.ensakhouribga.smartcampus.annonce.Annonce;
import ma.ensakhouribga.smartcampus.annonce.AnnonceRepository;
import ma.ensakhouribga.smartcampus.annonce.PublicTypeAnnonce;
import ma.ensakhouribga.smartcampus.annonce.PublicValeurAnnonce;
import ma.ensakhouribga.smartcampus.blocage.Blocage;
import ma.ensakhouribga.smartcampus.blocage.BlocageRepository;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.espace.EspaceRepository;
import ma.ensakhouribga.smartcampus.espace.StatutEspace;
import ma.ensakhouribga.smartcampus.reservation.Reservation;
import ma.ensakhouribga.smartcampus.reservation.ReservationRepository;
import ma.ensakhouribga.smartcampus.signalement.CategorieSignalement;
import ma.ensakhouribga.smartcampus.signalement.Signalement;
import ma.ensakhouribga.smartcampus.signalement.SignalementRepository;
import ma.ensakhouribga.smartcampus.signalement.StatutSignalement;
import ma.ensakhouribga.smartcampus.user.User;
import ma.ensakhouribga.smartcampus.user.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Données de démonstration (SC-199), profil « dev » seulement.
 * S'exécute après DevDataLoader, qui crée les comptes et les espaces.
 * Rien n'est créé si des réservations existent déjà : le chargement peut être relancé.
 */
@Component
@Profile("dev")
@Order(2)
public class DemoDataLoader implements CommandLineRunner {

    private final UserRepository users;
    private final EspaceRepository espaces;
    private final ReservationRepository reservations;
    private final SignalementRepository signalements;
    private final AnnonceRepository annonces;
    private final BlocageRepository blocages;

    public DemoDataLoader(UserRepository users, EspaceRepository espaces, ReservationRepository reservations,
                          SignalementRepository signalements, AnnonceRepository annonces,
                          BlocageRepository blocages) {
        this.users = users;
        this.espaces = espaces;
        this.reservations = reservations;
        this.signalements = signalements;
        this.annonces = annonces;
        this.blocages = blocages;
    }

    @Override
    public void run(String... args) {
        if (reservations.count() > 0) {
            return;
        }

        User admin = utilisateur("admin@ensakh.ma");
        User etudiant = utilisateur("test@usms.ac.ma");
        User sara = utilisateur("sara.etudiant@usms.ac.ma");
        User ahmed = utilisateur("ahmed.etudiant@usms.ac.ma");
        User enseignant = utilisateur("enseignant@usms.ma");

        Espace amphi = espace("AMPHI-A");
        Espace salle101 = espace("SC-101");
        Espace salle102 = espace("SC-102");
        Espace reunion = espace("REU-1");
        Espace bibliotheque = espace("BIB-1");
        Espace terrain = espace("TER-1");

        // Un espace en maintenance (SC-194, possible depuis SC-19).
        if (salle102.getStatut() == StatutEspace.ACTIVE) {
            salle102.changerStatut(StatutEspace.MAINTENANCE);
            espaces.save(salle102);
        }

        // ---------- Réservations dans tous les statuts ----------

        // EN_ATTENTE : deux demandes qui se chevauchent, pour montrer le refus automatique (R9).
        reservations.save(new Reservation(salle101, etudiant,
                jourOuvre(3, 10), jourOuvre(3, 12), "Révision du projet DevOps en groupe"));
        reservations.save(new Reservation(salle101, sara,
                jourOuvre(3, 11), jourOuvre(3, 13), "Préparation de l'exposé de réseaux"));

        // CONFIRMEE
        Reservation confirmee = new Reservation(amphi, enseignant,
                jourOuvre(5, 8), jourOuvre(5, 10), "Cours magistral de génie logiciel");
        confirmee.confirmer(admin);
        reservations.save(confirmee);

        // REFUSEE
        Reservation refusee = new Reservation(reunion, ahmed,
                jourOuvre(4, 14), jourOuvre(4, 16), "Réunion du club informatique");
        refusee.refuser(admin, "Salle réservée pour le conseil de département");
        reservations.save(refusee);

        // ANNULEE par le demandeur
        Reservation annulee = new Reservation(bibliotheque, etudiant,
                jourOuvre(6, 10), jourOuvre(6, 11), "Travail de groupe en bibliothèque");
        annulee.annuler("Séance reportée", etudiant);
        reservations.save(annulee);

        // TERMINEE : confirmée puis passée
        Reservation terminee = new Reservation(amphi, sara,
                jourOuvre(-3, 10), jourOuvre(-3, 12), "Soutenance de mini-projet");
        terminee.confirmer(admin);
        terminee.terminer();
        reservations.save(terminee);

        // ---------- Signalements ----------
        signalements.save(new Signalement(amphi, etudiant, CategorieSignalement.MATERIEL,
                "Projecteur en panne", "Le projecteur de l'amphi ne s'allume plus."));

        Signalement enCours = new Signalement(salle101, sara, CategorieSignalement.PROPRETE,
                "Salle non nettoyée", "Des déchets sont restés dans la salle depuis hier.");
        enCours.changerStatut(StatutSignalement.EN_COURS, admin);
        signalements.save(enCours);

        Signalement resolu = new Signalement(reunion, enseignant, CategorieSignalement.MATERIEL,
                "Prise électrique défectueuse", "La prise près du tableau ne fonctionne pas.");
        resolu.changerStatut(StatutSignalement.EN_COURS, admin);
        resolu.changerStatut(StatutSignalement.RESOLU, admin);
        signalements.save(resolu);

        // ---------- Annonces ----------
        LocalDateTime dansTroisSemaines = LocalDateTime.now().plusWeeks(3);
        annonces.save(new Annonce(admin, "Bienvenue sur SmartCampus",
                "Réservez vos salles et signalez les problèmes directement depuis la plateforme.",
                PublicTypeAnnonce.TOUS, null, dansTroisSemaines));
        annonces.save(new Annonce(admin, "Calendrier des examens du S5",
                "Le planning des examens est affiché au département. Les salles de cours sont réservées pendant cette période.",
                PublicTypeAnnonce.ROLE, PublicValeurAnnonce.ETUDIANT, dansTroisSemaines));
        annonces.save(new Annonce(admin, "Réunion pédagogique",
                "Réunion des enseignants jeudi à 14h en salle de réunion 1.",
                PublicTypeAnnonce.ROLE, PublicValeurAnnonce.ENSEIGNANT, dansTroisSemaines));

        // ---------- Blocage ----------
        blocages.save(new Blocage(terrain, admin, jourOuvre(7, 8), jourOuvre(7, 20),
                "Tournoi sportif inter-filières"));
    }

    private User utilisateur(String email) {
        return users.findByEmail(email).orElseThrow();
    }

    private Espace espace(String code) {
        return espaces.findByCode(code).orElseThrow();
    }

    /** Date dans n jours (négatif = dans le passé), décalée si elle tombe un dimanche (R4). */
    private static LocalDateTime jourOuvre(int jours, int heure) {
        LocalDate date = LocalDate.now().plusDays(jours);
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(jours >= 0 ? 1 : -1);
        }
        return LocalDateTime.of(date, LocalTime.of(heure, 0));
    }
}