package workflow.example.demo.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import workflow.example.demo.exception.ApiException;
import workflow.example.demo.mapper.TacheMapper;
import workflow.example.demo.model.dto.acteurNum2.AjoutTacheRequest;
import workflow.example.demo.model.dto.acteurNum2.TacheResponse;
import workflow.example.demo.model.entity.Project;
import workflow.example.demo.model.entity.Tache;
import workflow.example.demo.model.entity.User;
import workflow.example.demo.repository.ProjectRepository;
import workflow.example.demo.repository.TacheRepository;
import workflow.example.demo.repository.UserRepository;

@Service
public class TacheService {

    private final TacheRepository tacheRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TacheMapper tacheMapper;

    public TacheService(TacheRepository tacheRepository, ProjectRepository projectRepository,
                        UserRepository userRepository, TacheMapper tacheMapper) {
        this.tacheRepository = tacheRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.tacheMapper = tacheMapper;
    }

    public TacheResponse creerEtAssignerTache(AjoutTacheRequest request) {
        Project projet = projectRepository.findById(request.getProjetId())
                .orElseThrow(() -> ApiException.notFound("Projet introuvable."));

        List<User> assignes = request.getAssigneAIds().stream()
                .map(userId -> userRepository.findById(userId)
                        .orElseThrow(() -> ApiException.notFound("Employé à affecter introuvable.")))
                .collect(Collectors.toList());

        Tache tache = tacheMapper.mapToEntity(request, projet, assignes);
        Tache savedTache = tacheRepository.save(tache);

        return tacheMapper.mapToResponse(savedTache);
    }

    public List<TacheResponse> getTachesParProjet(Long projetId) {
        List<Tache> taches = tacheRepository.findByProjetId(projetId);
        return taches.stream().map(tacheMapper::mapToResponse).collect(Collectors.toList());
    }

    public List<TacheResponse> getTachesParEmploye(Long employeId) {
        List<Tache> taches = tacheRepository.findByAssignesId(employeId);
        return taches.stream().map(tacheMapper::mapToResponse).collect(Collectors.toList());
    }
}
