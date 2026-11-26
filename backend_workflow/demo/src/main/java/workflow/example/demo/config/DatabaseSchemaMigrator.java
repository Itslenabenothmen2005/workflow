package workflow.example.demo.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DatabaseSchemaMigrator implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSchemaMigrator.class);
    private final JdbcTemplate jdbcTemplate;

    public DatabaseSchemaMigrator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        log.info("Vérification et alignement du schéma des colonnes ENUM et contraintes...");
        safeExecute("ALTER TABLE demande_conge MODIFY COLUMN statut VARCHAR(50)");
        safeExecute("UPDATE demande_conge SET statut = 'VALIDE' WHERE statut = 'APPROUVE'");
        safeExecute("ALTER TABLE tache MODIFY COLUMN statut VARCHAR(50)");
        safeExecute("ALTER TABLE projet MODIFY COLUMN statut VARCHAR(50)");
        safeExecute("ALTER TABLE presence MODIFY COLUMN statut VARCHAR(50)");
        safeExecute("ALTER TABLE rapport_journalier MODIFY COLUMN statut_validation VARCHAR(50)");
        safeExecute("ALTER TABLE demande_conge MODIFY COLUMN type_conge VARCHAR(50)");
        safeExecute("ALTER TABLE tache MODIFY COLUMN priorite VARCHAR(50)");
        safeExecute("ALTER TABLE projet MODIFY COLUMN niveau_risque VARCHAR(50)");
        safeExecute("ALTER TABLE alerte MODIFY COLUMN niveau VARCHAR(50)");
        safeExecute("ALTER TABLE alerte MODIFY COLUMN type VARCHAR(50)");
        safeExecute("ALTER TABLE notification MODIFY COLUMN niveau_notification VARCHAR(50)");
        safeExecute("ALTER TABLE notification MODIFY COLUMN type_notification VARCHAR(50)");
        safeExecute("ALTER TABLE users MODIFY COLUMN role VARCHAR(50)");
        safeExecute("ALTER TABLE entreprise MODIFY COLUMN secteur_activitee VARCHAR(100)");
        safeExecute("ALTER TABLE conversation MODIFY COLUMN type_conversation VARCHAR(50)");
        safeExecute("ALTER TABLE conversation MODIFY COLUMN type VARCHAR(50)");
        safeExecute("ALTER TABLE evenement MODIFY COLUMN type_evenement VARCHAR(50)");
        safeExecute("ALTER TABLE users MODIFY COLUMN date_naissance DATE NULL");
        safeExecute("ALTER TABLE users MODIFY COLUMN derniere_connexion DATETIME(6) NULL");
        safeExecute("ALTER TABLE users MODIFY COLUMN adresse VARCHAR(255) NULL");
        safeExecute("ALTER TABLE users MODIFY COLUMN photo_profil VARCHAR(255) NULL");
        safeExecute("ALTER TABLE users MODIFY COLUMN telephone VARCHAR(255) NULL");
        safeExecute("ALTER TABLE users MODIFY COLUMN nom_poste VARCHAR(255) NULL");
        log.info("Alignement du schéma terminé avec succès.");
    }

    private void safeExecute(String sql) {
        try {
            jdbcTemplate.execute(sql);
        } catch (Exception ex) {
            log.debug("Schéma query facultative ou ignorée: {} ({})", sql, ex.getMessage());
        }
    }
}
