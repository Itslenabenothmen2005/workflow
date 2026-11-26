package workflow.example.demo.controller;

import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import workflow.example.demo.model.dto.acteurNum1.AllUserResponse;
import workflow.example.demo.model.dto.acteurNum1.AllUsersRequest;
import workflow.example.demo.service.UserService;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService){
        this.userService=userService;
    }


    @PostMapping("/allUsers")
    public Map<String, List<AllUserResponse>> getAllUsers(@RequestBody @Valid  AllUsersRequest allUsersRequest) {
        return userService.getAllUsers(allUsersRequest);
    }


    @GetMapping("/allUsersByEquipeAndEntreprise/{idEntreprise}/{idEquipe}")
    public List<AllUserResponse> getEmployesByEquipeAndEntreprise(@PathVariable Long idEntreprise, @PathVariable Long idEquipe) {
        return userService.getEmployesByEquipeAndEntreprise(idEntreprise, idEquipe);
    }


}
