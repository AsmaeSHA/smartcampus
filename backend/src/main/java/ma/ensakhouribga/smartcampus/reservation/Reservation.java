package ma.ensakhouribga.smartcampus.reservation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.user.User;

@Entity
@Table(name = "reservations")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "espace_id", nullable = false)
    private Espace espace;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "demandeur_id", nullable = false)
    private User demandeur;

    @Column(nullable = false)
    private LocalDateTime debut;

    @Column(nullable = false)
    private LocalDateTime fin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatut statut;

    @Column(name = "motif_annulation", length = 500)
    private String motifAnnulation;

    @Column(name = "cree_le", nullable = false, updatable = false)
    private LocalDateTime creeLe;

    @Column(name = "modifie_le", nullable = false)
    private LocalDateTime modifieLe;

    @Column(name = "annulee_le")
    private LocalDateTime annuleeLe;

    protected Reservation() {
    }

    public Reservation(Espace espace, User demandeur, LocalDateTime debut, LocalDateTime fin) {
        this.espace = espace;
        this.demandeur = demandeur;
        this.debut = debut;
        this.fin = fin;
        this.statut = ReservationStatut.DEMANDEE;
    }

    public void confirmer() {
        verifierEnAttente();
        statut = ReservationStatut.CONFIRMEE;
    }

    public void refuser() {
        verifierEnAttente();
        statut = ReservationStatut.REFUSEE;
    }

    public void annulerPourBlocage() {
        if (statut != ReservationStatut.CONFIRMEE) {
            throw new ReservationTransitionInvalideException(
                    "Seule une réservation confirmée peut être annulée par un blocage");
        }
        statut = ReservationStatut.ANNULEE;
        motifAnnulation = "salle bloquée";
        annuleeLe = LocalDateTime.now();
    }

    private void verifierEnAttente() {
        if (statut != ReservationStatut.DEMANDEE) {
            throw new ReservationTransitionInvalideException(
                    "Seule une demande en attente peut être décidée");
        }
    }

    @PrePersist
    void avantCreation() {
        LocalDateTime maintenant = LocalDateTime.now();
        if (creeLe == null) {
            creeLe = maintenant;
        }
        modifieLe = maintenant;
    }

    @PreUpdate
    void avantModification() {
        modifieLe = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Espace getEspace() { return espace; }
    public User getDemandeur() { return demandeur; }
    public LocalDateTime getDebut() { return debut; }
    public LocalDateTime getFin() { return fin; }
    public ReservationStatut getStatut() { return statut; }
    public String getMotifAnnulation() { return motifAnnulation; }
    public LocalDateTime getCreeLe() { return creeLe; }
    public LocalDateTime getModifieLe() { return modifieLe; }
    public LocalDateTime getAnnuleeLe() { return annuleeLe; }
}
