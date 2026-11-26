package workflow.example.demo.model.entity;



import jakarta.persistence.Entity;


import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.NoArgsConstructor;

    @Entity
    @Table(name = "projet_equipe", uniqueConstraints = @UniqueConstraint(
            name = "uk_projet_equipe", columnNames = {"projet_id", "equipe_id"}))
    @Data
    @NoArgsConstructor
public class ProjectEquipe {

      @Id @GeneratedValue
    private Long id;

    @ManyToOne
    @JoinColumn(name = "projet_id", nullable = false)
    private Project projet;

    @ManyToOne
    @JoinColumn(name = "equipe_id", nullable = false)
    private Equipe equipe;



    @ManyToOne
    @JoinColumn(name = "assigne_par_id")
    private User assignePar;
}
