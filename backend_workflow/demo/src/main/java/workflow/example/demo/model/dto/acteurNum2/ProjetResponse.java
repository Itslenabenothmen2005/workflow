package workflow.example.demo.model.dto.acteurNum2;

import java.time.LocalDate;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import workflow.example.demo.model.entity.StatutProjet;
import workflow.example.demo.model.entity.NiveauRisqueProjet;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProjetResponse {

    private Long id;
    private String titre;
    private String description;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private StatutProjet statut;
    private boolean estArchive;
    private Long chefProjetId;
    private Long clientId;
    private String clientNom;
    private int progression;
    private NiveauRisqueProjet niveauRisque;
    private String urlDepot;
    private List<AvisClientResponse> avisClients;
    private List<EquipeSimpleResponse> equipes;
    private List<UserSimpleResponse> employees;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AvisClientResponse {
        private Long id;
        private int note;
        private String commentaire;
        private LocalDate date;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EquipeSimpleResponse {
        private Long id;
        private String nomEquipe;
        private String description;
        private String couleur;
        private String chefEquipeNom;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserSimpleResponse {
        private Long id;
        private String username;
        private String firstName;
        private String lastName;
        private String email;
        private String poste;
    }
}
