package workflow.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.ProjetEmployee;

public interface ProjectEmployeeRepository extends JpaRepository<ProjetEmployee, Long> {

    java.util.List<ProjetEmployee> findByProjetEntrepriseId(Long entrepriseId);
}
