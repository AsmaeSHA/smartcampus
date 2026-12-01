
package ma.ensakhouribga.smartcampus.espace;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import java.util.List;

@Service
public class EspaceService {

    private final EspaceRepository espaces;
    private final EquipementService equipementService;

    public EspaceService(EspaceRepository espaces, EquipementService equipementService) {
        this.espaces = espaces;
        this.equipementService = equipementService;
    }

    @Transactional
    public EspaceResume creer(CreerEspaceRequest demande) {
        String code = demande.code().trim();
        String nom = demande.nom().trim();
        if (espaces.existsByCode(code)) {
            throw new EspaceExistantException("Un espace existe déjà avec ce code");
        }
        equipementService.verifierSansDoublon(demande.equipements());

        try {
            Espace espace = espaces.saveAndFlush(new Espace(code, nom, demande.typeEspace()));
            equipementService.ajouterALaCreation(espace, demande.equipements());
            return EspaceResume.depuis(espace);
        } catch (DataIntegrityViolationException exception) {
            if (contrainteCodeVioliee(exception)) {
                throw new EspaceExistantException("Un espace existe déjà avec ce code");
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<EspaceResume> lister() {
        return espaces.findByStatutIn(
                        List.of(StatutEspace.ACTIVE, StatutEspace.MAINTENANCE),
                        Sort.by("code"))
                .stream()
                .map(EspaceResume::depuis)
                .toList();
    }

    @Transactional(readOnly = true)
    public EspaceResume trouverParId(Long id) {
        Espace espace = espaces.findById(id)
                .orElseThrow(() -> new EspaceIntrouvableException("Cet espace n'existe pas"));
        return EspaceResume.depuis(espace);
    }

    @Transactional
    public EspaceResume modifier(Long id, CreerEspaceRequest demande) {
        Espace espace = espaces.findById(id)
                .orElseThrow(() -> new EspaceIntrouvableException("Cet espace n'existe pas"));
        String code = demande.code().trim();
        String nom = demande.nom().trim();
        if (espaces.existsByCodeAndIdNot(code, id)) {
            throw new EspaceExistantException("Un espace existe déjà avec ce code");
        }

        espace.modifier(code, nom, demande.typeEspace());
        try {
            return EspaceResume.depuis(espaces.saveAndFlush(espace));
        } catch (DataIntegrityViolationException exception) {
            if (contrainteCodeVioliee(exception)) {
                throw new EspaceExistantException("Un espace existe déjà avec ce code");
            }
            throw exception;
        }
    }

    @Transactional
    public EspaceResume archiver(Long id) {
        Espace espace = espaces.findById(id)
                .orElseThrow(() -> new EspaceIntrouvableException("Cet espace n'existe pas"));

        if (espace.getStatut() == StatutEspace.ARCHIVE) {
            return EspaceResume.depuis(espace);
        }

        espace.archiver();
        return EspaceResume.depuis(espaces.saveAndFlush(espace));
    }

    @Transactional
    public EspaceResume changerStatut(Long id, StatutEspace nouveauStatut) {
        Espace espace = espaces.findById(id)
                .orElseThrow(() -> new EspaceIntrouvableException("Cet espace n'existe pas"));
        espace.changerStatut(nouveauStatut);
        return EspaceResume.depuis(espaces.saveAndFlush(espace));
    }

    private boolean contrainteCodeVioliee(DataIntegrityViolationException exception) {
        Throwable cause = exception;
        while (cause != null) {
            String message = cause.getMessage();
            if (message != null && message.contains("uk_espaces_code")) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
