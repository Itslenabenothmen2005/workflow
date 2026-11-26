package workflow.example.demo.model.dto.api;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import workflow.example.demo.model.entity.NiveauAlerte;
import workflow.example.demo.model.entity.NiveauNotification;
import workflow.example.demo.model.entity.PrioriteTache;
import workflow.example.demo.model.entity.Role;
import workflow.example.demo.model.entity.StatutConge;
import workflow.example.demo.model.entity.StatutPresence;
import workflow.example.demo.model.entity.StatutProjet;
import workflow.example.demo.model.entity.StatutRapport;
import workflow.example.demo.model.entity.StatutTache;
import workflow.example.demo.model.entity.TypeAlerte;
import workflow.example.demo.model.entity.TypeNotification;

public final class ApiDtos {
    private ApiDtos() {}

    public record PageResponse<T>(List<T> content, int page, int size, long total) {}

    public record DashboardResponse(
            int onTime, int productivity, int health, long projetsTotal,
            long projetsEnRetard, List<ActivityResponse> activitesRecentes) {}

    public record ActivityResponse(
            Long id, String icon, String tone, String text, String meta, LocalDateTime dateCreation) {}

    public record StatisticsResponse(
            List<String> months, List<Integer> total, List<Integer> done,
            List<Integer> active, List<Integer> late, List<Integer> productivity) {}

    public record UserResponse(
            Long id, String name, String email, String phone, String profile,
            Long teamId, String teamName, String status, LocalDate since, Role role) {}

    public record UserUpsertRequest(
            String name, String email, String phone, Long teamId, String profile, String status, Role role) {}

    public record TeamResponse(Long id, String name, String description, String color,
                               Long chefId, String chefName, int memberCount) {}

    public record TeamUpsertRequest(String name, String description, String color, Long chefId) {}

    public record ClientResponse(Long id, String name, String sector, String city) {}

    public record ClientUpsertRequest(String name, String sector, String city) {}

    public record ProjectResponse(
            Long id, String name, Long clientId, String client, Long chefId, String chef,
            Long teamId, String team, int progress, LocalDate start, LocalDate end,
            StatutProjet status, String risk, Map<String, Integer> tasks, int delayDays) {}

    public record ProjectUpsertRequest(
            String name, String description, Long clientId, Long chefId,
            List<Long> teamIds, int progress, LocalDate start, LocalDate end,
            StatutProjet status, String risk) {}

    public record TaskResponse(
            Long id, String title, Long projectId, String projectName, Long assigneeId,
            String assigneeName, Long teamId, StatutTache status, PrioriteTache priority,
            LocalDate dueDate, String owner, boolean enRetard) {}

    public record TaskUpsertRequest(
            String title, String description, Long projectId, Long assigneeId,
            StatutTache status, PrioriteTache priority, LocalDate dueDate) {}

    public record TaskStatusRequest(StatutTache status) {}

    public record LeaveResponse(
            Long id, Long employeeId, String employeeName, String type, LocalDate start,
            LocalDate end, long duration, String reason, StatutConge status, String commentaireDecision) {}

    public record LeaveUpsertRequest(
            String type, LocalDate start, LocalDate end, String reason) {}

    public record LeaveDecisionRequest(String commentaire) {}

    public record ReportResponse(
            Long id, Long employeeId, String employeeName, Long projectId, String projectName,
            LocalDate date, List<String> tasks, List<String> problems,
            StatutRapport status, String commentaireChef) {}

    public record ReportUpsertRequest(
            Long projectId, LocalDate date, List<String> tasks, List<String> problems) {}

    public record ReportDecisionRequest(String commentaire) {}

    public record PresenceResponse(
            Long id, Long employeeId, String employeeName, Long teamId,
            LocalDate date, LocalTime time, StatutPresence status) {}

    public record PresenceUpsertRequest(LocalTime time, StatutPresence status) {}

    public record MeetingResponse(
            Long id, String title, String description, LocalDate date, LocalTime time,
            int duration, String location, Long projectId, List<Long> participantIds,
            List<String> participants) {}

    public record MeetingUpsertRequest(
            String title, String description, LocalDate date, LocalTime time, int duration,
            String location, Long projectId, List<Long> participantIds) {}

    public record ChatUserResponse(
            Long id, String name, String email, Role role, String teamName, boolean online) {}

    public record DirectConversationRequest(Long recipientId) {}

    public record ConversationResponse(
            Long id, String title, String type, String preview, LocalDateTime lastActivity,
            int unread, Long teamId, List<String> participants,
            List<ChatUserResponse> memberDetails, List<MessageResponse> messages) {
        public ConversationResponse(
                Long id, String title, String preview, int unread, List<String> participants,
                List<MessageResponse> messages) {
            this(id, title, "EQUIPE", preview, null, unread, null, participants, List.of(), messages);
        }
    }

    public record MessageResponse(
            Long id, Long conversationId, Long senderId, String sender, Role senderRole,
            boolean me, String text, LocalDateTime time) {
        public MessageResponse(Long id, String sender, boolean me, String text, LocalDateTime time) {
            this(id, null, null, sender, null, me, text, time);
        }
    }

    public record MessageUpsertRequest(String text) {}

    public record NotificationResponse(
            Long id, TypeNotification type, NiveauNotification level, String title,
            String message, LocalDateTime date, boolean read) {}

    public record AlertResponse(
            Long id, NiveauAlerte level, TypeAlerte type, String title, String description,
            Long projectId, LocalDateTime dateCreation, boolean read, boolean archived) {}

    public record ProfileUpsertRequest(String name, String phone) {}

    public record ChefDashboardResponse(
            int membres, int projetsActifs, int tachesEnCours, int retards,
            int rapportsAValider, int demandesCongeEnAttente, int reunions) {}

    public record TeamMemberResponse(
            Long id, String name, String email, String profile, int charge, int projectCount,
            String status) {}

    public record EmployeeDashboardResponse(
            int tachesAFaire, int tachesEnCours, int tachesTerminees,
            int urgentesOuRetard, int projetsEnCours, int reunionsAVenir,
            int congesEnAttente) {}

    public record CalendarResponse(
            List<TaskResponse> echeances, List<MeetingResponse> reunions,
            List<LeaveResponse> conges) {}
}
