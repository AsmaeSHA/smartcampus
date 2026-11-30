package ma.ensakhouribga.smartcampus.espace;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EspaceTest {

    @Test
    void estReservableUniquementLorsqueLeStatutEstActif() {
        Espace espace = new Espace("S301", "Salle", TypeEspace.SALLE_COURS);
        assertTrue(espace.estReservable());

        espace.changerStatut(StatutEspace.MAINTENANCE);
        assertFalse(espace.estReservable());

        espace.changerStatut(StatutEspace.ACTIVE);
        assertTrue(espace.estReservable());

        espace.archiver();
        assertFalse(espace.estReservable());
    }

    @Test
    void unEspaceArchiveNePeutPasChangerDeStatut() {
        Espace espace = new Espace("S302", "Salle", TypeEspace.SALLE_COURS);
        espace.changerStatut(StatutEspace.MAINTENANCE);
        espace.archiver();

        assertThrows(EspaceArchiveException.class, () -> espace.changerStatut(StatutEspace.ACTIVE));
    }
}
