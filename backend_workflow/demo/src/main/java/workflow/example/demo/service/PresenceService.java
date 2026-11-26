package workflow.example.demo.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import workflow.example.demo.model.dto.api.ApiDtos.NotificationResponse;
import workflow.example.demo.model.dto.api.ApiDtos.PresenceResponse;
import workflow.example.demo.model.entity.*;
import workflow.example.demo.repository.DemandeCongeRepository;
import workflow.example.demo.repository.EquipeRepository;
import workflow.example.demo.repository.NotificationRepository;
import workflow.example.demo.repository.PresenceRepository;
import workflow.example.demo.repository.UserRepository;
import workflow.example.demo.websocket.ChatWebSocketRegistry;

/**
 * Service métier centralisé pour le pointage et l'évaluation des retards/absences.
 * Règles :
 * - Arrivée <= lateThreshold (08:30) : PRESENT ("Présent")
 * - Arrivée > 08:30 et <= absentThreshold (09:30) : RETARD ("En retard")
 * - Arrivée > 09:30 ou aucun pointage après 09:30 : ABSENT ("Absent")
 * - Si un employé ne pointe pas après 08:30, une notification "en retard" mentionnant
 *   son nom est envoyée à son chef d'équipe (une fois par jour).
 */
@Service
public class PresenceService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final PresenceRepository presences;
    private final UserRepository users;
    private final EquipeRepository teams;
    private final DemandeCongeRepository leaves;
    private final NotificationRepository notifications;
    private final ChatWebSocketRegistry wsRegistry;

    @Value("${app.work.late-threshold:08:30}")
    private String lateThreshold;

    @Value("${app.work.absent-threshold:09:30}")
    private String absentThreshold;

    public PresenceService(
            PresenceRepository presences,
            UserRepository users,
            EquipeRepository teams,
            DemandeCongeRepository leaves,
            NotificationRepository notifications,
            ChatWebSocketRegistry wsRegistry) {
        this.presences = presences;
        this.users = users;
        this.teams = teams;
        this.leaves = leaves;
        this.notifications = notifications;
        this.wsRegistry = wsRegistry;
    }

    public LocalTime getLateLimit() {
        return LocalTime.parse(lateThreshold);
    }

    public LocalTime getAbsentLimit() {
        return LocalTime.parse(absentThreshold);
    }

    public StatutPresence resolveStatusForArrival(LocalTime arrivalTime) {
        LocalTime lateLimit = getLateLimit();
        LocalTime absentLimit = getAbsentLimit();
        if (arrivalTime == null || arrivalTime.isAfter(absentLimit)) {
            return StatutPresence.ABSENT;
        }
        if (arrivalTime.isAfter(lateLimit)) {
            return StatutPresence.RETARD;
        }
        return StatutPresence.PRESENT;
    }

    public String resolveMemberDisplayStatus(
            User member,
            LocalTime now,
            Optional<Presence> presenceOpt,
            boolean onValidatedLeave) {
        if (!member.isActif()) {
            return "Inactif";
        }
        if (member.getRole() == Role.CHEF) {
            return "Chef d'équipe";
        }
        if (member.getRole() == Role.CEO) {
            return "Actif";
        }
        if (onValidatedLeave) {
            return "En congé";
        }
        if (presenceOpt.isPresent()) {
            return switch (presenceOpt.get().getStatut()) {
                case PRESENT -> "Présent";
                case RETARD -> "En retard";
                case ABSENT -> "Absent";
            };
        }
        if (!now.isAfter(getLateLimit())) {
            return "En attente";
        }
        if (!now.isAfter(getAbsentLimit())) {
            return "En retard";
        }
        return "Absent";
    }

    public boolean isEmployeeOnValidatedLeave(Long userId, LocalDate date) {
        return leaves.findByUtilisateurId(userId).stream()
                .anyMatch(l -> l.getStatut() == StatutConge.VALIDE
                        && l.getDateDebut() != null
                        && l.getDateFin() != null
                        && !l.getDateDebut().isAfter(date)
                        && !l.getDateFin().isBefore(date));
    }

    @Transactional
    public PresenceResponse recordCheckIn(User employeeRef, LocalDate date, LocalTime arrivalTime) {
        User employee = users.findById(employeeRef.getId()).orElse(employeeRef);
        Presence presence = presences.findByUtilisateurIdAndDate(employee.getId(), date).orElse(new Presence());
        presence.setUtilisateur(employee);
        presence.setDate(date);
        presence.setHeureArrivee(arrivalTime);
        StatutPresence statut = resolveStatusForArrival(arrivalTime);
        presence.setStatut(statut);
        presence = presences.save(presence);

        User chef = employee.getEquipe() != null ? employee.getEquipe().getChefEquipe() : null;
        if (chef != null && !chef.getId().equals(employee.getId())) {
            if (statut == StatutPresence.RETARD || statut == StatutPresence.ABSENT) {
                String fullName = fullName(employee);
                String formatted = arrivalTime != null ? arrivalTime.format(TIME_FORMATTER) : "--:--";
                String message = statut == StatutPresence.RETARD
                        ? fullName + " est en retard (pointage à " + formatted + ")."
                        : fullName + " est en retard / absent (pointage tardif à " + formatted + ", après " + absentThreshold + ").";
                notifyChefLateOnce(chef, employee, date, message,
                        statut == StatutPresence.ABSENT ? NiveauNotification.URGENT : NiveauNotification.WARNING);
            }
            wsRegistry.sendToUser(chef.getId(), "PRESENCE_UPDATE", Map.of(
                    "employeeId", employee.getId(),
                    "status", statut.name(),
                    "date", date.toString()));
        }

        return new PresenceResponse(
                presence.getId(),
                employee.getId(),
                fullName(employee),
                employee.getEquipe() == null ? null : employee.getEquipe().getId(),
                presence.getDate(),
                presence.getHeureArrivee(),
                presence.getStatut());
    }

    @Transactional
    public void evaluateAllTeamsAttendance(LocalDate date, LocalTime now) {
        if (!now.isAfter(getLateLimit())) {
            return;
        }
        for (Equipe team : teams.findAll()) {
            evaluateTeamAttendance(team, date, now);
        }
    }

    @Transactional
    public void evaluateTeamAttendance(Equipe team, LocalDate date, LocalTime now) {
        if (team == null || team.getEntreprise() == null || !now.isAfter(getLateLimit())) {
            return;
        }
        LocalTime absentLimit = getAbsentLimit();
        User chef = team.getChefEquipe();
        List<User> members = users.findByEntrepriseIdAndEquipeId(team.getEntreprise().getId(), team.getId());

        for (User member : members) {
            if (!member.isActif() || member.getRole() == Role.CHEF || member.getRole() == Role.CEO) {
                continue;
            }
            if (isEmployeeOnValidatedLeave(member.getId(), date)) {
                continue;
            }

            Optional<Presence> existingOpt = presences.findByUtilisateurIdAndDate(member.getId(), date);
            if (existingOpt.isEmpty()) {
                String name = fullName(member);
                boolean pastAbsentThreshold = now.isAfter(absentLimit);

                if (chef != null && !chef.getId().equals(member.getId())) {
                    String content = pastAbsentThreshold
                            ? name + " n'a pas pointé avant " + absentThreshold + " : en retard (marqué absent)."
                            : name + " n'a pas encore pointé : en retard.";
                    notifyChefLateOnce(chef, member, date, content,
                            pastAbsentThreshold ? NiveauNotification.URGENT : NiveauNotification.WARNING);
                }

                if (pastAbsentThreshold) {
                    Presence absent = new Presence();
                    absent.setUtilisateur(member);
                    absent.setDate(date);
                    absent.setHeureArrivee(null);
                    absent.setStatut(StatutPresence.ABSENT);
                    presences.save(absent);

                    if (chef != null) {
                        wsRegistry.sendToUser(chef.getId(), "PRESENCE_UPDATE", Map.of(
                                "employeeId", member.getId(),
                                "status", StatutPresence.ABSENT.name(),
                                "date", date.toString()));
                    }
                }
            } else {
                Presence existing = existingOpt.get();
                if (chef != null && !chef.getId().equals(member.getId())
                        && (existing.getStatut() == StatutPresence.RETARD
                        || existing.getStatut() == StatutPresence.ABSENT)) {
                    String name = fullName(member);
                    String content = existing.getStatut() == StatutPresence.RETARD
                            ? name + " est en retard."
                            : name + " est en retard (absent).";
                    notifyChefLateOnce(chef, member, date, content,
                            existing.getStatut() == StatutPresence.ABSENT
                                    ? NiveauNotification.URGENT
                                    : NiveauNotification.WARNING);
                }
            }
        }
    }

    private void notifyChefLateOnce(
            User chef,
            User employee,
            LocalDate date,
            String content,
            NiveauNotification level) {
        String name = fullName(employee);
        String title = "Retard de pointage : " + name;
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.plusDays(1).atStartOfDay();
        boolean alreadyExists = notifications.existsByDestinataireIdAndTypeAndTitreAndDateCreationBetween(
                chef.getId(), TypeNotification.RETARD, title, startOfDay, endOfDay);
        if (alreadyExists) {
            return;
        }
        Notification notification = new Notification();
        notification.setDestinataire(chef);
        notification.setType(TypeNotification.RETARD);
        notification.setNiveau(level);
        notification.setTitre(title);
        notification.setContenu(content);
        notification.setDateCreation(LocalDateTime.now());
        notification.setEstLue(false);
        notification = notifications.save(notification);

        NotificationResponse dto = new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getNiveau(),
                notification.getTitre(),
                notification.getContenu(),
                notification.getDateCreation(),
                notification.isEstLue());
        wsRegistry.sendToUser(chef.getId(), "NOTIFICATION_NEW", dto);
    }

    private String fullName(User u) {
        return ((u.getFirstName() == null ? "" : u.getFirstName()) + " "
                + (u.getLastName() == null ? "" : u.getLastName())).trim();
    }
}
