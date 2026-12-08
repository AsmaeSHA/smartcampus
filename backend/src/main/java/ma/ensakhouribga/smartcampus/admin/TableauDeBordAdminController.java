package ma.ensakhouribga.smartcampus.admin;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/tableau-de-bord")
public class TableauDeBordAdminController {

    private final TableauDeBordService tableauDeBord;

    public TableauDeBordAdminController(TableauDeBordService tableauDeBord) {
        this.tableauDeBord = tableauDeBord;
    }

    @GetMapping
    public TableauDeBordResume obtenir() {
        return tableauDeBord.charger();
    }
}
