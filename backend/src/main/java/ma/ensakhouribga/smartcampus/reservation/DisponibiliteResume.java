package ma.ensakhouribga.smartcampus.reservation;

import java.time.LocalDateTime;

public record DisponibiliteResume(
        String type,
        LocalDateTime debut,
        LocalDateTime fin,
        String motif) {
}
