package workflow.example.demo.model.dto.acteurNum1;




import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class AjoutEquipeResponse {

    private List<UserInformationForEquipe> membresEquipe;
    private List<UserInformationForEquipe> chefEquipe;



}
