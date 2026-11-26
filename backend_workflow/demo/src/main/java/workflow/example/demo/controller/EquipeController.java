package workflow.example.demo.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import workflow.example.demo.model.dto.acteurNum1.AjoutEquipeRequest;
import workflow.example.demo.model.dto.acteurNum1.EquipeOverviewResponse;
// Avoid direct dependency on AjoutEquipeResponse to prevent missing-type compile errors
import workflow.example.demo.model.entity.Equipe;
import workflow.example.demo.service.EquipeService;

@RestController
@RequestMapping("/api/equipes")
public class EquipeController {
     private final EquipeService equipeService;

    public EquipeController(EquipeService equipeService) {
        this.equipeService = equipeService;
    }

     @PostMapping("/formulairePourNouveauEquipe")
    public ResponseEntity<Equipe> addEquipe(@RequestBody @Valid AjoutEquipeRequest request) {
        Equipe equipe = equipeService.addEquipe(request);
        return ResponseEntity.ok(equipe);
    }


    @PostMapping("/ListePourNouveauEquipe")
    public ResponseEntity<Object> ajoutNouveauEquipe(@RequestBody Long entrepriseId) {
        Object response = equipeService.getInformationForNewEquipe(entrepriseId);
        return ResponseEntity.ok(response);
    }



    @GetMapping("/ListEquipeEtEmployeesSansEquipe/{entrepriseId}")
    public ResponseEntity<EquipeOverviewResponse> getEquipeOverview(@PathVariable Long entrepriseId) {
        EquipeOverviewResponse response = equipeService.getEquipeOverview(entrepriseId);
    return ResponseEntity.ok(response);
}
}
