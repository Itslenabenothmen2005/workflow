package workflow.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.Entreprise;

public interface EntrepriseRepository extends JpaRepository<Entreprise, Long> {

    java.util.Optional<Entreprise> findFirstByNom(String nom);
}
