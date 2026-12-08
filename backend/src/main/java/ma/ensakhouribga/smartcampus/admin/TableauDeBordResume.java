package ma.ensakhouribga.smartcampus.admin;

public record TableauDeBordResume(
        long demandesEnAttente,
        long reservationsConfirmeesProchains7Jours,
        long signalementsOuverts,
        long espacesEnMaintenance) {
}
