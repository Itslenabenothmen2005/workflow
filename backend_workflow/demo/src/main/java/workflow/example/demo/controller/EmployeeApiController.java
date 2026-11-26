package workflow.example.demo.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.time.LocalTime;
import java.util.List;

import workflow.example.demo.model.dto.api.ApiDtos.*;
import workflow.example.demo.service.AlertService;
import workflow.example.demo.service.DashboardService;
import workflow.example.demo.service.ProjectService;
import workflow.example.demo.service.ReportService;
import workflow.example.demo.service.TaskService;
import workflow.example.demo.service.TeamService;
import workflow.example.demo.service.UserManagementService;

@RestController
@RequestMapping("/api/employee")
public class EmployeeApiController {

    private final DashboardService dashboardService;
    private final ProjectService projectService;
    private final TaskService taskService;
    private final TeamService teamService;
    private final ReportService reportService;
    private final AlertService alertService;
    private final UserManagementService userManagementService;

    public EmployeeApiController(DashboardService dashboardService, ProjectService projectService, TaskService taskService,
                                 TeamService teamService, ReportService reportService, AlertService alertService,
                                 UserManagementService userManagementService) {
        this.dashboardService = dashboardService;
        this.projectService = projectService;
        this.taskService = taskService;
        this.teamService = teamService;
        this.reportService = reportService;
        this.alertService = alertService;
        this.userManagementService = userManagementService;
    }

    @GetMapping("/dashboard")
    public EmployeeDashboardResponse dashboard() {
        return dashboardService.employeeDashboard();
    }

    @GetMapping("/projets")
    public List<ProjectResponse> projects() {
        return projectService.employeeProjects();
    }

    @GetMapping("/projets/{id}")
    public ProjectResponse project(@PathVariable Long id) {
        return projectService.employeeProject(id);
    }

    @GetMapping("/taches")
    public List<TaskResponse> tasks() {
        return taskService.employeeTasks();
    }

    @PatchMapping("/taches/{id}/statut")
    public TaskResponse updateTask(@PathVariable Long id, @RequestParam workflow.example.demo.model.entity.StatutTache status) {
        return taskService.employeeUpdateTaskStatus(id, status);
    }

    @GetMapping("/conges")
    public List<LeaveResponse> leaves() {
        return teamService.employeeLeaves();
    }

    @GetMapping("/rapports")
    public List<ReportResponse> reports() {
        return reportService.employeeReports();
    }

    @GetMapping("/reunions")
    public List<MeetingResponse> meetings() {
        return teamService.employeeMeetings();
    }

    @PostMapping("/conges")
    public LeaveResponse submitLeave(@Valid @RequestBody LeaveUpsertRequest request) {
        return teamService.submitLeave(request);
    }

    @PostMapping("/rapports")
    public ReportResponse submitReport(@Valid @RequestBody ReportUpsertRequest request) {
        return reportService.submitReport(request);
    }

    @GetMapping("/presences")
    public List<PresenceResponse> presences() {
        return teamService.ownPresences();
    }

    @PostMapping("/presences/pointer")
    public PresenceResponse pointer(@RequestParam(required = false) LocalTime heure) {
        return teamService.pointer(heure == null ? LocalTime.now() : heure);
    }

    @GetMapping("/notifications")
    public List<NotificationResponse> notifications() {
        return alertService.ownNotifications();
    }

    @PatchMapping("/notifications/{id}/lue")
    public void markNotificationRead(@PathVariable Long id) {
        alertService.markNotificationRead(id);
    }

    @GetMapping("/conversations")
    public List<ConversationResponse> conversations() {
        return alertService.employeeConversations();
    }

    @PostMapping("/conversations/{id}/messages")
    public MessageResponse sendMessage(@PathVariable Long id, @Valid @RequestBody MessageUpsertRequest request) {
        return alertService.sendEmployeeMessage(id, request);
    }

    @PutMapping("/profil")
    public ProfileUpsertRequest updateProfile(@Valid @RequestBody ProfileUpsertRequest request) {
        return userManagementService.updateProfile(request);
    }
}
