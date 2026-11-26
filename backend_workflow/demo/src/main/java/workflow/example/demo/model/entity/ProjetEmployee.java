package workflow.example.demo.model.entity;

import java.time.LocalDate;


import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;


@Entity
@Table(name = "projet_travailleur")
@Data
@NoArgsConstructor
public class ProjetEmployee {

    @Id @GeneratedValue
    private Long id;

    @ManyToOne
    @JoinColumn(name = "projet_id")
    private Project projet;

    private LocalDate dateAssignation;

    @ManyToOne
    @JoinColumn(name = "assigne_par_id")
    private User assignePar;

    @ManyToOne
    @JoinColumn(name = "utilisateur_id")
    private User utilisateur;
}
