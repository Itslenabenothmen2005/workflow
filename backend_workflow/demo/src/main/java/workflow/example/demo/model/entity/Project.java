package workflow.example.demo.model.entity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;


@Entity
@Table(name = "projet")
@NoArgsConstructor
@Data
public class Project {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titre;

    @Column(length = 2000)
    private String description;

    @Column(name = "date_debut")
    private LocalDate dateDebut;

    @Column(name = "date_fin")
    private LocalDate dateFin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutProjet statut;

    @Column(name = "est_archive")
    private boolean estArchive;

    @Column(name = "progression", nullable = false)
    private int progression;

    @Enumerated(EnumType.STRING)
    @Column(name = "niveau_risque")
    private NiveauRisqueProjet niveauRisque;

    @Column(name = "chef_projet_id")
    private Long chefProjetId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id")
    private Client client;

    @ManyToOne(fetch = jakarta.persistence.FetchType.LAZY)
    @JoinColumn(name = "entreprise_id")
    private Entreprise entreprise;


    @OneToMany(mappedBy = "projet", cascade = CascadeType.ALL)
    private List<AvisClient> avisClients = new ArrayList<>();


    @OneToOne(mappedBy = "projet", cascade = CascadeType.ALL)
    private Conversation conversation;

    @Column(name = "url_depot")
    private String urlDepot;  // ex: https://github.com/entreprise/projet-x






    @OneToMany(mappedBy = "projet", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProjectEquipe> affectationsEquipe = new ArrayList<>();

    @OneToMany(mappedBy = "projet", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProjetEmployee> affectationsEmployes = new ArrayList<>();

}
