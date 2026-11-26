package workflow.example.demo.model.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "statistique_mensuelle", uniqueConstraints = @UniqueConstraint(
        name = "uk_statistique_entreprise_mois", columnNames = {"entreprise_id", "mois"}))
@Data
@NoArgsConstructor
public class StatistiqueMensuelle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entreprise_id", nullable = false)
    private Entreprise entreprise;

    @Column(name = "mois", nullable = false)
    private LocalDate mois;

    @Column(nullable = false)
    private int total;

    @Column(nullable = false)
    private int termines;

    @Column(nullable = false)
    private int actifs;

    @Column(nullable = false)
    private int enRetard;

    @Column(nullable = false)
    private int productivite;
}
