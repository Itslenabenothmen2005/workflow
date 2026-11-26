package workflow.example.demo.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import workflow.example.demo.model.dto.acteurNum1.EntreprisePublicResponse;
import workflow.example.demo.service.EntrepriseService;

@RestController
@RequestMapping("/api/entreprises")
public class EntrepriseController {

    private final EntrepriseService entrepriseService;

    public EntrepriseController(EntrepriseService entrepriseService) {
        this.entrepriseService = entrepriseService;
    }

    @GetMapping("/public")
    public List<EntreprisePublicResponse> getPublicEnterprises() {
        return entrepriseService.getPublicEnterprises();
    }
}
