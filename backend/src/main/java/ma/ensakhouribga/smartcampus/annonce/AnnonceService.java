package ma.ensakhouribga.smartcampus.annonce;

import java.time.LocalDateTime;
import java.util.List;
import ma.ensakhouribga.smartcampus.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnnonceService {

    private final AnnonceRepository annonces;

    public AnnonceService(AnnonceRepository annonces) {
        this.annonces = annonces;
    }

    @Transactional
    public AnnonceResume publier(CreerAnnonceRequest demande, User auteur) {
        verifierDemande(demande);
        Annonce annonce = new Annonce(
                auteur,
                demande.titre().trim(),
                demande.contenu().trim(),
                demande.publicType(),
                valeurPublique(demande),
                demande.expireLe());
        annonce.publier();
        return AnnonceResume.depuis(annonces.saveAndFlush(annonce));
    }

    @Transactional
    public AnnonceResume modifier(Long id, CreerAnnonceRequest demande) {
        verifierDemande(demande);
        Annonce annonce = annonces.findById(id)
                .orElseThrow(() -> new AnnonceIntrouvableException("Cette annonce n'existe pas"));
        annonce.modifier(
                demande.titre().trim(),
                demande.contenu().trim(),
                demande.publicType(),
                valeurPublique(demande),
                demande.expireLe());
        return AnnonceResume.depuis(annonces.saveAndFlush(annonce));
    }

    @Transactional
    public AnnonceResume retirer(Long id) {
        Annonce annonce = annonces.findById(id)
                .orElseThrow(() -> new AnnonceIntrouvableException("Cette annonce n'existe pas"));
        annonce.retirer();
        return AnnonceResume.depuis(annonces.saveAndFlush(annonce));
    }

    @Transactional(readOnly = true)
    public List<AnnonceResume> lister() {
        return annonces.findAllByOrderByCreeLeDesc().stream()
                .map(AnnonceResume::depuis)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnnonceResume> listerActivesPour(PublicValeurAnnonce publicValeur) {
        return annonces.findAllByOrderByPublieeLeDesc().stream()
                .filter(Annonce::estActive)
                .filter(annonce -> annonce.estDestineeA(publicValeur))
                .map(AnnonceResume::depuis)
                .toList();
    }

    private PublicValeurAnnonce valeurPublique(CreerAnnonceRequest demande) {
        return demande.publicType() == PublicTypeAnnonce.TOUS ? null : demande.publicValeur();
    }

    private void verifierDemande(CreerAnnonceRequest demande) {
        if (!demande.expireLe().isAfter(LocalDateTime.now())) {
            throw new AnnonceInvalideException("La date d'expiration doit être dans le futur");
        }
        if (demande.publicType() == PublicTypeAnnonce.ROLE && demande.publicValeur() == null) {
            throw new AnnonceInvalideException("Le public ciblé est obligatoire pour une annonce par rôle");
        }
        if (demande.publicType() == PublicTypeAnnonce.TOUS && demande.publicValeur() != null) {
            throw new AnnonceInvalideException("Le public ciblé doit être vide lorsque le public est TOUS");
        }
    }
}
