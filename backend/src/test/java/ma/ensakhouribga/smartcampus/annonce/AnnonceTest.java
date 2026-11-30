package ma.ensakhouribga.smartcampus.annonce;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import ma.ensakhouribga.smartcampus.user.Role;
import ma.ensakhouribga.smartcampus.user.User;
import org.junit.jupiter.api.Test;

class AnnonceTest {

    private final User auteur = new User(
            "admin.annonce@ensakh.ma", "hash", "Admin", "Annonce", Role.ADMINISTRATEUR, true);

    @Test
    void estActiveSeulementSiPublieeNonExpireeEtNonRetiree() {
        Annonce annonce = annonce(PublicTypeAnnonce.TOUS, null, LocalDateTime.now().plusHours(1));
        assertFalse(annonce.estActive());

        annonce.publier();
        assertTrue(annonce.estActive());

        Annonce expiree = annonce(PublicTypeAnnonce.TOUS, null, LocalDateTime.now().minusSeconds(1));
        expiree.publier();
        assertFalse(expiree.estActive());

        annonce.retirer();
        assertFalse(annonce.estActive());
    }

    @Test
    void estDestineeAFiltreLesAnnoncesParRoleEtInclutCellesPourTous() {
        Annonce tous = annonce(PublicTypeAnnonce.TOUS, null, LocalDateTime.now().plusHours(1));
        Annonce etudiants = annonce(
                PublicTypeAnnonce.ROLE, PublicValeurAnnonce.ETUDIANT, LocalDateTime.now().plusHours(1));
        Annonce enseignants = annonce(
                PublicTypeAnnonce.ROLE, PublicValeurAnnonce.ENSEIGNANT, LocalDateTime.now().plusHours(1));

        assertTrue(tous.estDestineeA(PublicValeurAnnonce.ETUDIANT));
        assertTrue(tous.estDestineeA(PublicValeurAnnonce.ENSEIGNANT));
        assertTrue(etudiants.estDestineeA(PublicValeurAnnonce.ETUDIANT));
        assertFalse(etudiants.estDestineeA(PublicValeurAnnonce.ENSEIGNANT));
        assertTrue(enseignants.estDestineeA(PublicValeurAnnonce.ENSEIGNANT));
        assertFalse(enseignants.estDestineeA(PublicValeurAnnonce.ETUDIANT));
    }

    private Annonce annonce(
            PublicTypeAnnonce publicType,
            PublicValeurAnnonce publicValeur,
            LocalDateTime expireLe) {
        return new Annonce(auteur, "Titre", "Contenu", publicType, publicValeur, expireLe);
    }
}
