package workflow.example.demo.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification")
@Data
@NoArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 1000, nullable = false)
    private String contenu;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_notification")
    private TypeNotification type;

    @Enumerated(EnumType.STRING)
    @Column(name = "niveau_notification")
    private NiveauNotification niveau;

    @Column
    private String titre;

    @Column(name = "est_lue")
    private boolean estLue;

    @Column(name = "date_creation")
    private LocalDateTime dateCreation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destinataire_id", nullable = false)
    private User destinataire;
}