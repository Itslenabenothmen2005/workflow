package workflow.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.Message;

public interface MessageRepository extends JpaRepository<Message,Long>{

    java.util.List<Message> findByConversationIdAndConversationProjetEntrepriseId(
            Long conversationId, Long entrepriseId);

    java.util.List<Message> findByConversationIdOrderByDateEnvoiAsc(Long conversationId);
}
