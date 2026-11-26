package workflow.example.demo.mapper;


import java.util.List;

import org.springframework.stereotype.Component;

import workflow.example.demo.model.dto.acteurNum1.AjoutEquipeRequest;
import workflow.example.demo.model.dto.acteurNum1.EquipeResponse;
import workflow.example.demo.model.entity.Equipe;
import workflow.example.demo.model.entity.User;

@Component
public class EquipeMapper {

    // Mapping pour l'API "ajout équipe"

    public void mapToEntity(AjoutEquipeRequest request, Equipe equipe) {
        equipe.setNomEquipe(request.getNomEquipe());
    }


    public EquipeResponse toEquipeResponse(Equipe equipe) {
        EquipeResponse dto = new EquipeResponse();
        dto.setId(equipe.getId());
        dto.setNomEquipe(equipe.getNomEquipe());
        dto.setDescription(equipe.getDescription());

        User chef = equipe.getChefEquipe();
        if (chef != null) {
            dto.setChefEquipeId(chef.getId());
            dto.setChefEquipeNom(chef.getFirstName() + " " + chef.getLastName());
        }

        dto.setNombreMembres(equipe.getUsers() != null ? equipe.getUsers().size() : 0);
        return dto;
    }

    public List<EquipeResponse> toEquipeResponseList(List<Equipe> equipes) {
        return equipes.stream()
                .map(this::toEquipeResponse)
                .toList();
    }
}
