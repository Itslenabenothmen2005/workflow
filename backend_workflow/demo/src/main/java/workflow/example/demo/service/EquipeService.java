package workflow.example.demo.service;

import java.util.List;

import org.springframework.stereotype.Service;

import jakarta.persistence.EntityNotFoundException;
import workflow.example.demo.mapper.EquipeMapper;
import workflow.example.demo.mapper.UserMapper;
import workflow.example.demo.model.dto.acteurNum1.AjoutEquipeRequest;
import workflow.example.demo.model.dto.acteurNum1.AjoutEquipeResponse;
import workflow.example.demo.model.dto.acteurNum1.AllUserResponse;
import workflow.example.demo.model.dto.acteurNum1.EquipeOverviewResponse;
import workflow.example.demo.model.dto.acteurNum1.EquipeResponse;
import workflow.example.demo.model.entity.Entreprise;
import workflow.example.demo.model.entity.Equipe;
import workflow.example.demo.model.entity.Role;
import workflow.example.demo.model.entity.User;
import workflow.example.demo.repository.EntrepriseRepository;
import workflow.example.demo.repository.EquipeRepository;
import workflow.example.demo.repository.UserRepository;

@Service
public class EquipeService {

    private final UserRepository userRepository;
    private final EquipeMapper equipeMapper;
    private final UserMapper userMapper;
    private final EquipeRepository equipeRepository;
    private final EntrepriseRepository entrepriseRepository;


    public EquipeService(UserRepository userRepository, EquipeMapper equipeMapper, UserMapper userMapper,
                          EquipeRepository equipeRepository, EntrepriseRepository entrepriseRepository) {
        this.userRepository = userRepository;
        this.equipeMapper = equipeMapper;
        this.userMapper = userMapper;
        this.equipeRepository = equipeRepository;
        this.entrepriseRepository = entrepriseRepository;
    }

    public Equipe addEquipe(AjoutEquipeRequest request) {
        Equipe equipe = new Equipe();
        equipeMapper.mapToEntity(request, equipe); // mapping

        if (request.getEntrepriseId() != null) {
            Entreprise entreprise = entrepriseRepository.findById(request.getEntrepriseId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Entreprise introuvable avec l'id: " + request.getEntrepriseId()));
            equipe.setEntreprise(entreprise);
        }

        if (request.getUserIds() != null) {
            List<User> users = userRepository.findAllById(request.getUserIds());
            if (users.size() != request.getUserIds().size()) {
                throw new EntityNotFoundException(
                        "Un ou plusieurs employés introuvables parmi les ids: " + request.getUserIds());
            }
            for (User user : users) {
                user.setEquipe(equipe);
            }
            equipe.setUsers(users);
        }

        if (request.getChefEquipeId() != null) {
            User chef = userRepository.findById(request.getChefEquipeId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Chef introuvable avec l'id: " + request.getChefEquipeId()));
            equipe.setChefEquipe(chef);
        }

        User chef = equipe.getChefEquipe();
        if (chef != null) {
            chef.setRole(Role.CHEF);
            chef.setEquipeDirigee(equipe);
            userRepository.save(chef);
        }
        if (request.getNouveauNomPoste() != null && chef != null) {
            chef.setNomPoste(request.getNouveauNomPoste());
            userRepository.save(chef);
        }

        return equipeRepository.save(equipe);
    }
    public List<EquipeResponse> getEquipeById(Long entrepriseId) {
    List<Equipe> equipes = entrepriseRepository.findById(entrepriseId)
            .map(Entreprise::getEquipes)
            .orElseThrow(() -> new EntityNotFoundException(
                    "Aucune équipe trouvée pour l'entreprise avec l'id: " + entrepriseId));

    return equipeMapper.toEquipeResponseList(equipes);
}

    public List<AllUserResponse> getEmploeesWithoutEquipeById(Long entrepriseId) {
        return userRepository.findByEntrepriseIdAndEquipeIsNull(entrepriseId)
                .stream()
                .map(userMapper::toAllUserResponse)
                .toList();
    }

    public EquipeOverviewResponse getEquipeOverview(Long entrepriseId) {
    List<EquipeResponse> equipes = getEquipeById(entrepriseId);
    List<AllUserResponse> employeesSansEquipe = getEmploeesWithoutEquipeById(entrepriseId);

    EquipeOverviewResponse response = new EquipeOverviewResponse();
    response.setEquipes(equipes);
    response.setEmployeesSansEquipe(employeesSansEquipe);
    return response;
}


    public AjoutEquipeResponse getInformationForNewEquipe(Long entrepriseId) {
        List<User> employeesForEquipe = userRepository.findByEntrepriseIdAndEquipeIsNull(entrepriseId);
        List<User> chefForEquipe = userRepository.findByEntrepriseIdAndRole(entrepriseId, Role.CHEF);

        AjoutEquipeResponse response = new AjoutEquipeResponse();
        response.setMembresEquipe(userMapper.toUserInformationList(employeesForEquipe));
        response.setChefEquipe(userMapper.toUserInformationList(chefForEquipe));
        return response;
    }




}
