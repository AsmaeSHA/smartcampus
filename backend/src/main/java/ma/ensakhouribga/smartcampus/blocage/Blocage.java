package ma.ensakhouribga.smartcampus.blocage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import ma.ensakhouribga.smartcampus.espace.Espace;
import ma.ensakhouribga.smartcampus.user.User;

@Entity
@Table(name = "blocages")
public class Blocage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "espace_id", nullable = false)
    private Espace espace;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cree_par_id", nullable = false)
    private User creePar;

    @Column(nullable = false)
    private LocalDateTime debut;

    @Column(nullable = false)
    private LocalDateTime fin;

    @Column(nullable = false, length = 500)
    private String motif;

    @Column(name = "cree_le", nullable = false, updatable = false)
    private LocalDateTime creeLe;

    @Column(name = "leve_le")
    private LocalDateTime leveLe;

    protected Blocage() {
    }

    public Blocage(Espace espace, User creePar, LocalDateTime debut, LocalDateTime fin, String motif) {
        this.espace = espace;
        this.creePar = creePar;
        this.debut = debut;
        this.fin = fin;
        this.motif = motif;
    }

    public void lever() {
        if (leveLe != null) {
            throw new BlocageDejaLeveException("Ce blocage a déjà été levé");
        }
        leveLe = LocalDateTime.now();
    }

    @PrePersist
    void avantCreation() {
        if (creeLe == null) {
            creeLe = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Espace getEspace() {
        return espace;
    }

    public User getCreePar() {
        return creePar;
    }

    public LocalDateTime getDebut() {
        return debut;
    }

    public LocalDateTime getFin() {
        return fin;
    }

    public String getMotif() {
        return motif;
    }

    public LocalDateTime getCreeLe() {
        return creeLe;
    }

    public LocalDateTime getLeveLe() {
        return leveLe;
    }
}
