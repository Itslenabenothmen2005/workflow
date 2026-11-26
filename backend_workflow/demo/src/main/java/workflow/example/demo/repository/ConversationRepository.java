package workflow.example.demo.repository;

import java.util.List;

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
               or c.entreprise.id = :entrepriseId
               or participant.entreprise.id = :entrepriseId
            """)
    List<Conversation> findAllByEntrepriseId(@Param("entrepriseId") Long entrepriseId);

    List<Conversation> findByEquipeId(Long equipeId);

    @Query("""
            select distinct c from Conversation c
            left join c.participants participant
            where participant.id = :userId
               or (:teamId is not null and c.equipe.id = :teamId)
            """)
    List<Conversation> findForUser(@Param("userId") Long userId, @Param("teamId") Long teamId);

    @Query("""
            select distinct c from Conversation c
            join c.participants p1
            join c.participants p2
            where c.type = workflow.example.demo.model.entity.TypeConversation.DIRECTE
              and p1.id = :userA
              and p2.id = :userB
            """)
    List<Conversation> findDirectBetween(@Param("userA") Long userA, @Param("userB") Long userB);
}
