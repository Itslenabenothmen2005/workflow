package workflow.example.demo.model.dto.acteurNum1;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserInformationForEquipe {
    private Long id;
    private String lastName;
    private String firstName;
    private String poste;
    private String nomEquipeDirigee;
}
