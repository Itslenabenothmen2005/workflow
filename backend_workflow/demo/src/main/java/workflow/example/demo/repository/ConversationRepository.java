package workflow.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import workflow.example.demo.model.entity.Conversation;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    @Query("""
            select distinct c from Conversation c
            left join c.participants participant
            where c.projet.entreprise.id = :entrepriseId
               or c.equipe.entreprise.id = :entrepriseId
               or participant.entreprise.id = :entrepriseId
            """)
    java.util.List<Conversation> findAllByEntrepriseId(@Param("entrepriseId") Long entrepriseId);

    java.util.List<Conversation> findByEquipeId(Long equipeId);
}
