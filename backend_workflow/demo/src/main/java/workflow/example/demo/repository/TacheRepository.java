package workflow.example.demo.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.Tache;

public interface TacheRepository extends JpaRepository<Tache, Long> {
    List<Tache> findByProjetId(Long projetId);
    List<Tache> findByAssignesId(Long userId);
    List<Tache> findByProjetEntrepriseId(Long entrepriseId);

    List<Tache> findByAssignesIdAndProjetEntrepriseId(Long userId, Long entrepriseId);
}
