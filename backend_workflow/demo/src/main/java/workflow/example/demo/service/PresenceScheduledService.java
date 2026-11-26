package workflow.example.demo.service;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Tâche planifiée vérifiant chaque minute les pointages manquants
 * afin de notifier les chefs d'équipe en retard après 08:30 et marquer absent après 09:30.
 */
@Service
public class PresenceScheduledService {

    private final PresenceService presenceService;

    public PresenceScheduledService(PresenceService presenceService) {
        this.presenceService = presenceService;
    }

    @Scheduled(fixedDelay = 60000, initialDelay = 15000)
    public void monitorCheckIns() {
        presenceService.evaluateAllTeamsAttendance(LocalDate.now(), LocalTime.now());
    }
}
