package workflow.example.demo.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "parametre_pomodoro")
@Data
@NoArgsConstructor
public class ParametrePomodoro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MethodePomodoro methode;

    @Column(name = "duree_travail")
    private int dureeTravail;

    @Column(name = "duree_pause")
    private int dureePause;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", nullable = false, unique = true)
    private User utilisateur;
}
