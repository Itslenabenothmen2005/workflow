package workflow.example.demo.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "demande_conge")
@Data
@NoArgsConstructor
public class DemandeConge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    @Column(length = 1000)
    private String motif;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_conge")
    private TypeConge type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutConge statut;

    @Column(name = "commentaire_decision", length = 1000)
    private String commentaireDecision;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private User utilisateur;

    @Transient
    public long getDureeJours() {
        if (dateDebut == null || dateFin == null || dateFin.isBefore(dateDebut)) {
            return 0;
        }
        return java.time.temporal.ChronoUnit.DAYS.between(dateDebut, dateFin) + 1;
    }
}