package workflow.example.demo.mapper;

import java.time.LocalDate;

import org.springframework.stereotype.Component;

import workflow.example.demo.model.dto.acteurNum2.UpdateProjectRequest;
import workflow.example.demo.model.entity.AvisClient;
import workflow.example.demo.model.entity.Project;

@Component
public class AvisClientMapper {

    public AvisClient mapToEntity(UpdateProjectRequest request, Project projet) {
        if (request.getNote() == null && (request.getCommentaire() == null || request.getCommentaire().isBlank())) {
            return null;
        }

        AvisClient avisClient = new AvisClient();
        avisClient.setNote(request.getNote() != null ? request.getNote() : 0);
        avisClient.setCommentaire(request.getCommentaire());
        avisClient.setDate(request.getDateAvis() != null ? request.getDateAvis() : LocalDate.now());
        avisClient.setProjet(projet);
        return avisClient;
    }
}
