package ma.ensakhouribga.smartcampus.admin;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class StatistiquesReservationsCsv {

    public byte[] generer(StatistiquesReservationsResume statistiques) {
        StringBuilder csv = new StringBuilder("\uFEFF");
        ajouterLigne(csv, "Catégorie", "Période", "Espace", "Statut",
                "Nombre de réservations", "Taux de refus");

        statistiques.parMois().forEach(ligne -> ajouterLigne(
                csv, "Par mois",
                String.format("%04d-%02d", ligne.annee(), ligne.mois()),
                "", "", Long.toString(ligne.nombreReservations()), ""));
        statistiques.parEspace().forEach(ligne -> ajouterLigne(
                csv, "Par espace", "", ligne.nomEspace(), "",
                Long.toString(ligne.nombreReservations()), ""));
        statistiques.parStatut().forEach(ligne -> ajouterLigne(
                csv, "Par statut", "", "", ligne.statut().name(),
                Long.toString(ligne.nombreReservations()), ""));
        statistiques.top5Espaces().forEach(ligne -> ajouterLigne(
                csv, "Top 5", "", ligne.nomEspace(), "",
                Long.toString(ligne.nombreReservations()), ""));
        ajouterLigne(csv, "Taux de refus", "", "", "", "",
                formaterTauxRefus(statistiques.tauxRefus()));

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String formaterTauxRefus(double taux) {
        return new DecimalFormat("0.##%", DecimalFormatSymbols.getInstance(Locale.FRANCE)).format(taux);
    }

    private void ajouterLigne(StringBuilder csv, String... colonnes) {
        for (int index = 0; index < colonnes.length; index++) {
            if (index > 0) {
                csv.append(';');
            }
            csv.append(echapper(colonnes[index]));
        }
        csv.append("\r\n");
    }

    private String echapper(String valeur) {
        String contenu = valeur == null ? "" : valeur;
        if (contenu.indexOf(';') < 0 && contenu.indexOf('"') < 0
                && contenu.indexOf('\r') < 0 && contenu.indexOf('\n') < 0) {
            return contenu;
        }
        return '"' + contenu.replace("\"", "\"\"") + '"';
    }
}
