package workflow.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.Activite;

public interface ActiviteRepository extends JpaRepository<Activite, Long> {
    List<Activite> findByEntrepriseIdOrderByDateCreationDesc(Long entrepriseId);
}
