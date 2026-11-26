package workflow.example.demo.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.Equipe;

public interface EquipeRepository extends JpaRepository<Equipe,Long> {

    java.util.List<Equipe> findByEntrepriseId(Long entrepriseId);

}
