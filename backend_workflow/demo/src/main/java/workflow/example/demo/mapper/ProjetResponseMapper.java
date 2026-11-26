package workflow.example.demo.mapper;

import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import workflow.example.demo.model.dto.acteurNum2.ProjetResponse;
import workflow.example.demo.model.entity.Project;

@Component
public class ProjetResponseMapper {

    public ProjetResponse mapToResponse(Project project) {
        if (project == null) {
            return null;
        }

        ProjetResponse response = new ProjetResponse();
        response.setId(project.getId());
        response.setTitre(project.getTitre());
        response.setDescription(project.getDescription());
        response.setDateDebut(project.getDateDebut());
        response.setDateFin(project.getDateFin());
        response.setStatut(project.getStatut());
        response.setEstArchive(project.isEstArchive());
        response.setChefProjetId(project.getChefProjetId());
        response.setProgression(project.getProgression());
        response.setNiveauRisque(project.getNiveauRisque());
        if (project.getClient() != null) {
            response.setClientId(project.getClient().getId());
            response.setClientNom(project.getClient().getNom());
        }
        response.setUrlDepot(project.getUrlDepot());

        if (project.getAvisClients() != null) {
            response.setAvisClients(project.getAvisClients().stream().map(a -> {
                ProjetResponse.AvisClientResponse dto = new ProjetResponse.AvisClientResponse();
                dto.setId(a.getId());
                dto.setNote(a.getNote());
                dto.setCommentaire(a.getCommentaire());
                dto.setDate(a.getDate());
                return dto;
            }).collect(Collectors.toList()));
        }

        if (project.getAffectationsEquipe() != null) {
            response.setEquipes(project.getAffectationsEquipe().stream().map(affectation -> {
                var e = affectation.getEquipe();
                ProjetResponse.EquipeSimpleResponse dto = new ProjetResponse.EquipeSimpleResponse();
                dto.setId(e.getId());
                dto.setNomEquipe(e.getNomEquipe());
                dto.setDescription(e.getDescription());
                dto.setCouleur(e.getCouleur());
                if (e.getChefEquipe() != null) {
                    String chefNom = (e.getChefEquipe().getFirstName() != null ? e.getChefEquipe().getFirstName() : "") + " "
                            + (e.getChefEquipe().getLastName() != null ? e.getChefEquipe().getLastName() : "");
                    dto.setChefEquipeNom(chefNom.trim());
                }
                return dto;
            }).collect(Collectors.toList()));
        }

        if (project.getAffectationsEmployes() != null) {
            response.setEmployees(project.getAffectationsEmployes().stream().map(affectation -> {
                var u = affectation.getUtilisateur();
                ProjetResponse.UserSimpleResponse dto = new ProjetResponse.UserSimpleResponse();
                dto.setId(u.getId());
                dto.setUsername(u.getUsername());
                dto.setFirstName(u.getFirstName());
                dto.setLastName(u.getLastName());
                dto.setEmail(u.getEmail());
                dto.setPoste(u.getNomPoste());
                return dto;
            }).collect(Collectors.toList()));
        }

        return response;
    }
}
