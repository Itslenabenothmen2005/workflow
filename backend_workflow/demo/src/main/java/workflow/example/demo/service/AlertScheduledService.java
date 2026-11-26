package workflow.example.demo.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import workflow.example.demo.model.entity.Alerte;
import workflow.example.demo.model.entity.NiveauAlerte;
import workflow.example.demo.model.entity.Project;
import workflow.example.demo.model.entity.StatutProjet;
import workflow.example.demo.model.entity.TypeAlerte;
import workflow.example.demo.repository.AlerteRepository;
import workflow.example.demo.repository.EntrepriseRepository;
import workflow.example.demo.repository.ProjectRepository;

@Service
public class AlertScheduledService {

    private final EntrepriseRepository entreprises;
    private final ProjectRepository projets;
    private final AlerteRepository alertes;

    public AlertScheduledService(
            EntrepriseRepository entreprises,
            ProjectRepository projets,
            AlerteRepository alertes) {
        this.entreprises = entreprises;
        this.projets = projets;
        this.alertes = alertes;
    }

    @Scheduled(cron = "0 0 6 * * *")
    @Transactional
    public void generateDailyAlerts() {
        entreprises.findAll().forEach(company ->
                projets.findByEntrepriseId(company.getId()).forEach(project ->
                        createLateProjectAlert(project)));
    }

    private void createLateProjectAlert(Project project) {
        if (project.getDateFin() == null
                || !project.getDateFin().isBefore(LocalDate.now())
                || project.getStatut() == StatutProjet.TERMINE) {
            return;
        }
        String title = "Projet en retard : " + project.getTitre();
        boolean duplicate = alertes.existsByEntrepriseIdAndProjetIdAndTypeAndTitre(
                project.getEntreprise().getId(),
                project.getId(),
                TypeAlerte.RETARD,
                title);
        if (duplicate) return;
        Alerte alert = new Alerte();
        alert.setEntreprise(project.getEntreprise());
        alert.setNiveau(NiveauAlerte.URGENT);
        alert.setType(TypeAlerte.RETARD);
        alert.setTitre(title);
        alert.setDescription("L'échéance du projet " + project.getTitre()
                + " est dépassée. Une action de rattrapage est requise.");
        alert.setProjet(project);
        alert.setLue(false);
        alert.setArchivee(false);
        alert.setDateCreation(LocalDateTime.now());
        alertes.save(alert);
    }
}
