package workflow.example.demo.model.dto.acteurNum1;

import lombok.Data;

@Data
public class EquipeResponse {
    private Long id;
    private String nomEquipe;
    private String description;
    private Long chefEquipeId;
    private String chefEquipeNom;
    private int nombreMembres;
}
