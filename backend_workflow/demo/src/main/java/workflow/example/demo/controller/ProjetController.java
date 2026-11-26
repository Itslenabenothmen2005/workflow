package workflow.example.demo.controller;


import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.validation.Valid;
import workflow.example.demo.model.dto.acteurNum1.AjoutProjetRequest;
import workflow.example.demo.model.dto.acteurNum2.ProjetResponse;
import workflow.example.demo.model.dto.acteurNum2.UpdateProjectRequest;
import workflow.example.demo.model.entity.StatutProjet;
import workflow.example.demo.service.ProjectService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;



@RestController
@RequestMapping("/api/projets")
public class ProjetController {
    private final ProjectService projetService;

    public ProjetController(ProjectService projetService) {
        this.projetService = projetService;
    }

    //@PostMapping("/allProjets")

    @PostMapping("/newProject")
    public ProjetResponse addProjet(@RequestBody @Valid AjoutProjetRequest request) {
        return projetService.addProjet(request);
    }

    @PutMapping("/updateProject/{id}")
    public ProjetResponse updateProjet(@PathVariable Long id, @RequestBody UpdateProjectRequest request) {
        return projetService.updateProjet(id, request);
    }

    @GetMapping("/statuts")
    public StatutProjet[] getListeStatuts() {
        return projetService.getListeStatuts();
    }

    @PutMapping("/changeStatut/{id}")
    public ProjetResponse changeStatutProjet(@PathVariable Long id, @RequestParam StatutProjet statut) {
        return projetService.changeStatutProjet(id, statut);
    }


}
