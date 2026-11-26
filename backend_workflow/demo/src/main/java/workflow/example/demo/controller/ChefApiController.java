package workflow.example.demo.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import workflow.example.demo.model.dto.api.ApiDtos.*;
import workflow.example.demo.model.entity.Reunion;
import workflow.example.demo.model.entity.StatutTache;
import workflow.example.demo.service.AlertService;
import workflow.example.demo.service.DashboardService;
import workflow.example.demo.service.ProjectService;
import workflow.example.demo.service.ReportService;
import workflow.example.demo.service.TaskService;
import workflow.example.demo.service.TeamService;

@RestController
@RequestMapping("/api/chef")
public class ChefApiController {

    private final DashboardService dashboardService;
    private final TeamService teamService;
    private final ProjectService projectService;
    private final TaskService taskService;
    private final ReportService reportService;
    private final AlertService alertService;

    public ChefApiController(DashboardService dashboardService, TeamService teamService, ProjectService projectService,
                             TaskService taskService, ReportService reportService, AlertService alertService) {
        this.dashboardService = dashboardService;
        this.teamService = teamService;
        this.projectService = projectService;
        this.taskService = taskService;
        this.reportService = reportService;
        this.alertService = alertService;
    }

    @GetMapping("/dashboard")
    public ChefDashboardResponse dashboard() {
        return dashboardService.chefDashboard();
    }

    @GetMapping("/equipe")
    public java.util.List<TeamMemberResponse> team() {
        return teamService.chefTeamMembers();
    }

    @GetMapping("/projets")
    public java.util.List<ProjectResponse> projects() {
        return projectService.chefProjects();
    }

    @GetMapping("/projets/{id}")
    public ProjectResponse project(@PathVariable Long id) {
        return projectService.chefProject(id);
    }

    @GetMapping("/presences")
    public java.util.List<PresenceResponse> presences() {
        return teamService.chefPresences();
    }

    @GetMapping("/conges")
    public java.util.List<LeaveResponse> leaves() {
        return teamService.chefLeaves();
    }

    @GetMapping("/rapports")
    public java.util.List<ReportResponse> reports() {
        return reportService.chefReports();
    }

    @GetMapping("/reunions")
    public java.util.List<MeetingResponse> meetings() {
        return teamService.chefMeetings();
    }

    @GetMapping("/taches")
    public PageResponse<TaskResponse> tasks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return taskService.chefTasks(page, size);
    }

    @PatchMapping("/taches/{id}/statut")
    public TaskResponse updateTaskStatus(
            @PathVariable Long id,
            @RequestParam StatutTache status) {
        return taskService.updateTaskStatus(id, status);
    }

    @PostMapping("/taches")
    public TaskResponse createTask(@Valid @RequestBody TaskUpsertRequest request) {
        return taskService.createChefTask(request);
    }

    @PatchMapping("/conges/{id}/valider")
    public LeaveResponse validateLeave(
            @PathVariable Long id,
            @RequestBody(required = false) LeaveDecisionRequest request) {
        return teamService.decideLeave(id, true, request == null ? new LeaveDecisionRequest(null) : request);
    }

    @PatchMapping("/conges/{id}/refuser")
    public LeaveResponse refuseLeave(
            @PathVariable Long id,
            @RequestBody(required = false) LeaveDecisionRequest request) {
        return teamService.decideLeave(id, false, request == null ? new LeaveDecisionRequest(null) : request);
    }

    @PatchMapping("/rapports/{id}/valider")
    public ReportResponse validateReport(
            @PathVariable Long id,
            @RequestBody(required = false) ReportDecisionRequest request) {
        return reportService.decideReport(id, true, request == null ? new ReportDecisionRequest(null) : request);
    }

    @PatchMapping("/rapports/{id}/refuser")
    public ReportResponse refuseReport(
            @PathVariable Long id,
            @RequestBody(required = false) ReportDecisionRequest request) {
        return reportService.decideReport(id, false, request == null ? new ReportDecisionRequest(null) : request);
    }

    @PostMapping("/reunions")
    public Reunion createMeeting(@Valid @RequestBody MeetingUpsertRequest request) {
        return teamService.createMeeting(request);
    }

    @GetMapping("/notifications")
    public java.util.List<NotificationResponse> notifications() {
        return alertService.ownNotifications();
    }

    @PatchMapping("/notifications/{id}/lue")
    public void markNotificationRead(@PathVariable Long id) {
        alertService.markNotificationRead(id);
    }

    @GetMapping("/conversations")
    public java.util.List<ConversationResponse> conversations() {
        return alertService.employeeConversations();
    }

    @PostMapping("/conversations/{id}/messages")
    public MessageResponse sendMessage(@PathVariable Long id, @jakarta.validation.Valid @RequestBody MessageUpsertRequest request) {
        return alertService.sendEmployeeMessage(id, request);
    }
}
