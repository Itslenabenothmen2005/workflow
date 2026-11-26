package workflow.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.RapportJournalier;

public interface RapportJournalierRepository extends JpaRepository<RapportJournalier,Long> {

    java.util.List<RapportJournalier> findByAuteurEntrepriseId(Long entrepriseId);

    java.util.List<RapportJournalier> findByAuteurId(Long auteurId);
}
