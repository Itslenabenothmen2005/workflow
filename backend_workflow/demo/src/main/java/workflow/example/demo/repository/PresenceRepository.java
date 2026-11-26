package workflow.example.demo.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.Presence;

public interface PresenceRepository extends JpaRepository<Presence, Long> {
    List<Presence> findByUtilisateurEntrepriseId(Long entrepriseId);

    List<Presence> findByUtilisateurEntrepriseIdAndDate(Long entrepriseId, LocalDate date);

    Optional<Presence> findByUtilisateurIdAndDate(Long utilisateurId, LocalDate date);

    List<Presence> findByUtilisateurIdOrderByDateDesc(Long utilisateurId);
}
