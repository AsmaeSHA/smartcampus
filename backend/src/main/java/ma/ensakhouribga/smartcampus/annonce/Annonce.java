package ma.ensakhouribga.smartcampus.annonce;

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
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import ma.ensakhouribga.smartcampus.user.User;

@Entity
@Table(name = "annonces")
public class Annonce {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "auteur_id", nullable = false)
    private User auteur;

    @Column(nullable = false, length = 200)
    private String titre;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenu;

    @Enumerated(EnumType.STRING)
    @Column(name = "public_type", nullable = false, length = 20)
    private PublicTypeAnnonce publicType;

    @Enumerated(EnumType.STRING)
    @Column(name = "public_valeur", length = 20)
    private PublicValeurAnnonce publicValeur;

    @Column(name = "publiee_le", nullable = false)
    private LocalDateTime publieeLe;

    @Column(name = "expire_le", nullable = false)
    private LocalDateTime expireLe;

    @Column(name = "cree_le", nullable = false, updatable = false)
    private LocalDateTime creeLe;

    @Column(name = "retiree_le")
    private LocalDateTime retireeLe;

    protected Annonce() {
    }

    public Annonce(
            User auteur,
            String titre,
            String contenu,
            PublicTypeAnnonce publicType,
            PublicValeurAnnonce publicValeur,
            LocalDateTime expireLe) {
        this.auteur = auteur;
        this.titre = titre;
        this.contenu = contenu;
        this.publicType = publicType;
        this.publicValeur = publicValeur;
        this.expireLe = expireLe;
    }

    public void modifier(
            String titre,
            String contenu,
            PublicTypeAnnonce publicType,
            PublicValeurAnnonce publicValeur,
            LocalDateTime expireLe) {
        this.titre = titre;
        this.contenu = contenu;
        this.publicType = publicType;
        this.publicValeur = publicValeur;
        this.expireLe = expireLe;
    }

    public void retirer() {
        if (retireeLe == null) {
            retireeLe = LocalDateTime.now();
        }
    }

    public void publier() {
        if (publieeLe == null) {
            publieeLe = LocalDateTime.now();
        }
    }

    public boolean estActive() {
        return estActiveA(LocalDateTime.now());
    }

    public boolean estDestineeA(PublicValeurAnnonce publicValeur) {
        return publicType == PublicTypeAnnonce.TOUS
                || (publicType == PublicTypeAnnonce.ROLE && publicValeur != null
                && this.publicValeur == publicValeur);
    }

    public EtatAnnonce etatA(LocalDateTime maintenant) {
        if (retireeLe != null) {
            return EtatAnnonce.RETIREE;
        }
        return estActiveA(maintenant) ? EtatAnnonce.ACTIVE : EtatAnnonce.EXPIREE;
    }

    private boolean estActiveA(LocalDateTime maintenant) {
        return publieeLe != null
                && !publieeLe.isAfter(maintenant)
                && expireLe != null
                && expireLe.isAfter(maintenant)
                && retireeLe == null;
    }

    @PrePersist
    void avantCreation() {
        LocalDateTime maintenant = LocalDateTime.now();
        if (creeLe == null) {
            creeLe = maintenant;
        }
        if (publieeLe == null) {
            publieeLe = maintenant;
        }
    }

    public Long getId() {
        return id;
    }

    public User getAuteur() {
        return auteur;
    }

    public String getTitre() {
        return titre;
    }

    public String getContenu() {
        return contenu;
    }

    public PublicTypeAnnonce getPublicType() {
        return publicType;
    }

    public PublicValeurAnnonce getPublicValeur() {
        return publicValeur;
    }

    public LocalDateTime getPublieeLe() {
        return publieeLe;
    }

    public LocalDateTime getExpireLe() {
        return expireLe;
    }

    public LocalDateTime getCreeLe() {
        return creeLe;
    }

    public LocalDateTime getRetireeLe() {
        return retireeLe;
    }
}
