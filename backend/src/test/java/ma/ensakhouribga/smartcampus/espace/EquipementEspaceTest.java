package ma.ensakhouribga.smartcampus.espace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class EquipementEspaceTest {

    private final Espace salle = new Espace("TP-1", "Salle TP 1", TypeEspace.SALLE_COURS);

    @Test
    void leNomEstNettoye() {
        EquipementEspace equipement = new EquipementEspace(salle, "  PC  ", 30);
        assertEquals("PC", equipement.getNom());
        assertEquals(30, equipement.getQuantite());
    }

    @Test
    void laQuantiteEstEntreUnEt999() {
        assertThrows(EquipementInvalideException.class, () -> new EquipementEspace(salle, "PC", 0));
        assertThrows(EquipementInvalideException.class, () -> new EquipementEspace(salle, "PC", 1000));
    }

    @Test
    void leNomEstObligatoire() {
        assertThrows(EquipementInvalideException.class, () -> new EquipementEspace(salle, " ", 1));
        assertThrows(EquipementInvalideException.class, () -> new EquipementEspace(salle, null, 1));
    }
}
