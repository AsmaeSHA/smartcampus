package ma.ensakhouribga.smartcampus.blocage;

import java.time.LocalDateTime;

public record BlocageResume(
        Long id,
        Long espaceId,
        String creeParEmail,
        LocalDateTime debut,
        LocalDateTime fin,
        String motif,
        LocalDateTime creeLe,
        LocalDateTime leveLe) {

    static BlocageResume depuis(Blocage blocage) {
        return new BlocageResume(
                blocage.getId(),
                blocage.getEspace().getId(),
                blocage.getCreePar().getEmail(),
                blocage.getDebut(),
                blocage.getFin(),
                blocage.getMotif(),
                blocage.getCreeLe(),
                blocage.getLeveLe());
    }
}
