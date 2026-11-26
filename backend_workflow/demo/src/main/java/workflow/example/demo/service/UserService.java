package workflow.example.demo.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import workflow.example.demo.mapper.UserMapper;
import workflow.example.demo.model.dto.acteurNum1.AllUserResponse;
import workflow.example.demo.model.dto.acteurNum1.AllUsersRequest;
import workflow.example.demo.model.entity.Equipe;
import workflow.example.demo.model.entity.User;
import workflow.example.demo.repository.UserRepository;

import org.springframework.stereotype.Service;

@Service
public class UserService {

private final UserRepository userRepository;
private final UserMapper userMapper;


    public UserService(UserRepository userRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;

    }



public Map<String, List<AllUserResponse>>getAllUsers(AllUsersRequest allUsersRequest) {
   List<User>users = userRepository.findByEntrepriseId(allUsersRequest.getEntreprise_id());
   return users.stream()
            .collect(Collectors.groupingBy(u -> u.getEquipe() != null ? u.getEquipe().getNomEquipe() : "Sans équipe"))
            .entrySet()
            .stream()
            .collect(Collectors.toMap(
                entry -> entry.getKey(),
                entry -> {
                    entry.getValue().sort(Comparator.comparing((User u) -> !isChef(u)));
                    return userMapper.toAllUserResponseList(entry.getValue());
                }
            ));
}

private boolean isChef(User user) {
    Equipe equipe = user.getEquipe();
    return equipe != null && equipe.getChefEquipe() != null
        && equipe.getChefEquipe().getId().equals(user.getId());
}


public List<AllUserResponse> getEmployesByEquipeAndEntreprise(Long idEntreprise, Long idEquipe) {
    return userRepository.findByEntrepriseIdAndEquipeId(idEntreprise, idEquipe)
            .stream()
            .map(userMapper::toAllUserResponse)
            .toList();
}


}
