package workflow.example.demo.model.entity;

import java.time.LocalDate;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;


@Entity
@Table(name = "entreprise")
@NoArgsConstructor
@Data
public class Entreprise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(name = "date_creation")
    private LocalDate dateCreation;

    @OneToMany(mappedBy="entreprise")
    private List<Equipe> equipes;

    @OneToMany(mappedBy="entreprise", cascade = CascadeType.ALL)
    private List<User> users;

     @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SecteurActivitee secteurActivitee;





}
