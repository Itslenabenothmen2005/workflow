package workflow.example.demo.model.dto.acteurNum1;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AllUsersRequest {
    @NotNull
    private Long entreprise_id;

    @NotNull
    private Long ceo_id;
}
