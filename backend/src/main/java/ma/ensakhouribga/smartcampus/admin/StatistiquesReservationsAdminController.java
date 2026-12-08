package ma.ensakhouribga.smartcampus.admin;

import java.time.LocalDate;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/statistiques")
public class StatistiquesReservationsAdminController {

    private final StatistiquesReservationsService statistiques;
    private final StatistiquesReservationsCsv csv;

    public StatistiquesReservationsAdminController(
            StatistiquesReservationsService statistiques, StatistiquesReservationsCsv csv) {
        this.statistiques = statistiques;
        this.csv = csv;
    }

    @GetMapping
    public ResponseEntity<?> obtenir(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        if (periodeInvalide(debut, fin)) {
            return periodeInvalide();
        }
        return ResponseEntity.ok(statistiques.calculer(debut, fin));
    }

    @GetMapping("/export")
    public ResponseEntity<?> exporter(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        if (periodeInvalide(debut, fin)) {
            return periodeInvalide();
        }

        String nomFichier = "statistiques-reservations_" + debut + "_" + fin + ".csv";
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(nomFichier, StandardCharsets.UTF_8).build().toString())
                .body(csv.generer(statistiques.calculer(debut, fin)));
    }

    private boolean periodeInvalide(LocalDate debut, LocalDate fin) {
        return debut.isAfter(fin) || fin.equals(LocalDate.MAX);
    }

    private ResponseEntity<Map<String, String>> periodeInvalide() {
        return ResponseEntity.badRequest().body(Map.of(
                "message", "La date de début doit précéder ou être égale à la date de fin."));
    }
}
