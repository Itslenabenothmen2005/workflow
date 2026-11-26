package workflow.example.demo.model.dto.acteurNum1;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AjoutProjetRequest {
    @NotNull(message = "Le nom du projet est obligatoire")
    @NotBlank
    private String nomProjet;
    @NotNull(message = "La description du projet est obligatoire")
    @NotBlank
    private String description;
    @NotNull(message = "La date de début du projet est obligatoire")
    private LocalDate date_debut;
    @NotNull(message = "La date de fin du projet est obligatoire")
    private LocalDate date_fin;
    @NotNull(message = "L'état d'archivage du projet est obligatoire")
    @NotBlank
    private String est_archive;
    @NotNull(message = "Le statut du projet est obligatoire")
    @NotBlank
    private String statut;
    @NotNull(message = "L'ID de l'employé assignant le projet est obligatoire")
    private Long assigneParId;


    private Long responsableId;
    private List<Long> equipeIds;
    private List<Long> employeesIds;

}
