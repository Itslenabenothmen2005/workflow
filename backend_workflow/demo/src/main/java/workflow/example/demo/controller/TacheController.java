package workflow.example.demo.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import workflow.example.demo.model.dto.acteurNum2.AjoutTacheRequest;
import workflow.example.demo.model.dto.acteurNum2.TacheResponse;
import workflow.example.demo.service.TacheService;

@RestController
@RequestMapping("/api/taches")
public class TacheController {

    private final TacheService tacheService;

    public TacheController(TacheService tacheService) {
        this.tacheService = tacheService;
    }

    @PostMapping("/create")
    public ResponseEntity<TacheResponse> creerTache(@RequestBody @Valid AjoutTacheRequest request) {
        TacheResponse response = tacheService.creerEtAssignerTache(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/projet/{projetId}")
    public ResponseEntity<List<TacheResponse>> getTachesParProjet(@PathVariable Long projetId) {
        List<TacheResponse> taches = tacheService.getTachesParProjet(projetId);
        return ResponseEntity.ok(taches);
    }

    @GetMapping("/TacheEmploye/{employeId}")
    public ResponseEntity<List<TacheResponse>> getTachesParEmploye(@PathVariable Long employeId) {
        List<TacheResponse> taches = tacheService.getTachesParEmploye(employeId);
        return ResponseEntity.ok(taches);
    }
}
