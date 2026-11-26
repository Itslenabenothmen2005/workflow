package workflow.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;



import workflow.example.demo.model.entity.Role;
import workflow.example.demo.model.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {
    User findByUsername(String username);
    User findByEmail(String email);
    User findByEmailIgnoreCase(String email);


    List<User> findByEntrepriseIdAndRole(Long entrepriseId, Role role);
    List<User> findByEntrepriseIdAndEquipeIsNull(Long entrepriseId);

    List<User> findByRole(Role role);

    // Liste des utilisateurs filtrée par entreprise
    List<User> findByEntrepriseId(Long entrepriseId);
    List<User> findByEntrepriseIdAndEquipeId(Long entrepriseId, Long equipeId);

    List<User> findByEntrepriseIdAndEquipeIdAndRoleIn(
            Long entrepriseId, Long equipeId, java.util.Collection<Role> roles);
}
