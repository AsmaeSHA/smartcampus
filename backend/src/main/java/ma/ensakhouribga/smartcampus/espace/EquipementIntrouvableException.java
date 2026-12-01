package ma.ensakhouribga.smartcampus.espace;

public class EquipementIntrouvableException extends RuntimeException {

    public EquipementIntrouvableException() {
        super("Cet équipement n'existe pas");
    }
}
