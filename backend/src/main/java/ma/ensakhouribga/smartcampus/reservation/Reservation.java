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

    @Column(name = "debut", nullable = false)
    private LocalDateTime debut;

    @Column(name = "fin", nullable = false)
    private LocalDateTime fin;

    @Column(nullable = false, length = 1000)
    private String justification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutReservation statut;

    @Column(name = "raison_annulation", length = 500)
    private String raisonAnnulation;

    @Column(name = "cree_le", nullable = false, updatable = false)
    private LocalDateTime creeLe;

    @Column(name = "modifie_le", nullable = false)
    private LocalDateTime modifieLe;

    @Column(name = "annulee_le")
    private LocalDateTime annuleeLe;

    /** Personne qui a annulé : le demandeur ou un administrateur (vide si l'annulation est ancienne). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "annule_par")
    private User annulePar;

    /** Administrateur qui a validé ou refusé la demande (SC-22, SC-23). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decide_par")
    private User decidePar;

    @Column(name = "decide_le")
    private LocalDateTime decideLe;

    /** Motif du refus (obligatoire), ou motif du refus automatique « Créneau déjà confirmé » (R9). */
    @Column(name = "motif_decision", length = 500)
    private String motifDecision;

    protected Reservation() {
    }

    public Reservation(Espace espace, User demandeur, LocalDateTime debut, LocalDateTime fin,
                       String justification) {
        this.espace = espace;
        this.demandeur = demandeur;
        this.debut = debut;
        this.fin = fin;
        this.justification = justification;
        this.statut = StatutReservation.EN_ATTENTE;
    }

    public void confirmer() {
        verifierEnAttente();
        statut = StatutReservation.CONFIRMEE;
    }

    /** SC-22 : l'administrateur valide la demande ; on garde qui a décidé et quand. */
    public void confirmer(User administrateur) {
        confirmer();
        decidePar = administrateur;
        decideLe = LocalDateTime.now();
    }

    public void refuser() {
        verifierEnAttente();
        statut = StatutReservation.REFUSEE;
    }

    /** SC-23 : l'administrateur refuse la demande avec un motif obligatoire. */
    public void refuser(User administrateur, String motif) {
        if (motif == null || motif.isBlank()) {
            throw new ReservationInvalideException("Le motif du refus est obligatoire");
        }
        refuser();
        decidePar = administrateur;
        decideLe = LocalDateTime.now();
        motifDecision = motif.trim();
    }

    public void annuler(String raison) {
        if (statut != StatutReservation.EN_ATTENTE && statut != StatutReservation.CONFIRMEE) {
            throw new ReservationInvalideException("Cette réservation ne peut plus être annulée");
        }
        statut = StatutReservation.ANNULEE;
        raisonAnnulation = raison;
        annuleeLe = LocalDateTime.now();
    }

    /** Annulation en gardant son auteur (demandeur, administrateur, ou blocage de la salle). */
    public void annuler(String raison, User auteur) {
        annuler(raison);
        annulePar = auteur;
    }

    /** SC-131 : une réservation confirmée dont l'heure de fin est passée devient TERMINEE. */
    public void terminer() {
        if (statut != StatutReservation.CONFIRMEE) {
            throw new ReservationInvalideException("Seule une réservation confirmée peut être terminée");
        }
        statut = StatutReservation.TERMINEE;
    }

    private void verifierEnAttente() {
        if (statut != StatutReservation.EN_ATTENTE) {
            throw new ReservationInvalideException("Cette demande a déjà été traitée");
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
    public String getJustification() { return justification; }
    public StatutReservation getStatut() { return statut; }
    public String getRaisonAnnulation() { return raisonAnnulation; }
    public LocalDateTime getCreeLe() { return creeLe; }
    public LocalDateTime getModifieLe() { return modifieLe; }
    public LocalDateTime getAnnuleeLe() { return annuleeLe; }
    public User getAnnulePar() { return annulePar; }
    public User getDecidePar() { return decidePar; }
    public LocalDateTime getDecideLe() { return decideLe; }
    public String getMotifDecision() { return motifDecision; }
}
