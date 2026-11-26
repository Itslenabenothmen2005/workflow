package workflow.example.demo.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import workflow.example.demo.model.dto.api.ApiDtos.*;
import workflow.example.demo.service.AlertService;
import workflow.example.demo.service.DashboardService;
import workflow.example.demo.service.ProjectService;
import workflow.example.demo.service.TeamService;
import workflow.example.demo.service.UserManagementService;

@RestController
@RequestMapping("/api/admin")
public class AdminApiController {

    private final DashboardService dashboardService;
    private final UserManagementService userManagementService;
    private final TeamService teamService;
    private final ProjectService projectService;
    private final AlertService alertService;

    public AdminApiController(DashboardService dashboardService, UserManagementService userManagementService,
                              TeamService teamService, ProjectService projectService, AlertService alertService) {
        this.dashboardService = dashboardService;
        this.userManagementService = userManagementService;
        this.teamService = teamService;
        this.projectService = projectService;
        this.alertService = alertService;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        return dashboardService.adminDashboard();
    }

    @GetMapping("/statistiques")
    public StatisticsResponse statistics() {
        return dashboardService.adminStatistics();
    }

    @GetMapping("/chefs")
    public PageResponse<UserResponse> chefs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) String status) {
        return userManagementService.adminUsers(true, teamId, status, null, page, size);
    }

    @PostMapping("/chefs")
    public UserResponse createChef(@Valid @RequestBody UserUpsertRequest request) {
        UserUpsertRequest chefRequest = new UserUpsertRequest(
                request.name(), request.email(), request.phone(), request.teamId(),
                request.profile(), request.status(), workflow.example.demo.model.entity.Role.CHEF);
        return userManagementService.createOrUpdateAdminUser(chefRequest, null);
    }

    @PatchMapping("/chefs/{id}/actif")
    public UserResponse setChefActive(@PathVariable Long id, @RequestParam boolean actif) {
        return userManagementService.updateUserStatus(id, actif);
    }

    @GetMapping("/employees")
    public PageResponse<UserResponse> employees(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String profile) {
        return userManagementService.adminUsers(false, teamId, status, profile, page, size);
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
        return userManagementService.createOrUpdateAdminUser(empRequest, null);
    }

    @PatchMapping("/employees/{id}/actif")
    public UserResponse setEmployeeActive(@PathVariable Long id, @RequestParam boolean actif) {
        return userManagementService.updateUserStatus(id, actif);
    }

    @GetMapping("/teams")
    public java.util.List<TeamResponse> teams() {
        return teamService.adminTeams();
    }

    @PostMapping("/teams")
    public TeamResponse createTeam(@Valid @RequestBody TeamUpsertRequest request) {
        return teamService.createTeam(request);
    }

    @GetMapping("/clients")
    public java.util.List<ClientResponse> clients() {
        return projectService.adminClients();
    }

    @PostMapping("/clients")
    public ClientResponse createClient(@Valid @RequestBody ClientUpsertRequest request) {
        return projectService.createClient(request);
    }

    @GetMapping("/projets")
    public PageResponse<ProjectResponse> projects(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return projectService.ceoProjects(page, size);
    }

    @PostMapping("/projets")
    public ProjectResponse createProject(@Valid @RequestBody ProjectUpsertRequest request) {
        return projectService.createProject(request);
    }

    @PutMapping("/projets/{id}/statut")
    public ProjectResponse changeProjectStatus(
            @PathVariable Long id,
            @RequestParam workflow.example.demo.model.entity.StatutProjet status) {
        return projectService.changeProjectStatus(id, status);
    }

    @PatchMapping("/projets/{id}/archive")
    public ProjectResponse archiveProject(@PathVariable Long id, @RequestParam boolean archivee) {
        return projectService.archiveProject(id, archivee);
    }

    @GetMapping("/alertes")
    public PageResponse<AlertResponse> alerts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return alertService.ceoAlerts(page, size);
    }

    @PatchMapping("/alertes/{id}/lue")
    public AlertResponse markAlertRead(@PathVariable Long id) {
        return alertService.setAlert(id, true, false);
    }

    @PatchMapping("/alertes/{id}/archivee")
    public AlertResponse archiveAlert(@PathVariable Long id) {
        return alertService.setAlert(id, false, true);
    }
}
