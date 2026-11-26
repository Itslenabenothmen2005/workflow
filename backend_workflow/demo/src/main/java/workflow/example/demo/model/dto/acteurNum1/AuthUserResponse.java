package workflow.example.demo.model.dto.acteurNum1;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import workflow.example.demo.model.entity.Role;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthUserResponse {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private Role role;
    private Long entrepriseId;
    private Long equipeId;
}
