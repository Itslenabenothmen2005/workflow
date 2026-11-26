package workflow.example.demo.model.dto.acteurNum1;

import java.util.List;

import lombok.Data;

@Data
public class EquipeOverviewResponse {
    private List<EquipeResponse> equipes;
    private List<AllUserResponse> employeesSansEquipe;
}