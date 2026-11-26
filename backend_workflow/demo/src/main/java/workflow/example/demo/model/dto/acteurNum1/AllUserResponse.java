package workflow.example.demo.model.dto.acteurNum1;

import java.time.LocalDateTime;
import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AllUserResponse {

    private String username;
    private String lastName;
    private String firstName;
    private String email;
    private String poste;
    private String nomEquipeDirigee;
    private String telephone;
    private String adresse;
    private Date dateNaissance;
    private Date date_embauche;
    private LocalDateTime derniereConnexion;

}
