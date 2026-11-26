package workflow.example.demo.model.dto.acteurNum2;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateProjectRequest {
    private String statut;
    private Boolean estArchive;

    private Integer note;
    private String commentaire;
    private LocalDate dateAvis;
}
