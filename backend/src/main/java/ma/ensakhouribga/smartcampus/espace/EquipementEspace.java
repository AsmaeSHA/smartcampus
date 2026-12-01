package ma.ensakhouribga.smartcampus.espace;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** SC-201 : un équipement d'un espace (ex. « PC » × 30 dans une salle de TP informatique). */
@Entity
@Table(name = "equipements_espace",
        uniqueConstraints = @UniqueConstraint(name = "uk_equipements_espace_nom", columnNames = {"espace_id", "nom"}))
public class EquipementEspace {

    public static final int LONGUEUR_NOM_MAX = 100;
    public static final int QUANTITE_MAX = 999;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "espace_id", nullable = false)
    private Espace espace;

    @Column(nullable = false, length = LONGUEUR_NOM_MAX)
    private String nom;

    @Column(nullable = false)
    private int quantite;

    protected EquipementEspace() {
    }

    public EquipementEspace(Espace espace, String nom, int quantite) {
        this.espace = espace;
        modifier(nom, quantite);
    }

    public void modifier(String nouveauNom, int nouvelleQuantite) {
        if (nouveauNom == null || nouveauNom.isBlank()) {
            throw new EquipementInvalideException("Le nom de l'équipement est obligatoire");
        }
        String nomNettoye = nouveauNom.trim();
        if (nomNettoye.length() > LONGUEUR_NOM_MAX) {
            throw new EquipementInvalideException("Le nom de l'équipement fait au plus 100 caractères");
        }
        if (nouvelleQuantite < 1 || nouvelleQuantite > QUANTITE_MAX) {
            throw new EquipementInvalideException("La quantité doit être comprise entre 1 et 999");
        }
        this.nom = nomNettoye;
        this.quantite = nouvelleQuantite;
    }

    public Long getId() {
        return id;
    }

    public Espace getEspace() {
        return espace;
    }

    public String getNom() {
        return nom;
    }

    public int getQuantite() {
        return quantite;
    }
}
