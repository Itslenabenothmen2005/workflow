package workflow.example.demo.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "risque_retard")
@Data
@NoArgsConstructor
public class RisqueRetard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pourcentage_risque", nullable = false)
    private double pourcentageRisque;

    @Column(name = "temps_moyen_historique")
    private int tempsMoyenHistorique;

    @Column(name = "date_calcul")
    private LocalDateTime dateCalcul;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tache_id", nullable = false, unique = true)
    private Tache tache;
}