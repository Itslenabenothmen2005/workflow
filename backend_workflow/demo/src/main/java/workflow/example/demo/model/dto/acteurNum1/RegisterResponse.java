package workflow.example.demo.model.dto.acteurNum1;

import workflow.example.demo.model.entity.Role;

import java.util.Date;

import lombok.Data;

@Data
public class RegisterResponse {
    private Long id;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private Role role;
    private Date dateNaissance;
}
