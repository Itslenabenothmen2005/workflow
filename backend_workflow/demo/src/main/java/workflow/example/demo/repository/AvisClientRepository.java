package workflow.example.demo.repository;
import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.AvisClient;

public interface AvisClientRepository extends JpaRepository<AvisClient, Long> {

    java.util.List<AvisClient> findByProjetEntrepriseId(Long entrepriseId);
}
