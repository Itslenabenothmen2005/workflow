package workflow.example.demo.mapper;

import org.springframework.stereotype.Component;

import workflow.example.demo.model.entity.Equipe;
import workflow.example.demo.model.entity.Project;
import workflow.example.demo.model.entity.ProjectEquipe;
import workflow.example.demo.model.entity.User;

@Component
public class ProjetEquipeMapper {

    // Mapping pour l'API "ajout projet" : création d'une entité ProjectEquipe à partir d'un projet, d'une équipe et d'un utilisateur assigné.
    public ProjectEquipe mapToEntity(Project projet, Equipe equipe, User assignePar) {
        ProjectEquipe projectEquipe = new ProjectEquipe();
        projectEquipe.setProjet(projet);
        projectEquipe.setEquipe(equipe);
        projectEquipe.setAssignePar(assignePar);
        return projectEquipe;
    }
}
