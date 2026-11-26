package workflow.example.demo.mapper;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import workflow.example.demo.model.dto.acteurNum1.AllUserResponse;
import workflow.example.demo.model.dto.acteurNum1.RegisterRequest;
import workflow.example.demo.model.dto.acteurNum1.RegisterResponse;
import workflow.example.demo.model.dto.acteurNum1.UserInformationForEquipe;
import workflow.example.demo.model.entity.Equipe;

import workflow.example.demo.model.entity.User;

@Component
public class UserMapper {

    //API "liste des users pour le ceo liste"
    public AllUserResponse toAllUserResponse(User user) {
        if (user == null) {
            return null;
        }
        AllUserResponse dto = new AllUserResponse();
        dto.setPoste(user.getNomPoste());
        dto.setUsername(user.getUsername());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setEmail(user.getEmail());
        dto.setDateNaissance(user.getDateNaissance());
        dto.setDate_embauche(user.getDateEmbauche());
        dto.setTelephone(user.getTelephone());
        dto.setAdresse(user.getAdresse());
        dto.setDerniereConnexion(user.getDerniereConnexion());
        Equipe equipe = user.getEquipe();
        if (equipe != null) {
            dto.setNomEquipeDirigee(equipe.getNomEquipe());
        }
        return dto;
    }

    public List<AllUserResponse> toAllUserResponseList(List<User> users) {
        return users.stream().map(this::toAllUserResponse).collect(Collectors.toList());
    }

    //API "ajout équipe"
    public UserInformationForEquipe toUserInformationForEquipe(User user) {
        UserInformationForEquipe dto = new UserInformationForEquipe();
        dto.setId(user.getId());
        dto.setPoste(user.getNomPoste());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        if (user.getEquipeDirigee() != null) {
            dto.setNomEquipeDirigee(user.getEquipeDirigee().getNomEquipe());
        }
        return dto;
    }

    public List<UserInformationForEquipe> toUserInformationList(List<User> users) {
        if (users == null) {
            return List.of();
        }
        return users.stream()
                .map(this::toUserInformationForEquipe)
                .toList();
    }

    // --- API "register"

    public User mapToEntity(RegisterRequest request) {
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setDateNaissance(request.getDateNaissance());
        return user;
    }

    public RegisterResponse toRegisterResponse(User user) {
        RegisterResponse response = new RegisterResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setEmail(user.getEmail());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setRole(user.getRole());
        response.setDateNaissance(user.getDateNaissance());
        return response;
    }
}
