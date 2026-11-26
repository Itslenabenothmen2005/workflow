package workflow.example.demo.model.dto.acteurNum2;

import java.time.LocalDate;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import workflow.example.demo.model.entity.StatutTache;
import workflow.example.demo.model.entity.PrioriteTache;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TacheResponse {

    private Long id;
    private String titre;
    private String description;
    private LocalDate dateDebut;
    private LocalDate dateFinPrevue;
    private StatutTache statut;
    private PrioriteTache priorite;
    private boolean enRetard;
    private String owner;
    private int tempsEstime;
    private int tempsPasse;
    private Long projetId;
    private String projetTitre;
    private List<ProjetResponse.UserSimpleResponse> assignes;
}
