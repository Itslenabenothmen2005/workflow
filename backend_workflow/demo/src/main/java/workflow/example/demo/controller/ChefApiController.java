package workflow.example.demo.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import workflow.example.demo.model.dto.api.ApiDtos.*;
import workflow.example.demo.model.entity.Reunion;
import workflow.example.demo.model.entity.StatutTache;
import workflow.example.demo.service.WorkspaceApiService;

@RestController
@RequestMapping("/api/chef")
public class ChefApiController {

    private final WorkspaceApiService workspace;

    public ChefApiController(WorkspaceApiService workspace) {
        this.workspace = workspace;
    }

    @GetMapping("/dashboard")
    public ChefDashboardResponse dashboard() {
        return workspace.chefDashboard();
    }

    @GetMapping("/equipe")
    public java.util.List<TeamMemberResponse> team() {
        return workspace.chefTeamMembers();
    }

    @GetMapping("/projets")
    public java.util.List<ProjectResponse> projects() {
        return workspace.chefProjects();
    }

    @GetMapping("/projets/{id}")
    public ProjectResponse project(@PathVariable Long id) {
        return workspace.chefProject(id);
    }

    @GetMapping("/presences")
    public java.util.List<PresenceResponse> presences() {
        return workspace.chefPresences();
    }

    @GetMapping("/conges")
    public java.util.List<LeaveResponse> leaves() {
        return workspace.chefLeaves();
    }

    @GetMapping("/rapports")
    public java.util.List<ReportResponse> reports() {
        return workspace.chefReports();
    }

    @GetMapping("/reunions")
    public java.util.List<MeetingResponse> meetings() {
        return workspace.chefMeetings();
    }

    @GetMapping("/taches")
    public PageResponse<TaskResponse> tasks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return workspace.chefTasks(page, size);
    }

    @PatchMapping("/taches/{id}/statut")
    public TaskResponse updateTaskStatus(
            @PathVariable Long id,
            @RequestParam StatutTache status) {
        return workspace.updateTaskStatus(id, status);
    }

    @PostMapping("/taches")
    public TaskResponse createTask(@Valid @RequestBody TaskUpsertRequest request) {
        return workspace.createChefTask(request);
    }

    @PatchMapping("/conges/{id}/valider")
    public LeaveResponse validateLeave(
            @PathVariable Long id,
            @RequestBody(required = false) LeaveDecisionRequest request) {
        return workspace.decideLeave(id, true, request == null ? new LeaveDecisionRequest(null) : request);
    }

    @PatchMapping("/conges/{id}/refuser")
    public LeaveResponse refuseLeave(
            @PathVariable Long id,
            @RequestBody(required = false) LeaveDecisionRequest request) {
        return workspace.decideLeave(id, false, request == null ? new LeaveDecisionRequest(null) : request);
    }

    @PatchMapping("/rapports/{id}/valider")
    public ReportResponse validateReport(
            @PathVariable Long id,
            @RequestBody(required = false) ReportDecisionRequest request) {
        return workspace.decideReport(id, true, request == null ? new ReportDecisionRequest(null) : request);
    }

    @PatchMapping("/rapports/{id}/refuser")
    public ReportResponse refuseReport(
            @PathVariable Long id,
            @RequestBody(required = false) ReportDecisionRequest request) {
        return workspace.decideReport(id, false, request == null ? new ReportDecisionRequest(null) : request);
    }

    @PostMapping("/reunions")
    public Reunion createMeeting(@Valid @RequestBody MeetingUpsertRequest request) {
        return workspace.createMeeting(request);
    }

    @GetMapping("/notifications")
    public java.util.List<NotificationResponse> notifications() {
        return workspace.ownNotifications();
    }

    @PatchMapping("/notifications/{id}/lue")
    public void markNotificationRead(@PathVariable Long id) {
        workspace.markNotificationRead(id);
    }

    @GetMapping("/conversations")
    public java.util.List<ConversationResponse> conversations() {
        return workspace.employeeConversations();
    }

    @PostMapping("/conversations/{id}/messages")
    public MessageResponse sendMessage(@PathVariable Long id, @jakarta.validation.Valid @RequestBody MessageUpsertRequest request) {
        return workspace.sendEmployeeMessage(id, request);
    }
}
