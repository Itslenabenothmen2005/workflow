package workflow.example.demo.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.Notification;
import workflow.example.demo.model.entity.TypeNotification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByDestinataireEntrepriseId(Long entrepriseId);

    List<Notification> findByDestinataireIdOrderByDateCreationDesc(Long destinataireId);

    boolean existsByDestinataireIdAndTypeAndTitreAndDateCreationBetween(
            Long destinataireId,
            TypeNotification type,
            String titre,
            LocalDateTime start,
            LocalDateTime end);
}
