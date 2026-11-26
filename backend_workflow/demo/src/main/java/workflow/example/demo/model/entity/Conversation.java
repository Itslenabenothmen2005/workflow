package workflow.example.demo.model.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "conversation")
@Data
@NoArgsConstructor
public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeConversation type;

    @Column
    private String titre;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entreprise_id")
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private Entreprise entreprise;

    @Column(name = "derniere_activite")
    private LocalDateTime derniereActivite;

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "projet_id", unique = true)
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private Project projet;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipe_id", unique = true)
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private Equipe equipe;

    @OneToMany(mappedBy = "conversation", cascade = CascadeType.ALL)
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private List<Message> messages = new ArrayList<>();

    @ManyToMany
    @JoinTable(
            name = "conversation_participant",
            joinColumns = @JoinColumn(name = "conversation_id"),
            inverseJoinColumns = @JoinColumn(name = "utilisateur_id"))
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private List<User> participants = new ArrayList<>();
}
