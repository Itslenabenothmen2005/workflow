package workflow.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.Client;

public interface ClientRepository extends JpaRepository<Client, Long> {
    List<Client> findByEntrepriseId(Long entrepriseId);
}
