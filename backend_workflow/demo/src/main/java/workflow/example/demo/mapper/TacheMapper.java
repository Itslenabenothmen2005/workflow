package workflow.example.demo.mapper;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import workflow.example.demo.model.dto.acteurNum2.AjoutTacheRequest;
import workflow.example.demo.model.dto.acteurNum2.ProjetResponse;
import workflow.example.demo.model.dto.acteurNum2.TacheResponse;
import workflow.example.demo.model.entity.Project;
import workflow.example.demo.model.entity.StatutTache;
import workflow.example.demo.model.entity.Tache;
import workflow.example.demo.model.entity.User;

@Component
public class TacheMapper {

    public Tache mapToEntity(AjoutTacheRequest request, Project projet, List<User> assignes) {
        Tache tache = new Tache();
        tache.setTitre(request.getTitre());
        tache.setDescription(request.getDescription());
        tache.setDateDebut(request.getDateDebut());
        tache.setDateFinPrevue(request.getDateFinPrevue());
        tache.setTempsEstime(request.getTempsEstime());
        tache.setTempsPasse(0);
        tache.setStatut(StatutTache.A_FAIRE);
        tache.setPriorite(request.getPriorite());
        tache.setProjet(projet);
        if (assignes != null) {
            tache.setAssignes(assignes);
        }
        return tache;
    }

    public TacheResponse mapToResponse(Tache tache) {
        if (tache == null) {
            return null;
        }

        TacheResponse response = new TacheResponse();
        response.setId(tache.getId());
        response.setTitre(tache.getTitre());
        response.setDescription(tache.getDescription());
        response.setDateDebut(tache.getDateDebut());
        response.setDateFinPrevue(tache.getDateFinPrevue());
        response.setStatut(tache.getStatut());
        response.setPriorite(tache.getPriorite());
        response.setEnRetard(tache.isEnRetard());
        response.setOwner(tache.getCreePar() == null
                ? null
                : (tache.getCreePar().getFirstName() + " " + tache.getCreePar().getLastName()).trim());
        response.setTempsEstime(tache.getTempsEstime());
        response.setTempsPasse(tache.getTempsPasse());

        if (tache.getProjet() != null) {
            response.setProjetId(tache.getProjet().getId());
            response.setProjetTitre(tache.getProjet().getTitre());
        }

        if (tache.getAssignes() != null) {
            response.setAssignes(tache.getAssignes().stream().map(u -> {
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
