package workflow.example.demo.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import workflow.example.demo.model.dto.api.ApiDtos.*;
import workflow.example.demo.service.WorkspaceApiService;

@RestController
@RequestMapping("/api/admin")
public class AdminApiController {

    private final WorkspaceApiService workspace;

    public AdminApiController(WorkspaceApiService workspace) {
        this.workspace = workspace;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        return workspace.adminDashboard();
    }

    @GetMapping("/statistiques")
    public StatisticsResponse statistics() {
        return workspace.adminStatistics();
    }

    @GetMapping("/chefs")
    public PageResponse<UserResponse> chefs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) String status) {
        return workspace.adminUsers(true, teamId, status, null, page, size);
    }

    @PostMapping("/chefs")
    public UserResponse createChef(@Valid @RequestBody UserUpsertRequest request) {
        UserUpsertRequest chefRequest = new UserUpsertRequest(
                request.name(), request.email(), request.phone(), request.teamId(),
                request.profile(), request.status(), workflow.example.demo.model.entity.Role.CHEF);
        return workspace.createOrUpdateAdminUser(chefRequest, null);
    }

    @PatchMapping("/chefs/{id}/actif")
    public UserResponse setChefActive(@PathVariable Long id, @RequestParam boolean actif) {
        return workspace.updateUserStatus(id, actif);
    }

    @GetMapping("/employees")
    public PageResponse<UserResponse> employees(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String profile) {
        return workspace.adminUsers(false, teamId, status, profile, page, size);
    }

    @PostMapping("/employees")
    public UserResponse createEmployee(@Valid @RequestBody UserUpsertRequest request) {
        workflow.example.demo.model.entity.Role role = request.role() != null
                && request.role() != workflow.example.demo.model.entity.Role.CHEF
                && request.role() != workflow.example.demo.model.entity.Role.CEO
                ? request.role() : workflow.example.demo.model.entity.Role.EMPLOYEE;
        UserUpsertRequest empRequest = new UserUpsertRequest(
                request.name(), request.email(), request.phone(), request.teamId(),
                request.profile(), request.status(), role);
        return workspace.createOrUpdateAdminUser(empRequest, null);
    }

    @PatchMapping("/employees/{id}/actif")
    public UserResponse setEmployeeActive(@PathVariable Long id, @RequestParam boolean actif) {
        return workspace.updateUserStatus(id, actif);
    }

    @GetMapping("/teams")
    public java.util.List<TeamResponse> teams() {
        return workspace.adminTeams();
    }

    @PostMapping("/teams")
    public TeamResponse createTeam(@Valid @RequestBody TeamUpsertRequest request) {
        return workspace.createTeam(request);
    }

    @GetMapping("/clients")
    public java.util.List<ClientResponse> clients() {
        return workspace.adminClients();
    }

    @PostMapping("/clients")
    public ClientResponse createClient(@Valid @RequestBody ClientUpsertRequest request) {
        return workspace.createClient(request);
    }

    @GetMapping("/projets")
    public PageResponse<ProjectResponse> projects(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return workspace.ceoProjects(page, size);
    }

    @PostMapping("/projets")
    public ProjectResponse createProject(@Valid @RequestBody ProjectUpsertRequest request) {
        return workspace.createProject(request);
    }

    @PutMapping("/projets/{id}/statut")
    public ProjectResponse changeProjectStatus(
            @PathVariable Long id,
            @RequestParam workflow.example.demo.model.entity.StatutProjet status) {
        return workspace.changeProjectStatus(id, status);
    }

    @PatchMapping("/projets/{id}/archive")
    public ProjectResponse archiveProject(@PathVariable Long id, @RequestParam boolean archivee) {
        return workspace.archiveProject(id, archivee);
    }

    @GetMapping("/alertes")
    public PageResponse<AlertResponse> alerts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return workspace.ceoAlerts(page, size);
    }

    @PatchMapping("/alertes/{id}/lue")
    public AlertResponse markAlertRead(@PathVariable Long id) {
        return workspace.setAlert(id, true, false);
    }

    @PatchMapping("/alertes/{id}/archivee")
    public AlertResponse archiveAlert(@PathVariable Long id) {
        return workspace.setAlert(id, false, true);
    }
}
