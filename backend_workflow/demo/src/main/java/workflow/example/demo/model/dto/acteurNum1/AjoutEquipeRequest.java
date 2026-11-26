package workflow.example.demo.model.dto.acteurNum1;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;



@Data
@NoArgsConstructor
public class AjoutEquipeRequest {

    @NotNull(message = "L'entreprise est obligatoire")
    private Long entrepriseId;


    @NotBlank
    @Size(min = 2, max = 100,message = "Le nom de l'équipe doit avoir entre 2 et 100 caractères")
    private String nomEquipe;

    @NotEmpty(message = "Les utilisateurs de l'équipe ne peuvent pas être vides")
    private List<Long> userIds;

    @NotBlank(message = "nouveau nom du poste est obligatoire")
    @Size(min = 2, max = 100, message = "Le nouveau nom du poste doit avoir entre 2 et 100 caractères")
    private String nouveauNomPoste;



    @NotNull(message = "il doit etre un chef")
    private Long chefEquipeId;



}
