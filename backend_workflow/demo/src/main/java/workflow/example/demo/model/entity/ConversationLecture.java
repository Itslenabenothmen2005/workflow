package workflow.example.demo.model.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Entity
@Table(
        name = "conversation_lecture",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_conversation_lecture_conv_user",
                columnNames = {"conversation_id", "utilisateur_id"}))
@Data
@NoArgsConstructor
public class ConversationLecture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", nullable = false)
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private Conversation conversation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private User utilisateur;

    @Column(name = "dernier_lecture", nullable = false)
    private LocalDateTime dernierLecture;
}
