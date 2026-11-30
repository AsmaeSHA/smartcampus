package ma.ensakhouribga.smartcampus.annonce;

import java.time.LocalDateTime;

public record AnnonceResume(
        Long id,
        String auteurEmail,
        String titre,
        String contenu,
        PublicTypeAnnonce publicType,
        PublicValeurAnnonce publicValeur,
        EtatAnnonce etat,
        LocalDateTime publieeLe,
        LocalDateTime expireLe,
        LocalDateTime creeLe,
        LocalDateTime retireeLe) {

    static AnnonceResume depuis(Annonce annonce) {
        return new AnnonceResume(
                annonce.getId(),
                annonce.getAuteur().getEmail(),
                annonce.getTitre(),
                annonce.getContenu(),
                annonce.getPublicType(),
                annonce.getPublicValeur(),
                annonce.etatA(LocalDateTime.now()),
                annonce.getPublieeLe(),
                annonce.getExpireLe(),
                annonce.getCreeLe(),
                annonce.getRetireeLe());
    }
}
