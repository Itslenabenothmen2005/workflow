package workflow.example.demo.model.dto.acteurNum2;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import workflow.example.demo.model.entity.PrioriteTache;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AjoutTacheRequest {

    @NotNull(message = "Le titre de la tâche est obligatoire")
    @NotBlank
    private String titre;

    private String description;

    private LocalDate dateDebut;

    private LocalDate dateFinPrevue;

    private int tempsEstime;

    private PrioriteTache priorite;

    @NotNull(message = "L'ID du projet est obligatoire")
    private Long projetId;

    @NotNull(message = "Au moins un employé doit être assigné")
    private List<Long> assigneAIds;
}
