package workflow.example.demo.model.entity;

import java.time.LocalDate;
import java.time.LocalTime;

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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "presence", uniqueConstraints = @UniqueConstraint(
        name = "uk_presence_utilisateur_date",
        columnNames = {"utilisateur_id", "date_presence"}))
@Data
@NoArgsConstructor
public class Presence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private User utilisateur;

    @Column(name = "date_presence", nullable = false)
    private LocalDate date;

    @Column(name = "heure_arrivee")
    private LocalTime heureArrivee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutPresence statut;
}
