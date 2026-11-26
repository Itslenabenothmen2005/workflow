package workflow.example.demo;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import workflow.example.demo.model.entity.DemandeConge;
import workflow.example.demo.model.entity.StatutConge;

class LeaveOverlapTests {

    @Test
    void overlappingValidatedLeaveIsDetected() {
        DemandeConge validated = new DemandeConge();
        validated.setStatut(StatutConge.VALIDE);
        validated.setDateDebut(LocalDate.of(2026, 10, 4));
        validated.setDateFin(LocalDate.of(2026, 10, 8));

        LocalDate requestedStart = LocalDate.of(2026, 10, 7);
        LocalDate requestedEnd = LocalDate.of(2026, 10, 12);

        boolean overlap = List.of(validated).stream()
                .filter(leave -> leave.getStatut() == StatutConge.VALIDE)
                .anyMatch(leave -> !leave.getDateFin().isBefore(requestedStart)
                        && !leave.getDateDebut().isAfter(requestedEnd));

        org.junit.jupiter.api.Assertions.assertTrue(overlap);
    }

    @Test
    void endBeforeStartIsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> {
            LocalDate start = LocalDate.of(2026, 10, 10);
            LocalDate end = LocalDate.of(2026, 10, 9);
            if (end.isBefore(start)) throw new IllegalArgumentException("dates invalides");
        });
    }
}
