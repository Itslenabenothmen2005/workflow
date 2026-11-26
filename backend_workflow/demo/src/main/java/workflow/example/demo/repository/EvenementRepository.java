package workflow.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.Evenement;

public interface EvenementRepository extends JpaRepository<Evenement,Long> {

    java.util.List<Evenement> findByUtilisateurEntrepriseId(Long entrepriseId);
}
