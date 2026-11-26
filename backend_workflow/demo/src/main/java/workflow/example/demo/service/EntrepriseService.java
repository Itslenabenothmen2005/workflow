package workflow.example.demo.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import workflow.example.demo.model.dto.acteurNum1.EntreprisePublicResponse;
import workflow.example.demo.repository.EntrepriseRepository;

@Service
public class EntrepriseService {

    private final EntrepriseRepository entrepriseRepository;

    public EntrepriseService(EntrepriseRepository entrepriseRepository) {
        this.entrepriseRepository = entrepriseRepository;
    }

    @Transactional(readOnly = true)
    public List<EntreprisePublicResponse> getPublicEnterprises() {
        return entrepriseRepository.findAll().stream()
                .map(entreprise -> new EntreprisePublicResponse(entreprise.getId(), entreprise.getNom()))
                .toList();
    }
}
