package workflow.example.demo.mapper;

import org.springframework.stereotype.Component;

import workflow.example.demo.model.entity.Project;
import workflow.example.demo.model.entity.ProjetEmployee;
import workflow.example.demo.model.entity.User;

@Component
public class ProjetEmployeeMapper {

    public ProjetEmployee mapToEntity(Project projet, User utilisateur, User assignePar) {
        ProjetEmployee projetEmployee = new ProjetEmployee();
        projetEmployee.setProjet(projet);
        projetEmployee.setUtilisateur(utilisateur);
        projetEmployee.setAssignePar(assignePar);
        projetEmployee.setDateAssignation(java.time.LocalDate.now());
        return projetEmployee;
    }
}
