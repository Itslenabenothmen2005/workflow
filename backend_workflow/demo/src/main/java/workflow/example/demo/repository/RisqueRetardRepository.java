package workflow.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.RisqueRetard;

public interface RisqueRetardRepository extends JpaRepository <RisqueRetard,Long> {

    java.util.List<RisqueRetard> findByTacheProjetEntrepriseId(Long entrepriseId);
}
