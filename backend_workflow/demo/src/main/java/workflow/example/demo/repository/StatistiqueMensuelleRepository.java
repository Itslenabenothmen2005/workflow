package workflow.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.StatistiqueMensuelle;

public interface StatistiqueMensuelleRepository extends JpaRepository<StatistiqueMensuelle, Long> {
    List<StatistiqueMensuelle> findByEntrepriseIdOrderByMoisAsc(Long entrepriseId);
}
