package workflow.example.demo.model.dto.acteurNum1;

import java.util.Date;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import workflow.example.demo.model.entity.SecteurActivitee;

@Data
public class RegisterRequest {

    @NotBlank(message = "Le mot de passe est obligatoire.")
    @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères.")
    private String password;

    @NotBlank(message = "Le nom d'utilisateur est obligatoire.")
    @Size(min = 3, max = 100, message = "Le nom d'utilisateur doit contenir entre 3 et 100 caractères.")
    private String username;

    @NotBlank(message = "L'adresse e-mail est obligatoire.")
    @Email(message = "L'adresse e-mail n'est pas valide.")
    private String email;

    @NotBlank(message = "Le prénom est obligatoire.")
    private String firstName;

    @NotBlank(message = "Le nom est obligatoire.")
    private String lastName;

    private String telephone;

    @NotNull(message = "Le mode d'inscription est obligatoire.")
    private ModeInscription modeInscription;

    private String nomEntreprise;

    private SecteurActivitee secteurActivitee;

    private Long entrepriseId;

    private TypeProfilInscription typeProfil;

    private Date dateNaissance;
}