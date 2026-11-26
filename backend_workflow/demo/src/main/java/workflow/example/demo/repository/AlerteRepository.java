package workflow.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.Alerte;

public interface AlerteRepository extends JpaRepository<Alerte, Long> {
    List<Alerte> findByEntrepriseId(Long entrepriseId);

    List<Alerte> findByEntrepriseIdAndArchiveeFalseOrderByDateCreationDesc(Long entrepriseId);

    boolean existsByEntrepriseIdAndProjetIdAndTypeAndTitre(
            Long entrepriseId, Long projetId, workflow.example.demo.model.entity.TypeAlerte type, String titre);
}
