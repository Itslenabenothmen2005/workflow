package workflow.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.DemandeConge;

public interface DemandeCongeRepository extends JpaRepository<DemandeConge, Long> {

    java.util.List<DemandeConge> findByUtilisateurEntrepriseId(Long entrepriseId);

    java.util.List<DemandeConge> findByUtilisateurId(Long utilisateurId);
}
