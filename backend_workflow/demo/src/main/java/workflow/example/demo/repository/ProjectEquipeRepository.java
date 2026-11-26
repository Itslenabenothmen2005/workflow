package workflow.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.ProjectEquipe;

public interface ProjectEquipeRepository extends JpaRepository<ProjectEquipe, Long> {

    java.util.List<ProjectEquipe> findByProjetEntrepriseId(Long entrepriseId);
}
