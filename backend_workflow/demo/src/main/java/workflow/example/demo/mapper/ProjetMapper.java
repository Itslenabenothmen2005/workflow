package workflow.example.demo.mapper;

import org.springframework.stereotype.Component;

import workflow.example.demo.model.dto.acteurNum1.AjoutProjetRequest;
import workflow.example.demo.model.dto.acteurNum2.UpdateProjectRequest;

import workflow.example.demo.model.entity.Project;
import workflow.example.demo.model.entity.StatutProjet;

@Component
public class ProjetMapper {

    // Mapping pour l'API "ajout projet"

    public Project mapToEntity(AjoutProjetRequest request) {
        Project projet = new Project();
        projet.setTitre(request.getNomProjet());
        projet.setDescription(request.getDescription());
        projet.setDateDebut(request.getDate_debut());
        projet.setDateFin(request.getDate_fin());
        projet.setChefProjetId(request.getResponsableId());
        if (request.getStatut() != null) {
                projet.setStatut(StatutProjet.valueOf(request.getStatut().trim().toUpperCase()));
            }
        else {
            projet.setStatut(StatutProjet.A_FAIRE);
        }
        if (request.getEst_archive() != null) {
            projet.setEstArchive("OUI".equalsIgnoreCase(request.getEst_archive()) || "TRUE".equalsIgnoreCase(request.getEst_archive()));
        }
        return projet;
    }


    // Mapping pour l'API "update projet"
    public void updateEntityFromRequest(Project projet, UpdateProjectRequest request) {
        if (request.getStatut() != null && !request.getStatut().isBlank()) {
                projet.setStatut(StatutProjet.valueOf(request.getStatut().trim().toUpperCase()));

        if (request.getEstArchive() != null) {
            projet.setEstArchive(request.getEstArchive());
        }
    }
}
}
