package workflow.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import workflow.example.demo.model.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification,Long> {

    java.util.List<Notification> findByDestinataireEntrepriseId(Long entrepriseId);

    java.util.List<Notification> findByDestinataireIdOrderByDateCreationDesc(Long destinataireId);
}
