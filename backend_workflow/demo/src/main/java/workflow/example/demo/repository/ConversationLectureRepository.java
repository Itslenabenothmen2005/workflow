package workflow.example.demo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.ConversationLecture;

public interface ConversationLectureRepository extends JpaRepository<ConversationLecture, Long> {

    Optional<ConversationLecture> findByConversationIdAndUtilisateurId(Long conversationId, Long utilisateurId);

    List<ConversationLecture> findByUtilisateurId(Long utilisateurId);
}
