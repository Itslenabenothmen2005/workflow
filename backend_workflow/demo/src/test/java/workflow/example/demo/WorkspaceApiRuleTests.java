package workflow.example.demo;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import workflow.example.demo.model.entity.StatutTache;
import workflow.example.demo.model.entity.Tache;

class WorkspaceApiRuleTests {

    @Test
    void overdueTaskIsCalculatedNotStored() {
        Tache task = new Tache();
        task.setDateFinPrevue(LocalDate.now().minusDays(1));
        task.setStatut(StatutTache.EN_COURS);
        assertTrue(task.isEnRetard());

        task.setStatut(StatutTache.FAIT);
        assertFalse(task.isEnRetard());
    }

    @Test
    void leaveOverlapIsInclusive() {
        LocalDate validatedStart = LocalDate.of(2026, 11, 10);
        LocalDate validatedEnd = LocalDate.of(2026, 11, 15);
        LocalDate requestedStart = LocalDate.of(2026, 11, 15);
        LocalDate requestedEnd = LocalDate.of(2026, 11, 18);

        boolean overlap = !validatedEnd.isBefore(requestedStart)
                && !validatedStart.isAfter(requestedEnd);
        assertTrue(overlap);
    }
}
