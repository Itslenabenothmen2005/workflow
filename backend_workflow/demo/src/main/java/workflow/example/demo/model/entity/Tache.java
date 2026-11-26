package workflow.example.demo.model.entity;

import java.time.LocalDate;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.PrePersist;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tache")
@Data
@NoArgsConstructor
public class Tache {
     @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titre;

    @Column(length = 2000)
    private String description;

    @Column(name = "date_debut")
    private LocalDate dateDebut;

    @Column(name = "date_fin_prevue")
    private LocalDate dateFinPrevue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutTache statut;

    @Enumerated(EnumType.STRING)
    @Column(name = "priorite")
    private PrioriteTache priorite;

    @Column(name = "temps_estime")
    private int tempsEstime;

    @Column(name = "temps_passe")
    private int tempsPasse;



     @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "projet_id", nullable = false)
    private Project projet;


    @ManyToMany
    @JoinTable(
        name = "tache_utilisateur",
        joinColumns = @JoinColumn(name = "tache_id"),
        inverseJoinColumns = @JoinColumn(name = "utilisateur_id")
    )
    private java.util.List<User> assignes = new java.util.ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cree_par_id")
    private User creePar;

    //estimation du risque de retard
    @OneToOne(mappedBy = "tache", cascade = CascadeType.ALL)
    private RisqueRetard risqueRetard;

    @Column(name = "url_pull_request")
    private String urlPullRequest;

    @Transient
    public boolean isEnRetard() {
        return dateFinPrevue != null
                && dateFinPrevue.isBefore(LocalDate.now())
                && statut != StatutTache.FAIT;
    }

    @PrePersist
    void applyDefaults() {
        if (statut == null) {
            statut = StatutTache.A_FAIRE;
        }
        if (priorite == null) {
            priorite = PrioriteTache.MOYENNE;
        }
    }
}
