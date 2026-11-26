package workflow.example.demo.model.entity;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Entity
@Table(name = "equipe")
@Data
@NoArgsConstructor
@AllArgsConstructor

public class Equipe {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nom_equipe")
    private String nomEquipe;

    @Column
    private String description;

    @Column(length = 7)
    private String couleur;

    @JsonIgnore
    @OneToMany(mappedBy = "equipe", cascade = CascadeType.ALL)
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private List<User> users;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "entreprise_id", nullable = false)
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private Entreprise entreprise;

    @OneToOne
    @JoinColumn(name = "chef_equipe_id")
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private User chefEquipe;

    @JsonIgnore
    @OneToMany(mappedBy = "equipe")
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private List<ProjectEquipe> affectationsProjets;

    @JsonIgnore
    @OneToOne(mappedBy = "equipe", cascade = CascadeType.ALL)
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private Conversation conversationEquipe;


    public Entreprise getEntreprise() {
        return entreprise;
    }
    public void setEntreprise(Entreprise entreprise) {
        this.entreprise = entreprise;
    }
}
