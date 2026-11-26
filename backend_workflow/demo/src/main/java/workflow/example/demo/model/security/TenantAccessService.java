package workflow.example.demo.model.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import workflow.example.demo.exception.ApiException;
import workflow.example.demo.model.entity.Entreprise;
import workflow.example.demo.model.entity.Role;
import workflow.example.demo.model.entity.User;

@Component
public class TenantAccessService {

    public User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails details)) {
            throw ApiException.unauthorized("Authentification requise.");
        }
        return details.getUser();
    }

    public Entreprise currentCompany() {
        Entreprise company = currentUser().getEntreprise();
        if (company == null) {
            throw ApiException.forbidden("Aucune entreprise associée au compte.");
        }
        return company;
    }

    public void requireRole(Role role) {
        Role current = currentUser().getRole();
        if (current != role) {
            throw ApiException.forbidden("Ce rôle ne peut pas accéder à cette ressource.");
        }
    }

    public void requireSameCompany(Entreprise company) {
        if (company == null || !company.getId().equals(currentCompany().getId())) {
            throw ApiException.forbidden("Cette ressource appartient à une autre entreprise.");
        }
    }
}
