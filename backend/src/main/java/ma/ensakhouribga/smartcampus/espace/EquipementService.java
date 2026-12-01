package ma.ensakhouribga.smartcampus.espace;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SC-201 : l'administrateur gère la liste des équipements de chaque espace. */
@Service
public class EquipementService {

    private final EspaceRepository espaces;
    private final EquipementRepository equipements;

    public EquipementService(EspaceRepository espaces, EquipementRepository equipements) {
        this.espaces = espaces;
        this.equipements = equipements;
    }

    @Transactional(readOnly = true)
    public List<EquipementResume> lister(Long espaceId) {
        trouverEspace(espaceId);
        return equipements.findByEspaceIdOrderByNomAsc(espaceId).stream()
                .map(EquipementResume::depuis)
                .toList();
    }

    @Transactional
    public EquipementResume ajouter(Long espaceId, EquipementRequest demande) {
        Espace espace = espaceModifiable(espaceId);
        String nom = demande.nom().trim();
        if (equipements.existsByEspaceIdAndNomIgnoreCase(espaceId, nom)) {
            throw new EquipementExistantException(dejaPresent(nom));
        }
        return EquipementResume.depuis(
                equipements.saveAndFlush(new EquipementEspace(espace, nom, demande.quantite())));
    }

    @Transactional
    public EquipementResume modifier(Long espaceId, Long equipementId, EquipementRequest demande) {
        espaceModifiable(espaceId);
        EquipementEspace equipement = equipements.findByIdAndEspaceId(equipementId, espaceId)
                .orElseThrow(EquipementIntrouvableException::new);
        String nom = demande.nom().trim();
        if (equipements.existsByEspaceIdAndNomIgnoreCaseAndIdNot(espaceId, nom, equipementId)) {
            throw new EquipementExistantException(dejaPresent(nom));
        }
        equipement.modifier(nom, demande.quantite());
        return EquipementResume.depuis(equipements.saveAndFlush(equipement));
    }

    @Transactional
    public void supprimer(Long espaceId, Long equipementId) {
        espaceModifiable(espaceId);
        EquipementEspace equipement = equipements.findByIdAndEspaceId(equipementId, espaceId)
                .orElseThrow(EquipementIntrouvableException::new);
        equipements.delete(equipement);
    }

    /** Équipements saisis dans le formulaire de création de l'espace. */
    @Transactional
    public void ajouterALaCreation(Espace espace, List<EquipementRequest> demandes) {
        verifierSansDoublon(demandes);
        for (EquipementRequest demande : demandes) {
            equipements.save(new EquipementEspace(espace, demande.nom().trim(), demande.quantite()));
        }
        equipements.flush();
    }

    /** À appeler avant de créer l'espace, pour refuser la demande entière en cas de doublon. */
    void verifierSansDoublon(List<EquipementRequest> demandes) {
        Set<String> noms = new HashSet<>();
        for (EquipementRequest demande : demandes) {
            String nom = demande.nom().trim();
            if (!noms.add(nom.toLowerCase(Locale.ROOT))) {
                throw new EquipementExistantException("L'équipement « " + nom + " » est saisi deux fois");
            }
        }
    }

    private Espace espaceModifiable(Long espaceId) {
        Espace espace = trouverEspace(espaceId);
        if (espace.getStatut() == StatutEspace.ARCHIVE) {
            throw new EspaceArchiveException("Un espace archivé ne peut plus être modifié");
        }
        return espace;
    }

    private Espace trouverEspace(Long espaceId) {
        return espaces.findById(espaceId)
                .orElseThrow(() -> new EspaceIntrouvableException("Cet espace n'existe pas"));
    }

    private static String dejaPresent(String nom) {
        return "L'équipement « " + nom + " » existe déjà dans cet espace : modifiez sa quantité";
    }
}
