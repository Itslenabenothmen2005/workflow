package workflow.example.demo.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "rapport_journalier")
@Data
@NoArgsConstructor
public class RapportJournalier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate date;

    @Column(length = 3000)
    private String contenu;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_validation", nullable = false)
    private StatutRapport statutValidation;

    @Column(name = "commentaire_chef", length = 1000)
    private String commentaireChef;

    @ElementCollection
    @CollectionTable(name = "rapport_taches_realisees", joinColumns = @JoinColumn(name = "rapport_id"))
    @Column(name = "tache_realisee", length = 1000, nullable = false)
    private List<String> tachesRealisees = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "rapport_problemes", joinColumns = @JoinColumn(name = "rapport_id"))
    @Column(name = "probleme", length = 1000, nullable = false)
    private List<String> problemes = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "projet_id")
    private Project projet;

    // Relation "redige" -> le travailleur auteur du rapport
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "auteur_id", nullable = false)
    private User auteur;
}