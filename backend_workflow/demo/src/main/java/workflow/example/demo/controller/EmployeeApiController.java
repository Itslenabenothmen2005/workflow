package workflow.example.demo.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.time.LocalTime;
import java.util.List;

import workflow.example.demo.model.dto.api.ApiDtos.*;
import workflow.example.demo.service.WorkspaceApiService;

@RestController
@RequestMapping("/api/employee")
public class EmployeeApiController {

    private final WorkspaceApiService workspace;

    public EmployeeApiController(WorkspaceApiService workspace) {
        this.workspace = workspace;
    }

    @GetMapping("/dashboard")
    public EmployeeDashboardResponse dashboard() {
        return workspace.employeeDashboard();
    }

    @GetMapping("/projets")
    public List<ProjectResponse> projects() {
        return workspace.employeeProjects();
    }

    @GetMapping("/projets/{id}")
    public ProjectResponse project(@PathVariable Long id) {
        return workspace.employeeProject(id);
    }

    @GetMapping("/taches")
    public List<TaskResponse> tasks() {
        return workspace.employeeTasks();
    }

    @PatchMapping("/taches/{id}/statut")
    public TaskResponse updateTask(@PathVariable Long id, @RequestParam workflow.example.demo.model.entity.StatutTache status) {
        return workspace.employeeUpdateTaskStatus(id, status);
    }

    @GetMapping("/conges")
    public List<LeaveResponse> leaves() {
        return workspace.employeeLeaves();
    }

    @GetMapping("/rapports")
    public List<ReportResponse> reports() {
        return workspace.employeeReports();
    }

    @GetMapping("/reunions")
    public List<MeetingResponse> meetings() {
        return workspace.employeeMeetings();
    }

    @PostMapping("/conges")
    public LeaveResponse submitLeave(@Valid @RequestBody LeaveUpsertRequest request) {
        return workspace.submitLeave(request);
    }

    @PostMapping("/rapports")
    public ReportResponse submitReport(@Valid @RequestBody ReportUpsertRequest request) {
        return workspace.submitReport(request);
    }

    @GetMapping("/presences")
    public List<PresenceResponse> presences() {
        return workspace.ownPresences();
    }

    @PostMapping("/presences/pointer")
    public PresenceResponse pointer(@RequestParam(required = false) LocalTime heure) {
        return workspace.pointer(heure == null ? LocalTime.now() : heure);
    }

    @GetMapping("/notifications")
    public List<NotificationResponse> notifications() {
        return workspace.ownNotifications();
    }

    @PatchMapping("/notifications/{id}/lue")
    public void markNotificationRead(@PathVariable Long id) {
        workspace.markNotificationRead(id);
    }

    @GetMapping("/conversations")
    public List<ConversationResponse> conversations() {
        return workspace.employeeConversations();
    }

    @PostMapping("/conversations/{id}/messages")
    public MessageResponse sendMessage(@PathVariable Long id, @Valid @RequestBody MessageUpsertRequest request) {
        return workspace.sendEmployeeMessage(id, request);
    }

    @PutMapping("/profil")
    public ProfileUpsertRequest updateProfile(@Valid @RequestBody ProfileUpsertRequest request) {
        return workspace.updateProfile(request);
    }
}
