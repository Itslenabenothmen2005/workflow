package workflow.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.Project;

public interface ProjectRepository extends JpaRepository<Project,Long>{

    java.util.List<Project> findByEntrepriseId(Long entrepriseId);

    @org.springframework.data.jpa.repository.Query("""
            select distinct p from Project p
            join p.affectationsEquipe affectation
            where p.entreprise.id = :entrepriseId
              and affectation.equipe.id = :equipeId
            """)
    java.util.List<Project> findByEntrepriseAndEquipe(
            @org.springframework.data.repository.query.Param("entrepriseId") Long entrepriseId,
            @org.springframework.data.repository.query.Param("equipeId") Long equipeId);
}
