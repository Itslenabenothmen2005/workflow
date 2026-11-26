package workflow.example.demo.model.entity;

import java.time.LocalDateTime;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="nom_poste")
    private String nomPoste;

    @Column(unique = true)
    private String username;

    @Column
    private String firstName;

     @Column
    private String lastName;

    @Column(unique = true)
    private String email;

    @Column(name = "password")
    @JsonIgnore
    private String password;

    @Column(name = "photo_profil")
    private String photoProfil;

    @Column
    private Date dateNaissance;

    @Column
    private Date dateEmbauche;

    @Column
    private String telephone;

    @Column
    private String adresse;

    @Column
    private LocalDateTime derniereConnexion;

    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean actif = true;

    @Enumerated(EnumType.STRING)
    @Column
    private Role role;

    @ManyToOne
    @JoinColumn(name="equipe_id")
    @JsonIgnore
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private Equipe equipe;

    @ManyToOne(fetch =FetchType.LAZY)
    @JoinColumn(name="entreprise_id")
    @JsonIgnore
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private Entreprise entreprise;

    @OneToOne(mappedBy = "chefEquipe")
    @JsonIgnore
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private Equipe equipeDirigee;

}
