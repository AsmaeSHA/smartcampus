package ma.ensakhouribga.smartcampus.espace;

public record EquipementResume(Long id, String nom, int quantite) {

    static EquipementResume depuis(EquipementEspace equipement) {
        return new EquipementResume(equipement.getId(), equipement.getNom(), equipement.getQuantite());
    }
}
