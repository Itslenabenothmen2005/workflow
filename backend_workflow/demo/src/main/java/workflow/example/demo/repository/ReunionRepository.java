package workflow.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import workflow.example.demo.model.entity.Reunion;

public interface ReunionRepository extends JpaRepository<Reunion, Long> {

    @Query("""
            select distinct r from Reunion r
            left join r.participants participant
            where r.organisateur.entreprise.id = :entrepriseId
               or participant.entreprise.id = :entrepriseId
            """)
    List<Reunion> findAllByEntrepriseId(@Param("entrepriseId") Long entrepriseId);

    @Query("""
            select distinct r from Reunion r
            join r.participants participant
            where participant.id = :userId
            """)
    List<Reunion> findByParticipantId(@Param("userId") Long userId);

    @Query("""
            select distinct r from Reunion r
            where r.organisateur.equipe.id = :equipeId
            """)
    List<Reunion> findByTeamId(@Param("equipeId") Long equipeId);
}
