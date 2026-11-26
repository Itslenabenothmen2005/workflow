package workflow.example.demo.service;

import org.springframework.stereotype.Service;

import workflow.example.demo.exception.ApiException;
import workflow.example.demo.mapper.AvisClientMapper;
import workflow.example.demo.mapper.ProjetEmployeeMapper;
import workflow.example.demo.mapper.ProjetEquipeMapper;
import workflow.example.demo.mapper.ProjetMapper;
import workflow.example.demo.mapper.ProjetResponseMapper;
import workflow.example.demo.model.dto.acteurNum1.AjoutProjetRequest;
import workflow.example.demo.model.dto.acteurNum2.ProjetResponse;
import workflow.example.demo.model.dto.acteurNum2.UpdateProjectRequest;

import workflow.example.demo.model.entity.AvisClient;
import workflow.example.demo.model.entity.Equipe;
import workflow.example.demo.model.entity.Project;
import workflow.example.demo.model.entity.ProjectEquipe;
import workflow.example.demo.model.entity.ProjetEmployee;
import workflow.example.demo.model.entity.StatutProjet;
import workflow.example.demo.model.entity.User;
import workflow.example.demo.repository.AvisClientRepository;
import workflow.example.demo.repository.EquipeRepository;
import workflow.example.demo.repository.ProjectEmployeeRepository;
import workflow.example.demo.repository.ProjectEquipeRepository;
import workflow.example.demo.repository.ProjectRepository;
import workflow.example.demo.repository.UserRepository;

@Service
public class ProjectService {

    private final ProjetMapper projetMapper;
    private final ProjetEquipeMapper projetEquipeMapper;
    private final ProjetEmployeeMapper projetEmployeeMapper;
    private final AvisClientMapper avisClientMapper;
    private final ProjetResponseMapper projetResponseMapper;
    private final EquipeRepository equipeRepository;
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final ProjectEquipeRepository projectEquipeRepository;
    private final ProjectEmployeeRepository projectEmployeeRepository;
    private final AvisClientRepository avisClientRepository;

    public ProjectService(ProjetMapper projetMapper, ProjetEquipeMapper projetEquipeMapper,
                           ProjetEmployeeMapper projetEmployeeMapper, AvisClientMapper avisClientMapper,
                           ProjetResponseMapper projetResponseMapper,
                           EquipeRepository equipeRepository, UserRepository userRepository,
                           ProjectRepository projectRepository, ProjectEquipeRepository projectEquipeRepository,
                           ProjectEmployeeRepository projectEmployeeRepository,
                           AvisClientRepository avisClientRepository) {
        this.projetMapper = projetMapper;
        this.projetEquipeMapper = projetEquipeMapper;
        this.projetEmployeeMapper = projetEmployeeMapper;
        this.avisClientMapper = avisClientMapper;
        this.projetResponseMapper = projetResponseMapper;
        this.equipeRepository = equipeRepository;
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.projectEquipeRepository = projectEquipeRepository;
        this.projectEmployeeRepository = projectEmployeeRepository;
        this.avisClientRepository = avisClientRepository;
    }

    public ProjetResponse addProjet(AjoutProjetRequest request) {
        Project projet = projetMapper.mapToEntity(request); // mapping brut
        Project savedProjet = projectRepository.save(projet); // FK requise pour les liaisons

        if (request.getEquipeIds() != null) {
            request.getEquipeIds().forEach(equipeId -> {
                Equipe equipe = equipeRepository.findById(equipeId)
                        .orElseThrow(() -> ApiException.notFound("Équipe introuvable."));
                User assignePar = userRepository.findById(request.getAssigneParId())
                        .orElseThrow(() -> ApiException.notFound("Utilisateur assignant introuvable."));

                ProjectEquipe projectEquipe = projetEquipeMapper.mapToEntity(savedProjet, equipe, assignePar);
                projectEquipeRepository.save(projectEquipe);
                savedProjet.getAffectationsEquipe().add(projectEquipe);
            });
        }

        if (request.getEmployeesIds() != null) {
            request.getEmployeesIds().forEach(userId -> {
                User utilisateur = userRepository.findById(userId)
                        .orElseThrow(() -> ApiException.notFound("Utilisateur à affecter introuvable."));
                User assignePar = userRepository.findById(request.getAssigneParId())
                        .orElseThrow(() -> ApiException.notFound("Utilisateur assignant introuvable."));

                ProjetEmployee projectEmployee = projetEmployeeMapper.mapToEntity(savedProjet, utilisateur, assignePar);
                projectEmployeeRepository.save(projectEmployee);
                savedProjet.getAffectationsEmployes().add(projectEmployee);
            });
        }

        return projetResponseMapper.mapToResponse(savedProjet);
    }


    // Mapping pour l'API "update projet"
    public ProjetResponse updateProjet(Long projetId, UpdateProjectRequest request) {
        Project projet = projectRepository.findById(projetId)
                .orElseThrow(() -> ApiException.notFound("Projet introuvable."));

        projetMapper.updateEntityFromRequest(projet, request);
        AvisClient avisClient = avisClientMapper.mapToEntity(request, projet);
        if (avisClient != null) {
            avisClientRepository.save(avisClient);
        }

        Project updatedProject = projectRepository.save(projet);
        return projetResponseMapper.mapToResponse(updatedProject);
    }

    public StatutProjet[] getListeStatuts() {
        return StatutProjet.values();
    }

    public ProjetResponse changeStatutProjet(Long projetId, StatutProjet nouveauStatut) {
        Project projet = projectRepository.findById(projetId)
                .orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        projet.setStatut(nouveauStatut);
        Project savedProject = projectRepository.save(projet);
        return projetResponseMapper.mapToResponse(savedProject);
    }
}
