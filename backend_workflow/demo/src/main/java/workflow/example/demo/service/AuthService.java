package workflow.example.demo.service;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import workflow.example.demo.exception.ApiException;
import workflow.example.demo.mapper.UserMapper;
import workflow.example.demo.model.dto.acteurNum1.AuthResponse;
import workflow.example.demo.model.dto.acteurNum1.AuthUserResponse;
import workflow.example.demo.model.dto.acteurNum1.LoginRequest;
import workflow.example.demo.model.dto.acteurNum1.ModeInscription;
import workflow.example.demo.model.dto.acteurNum1.RegisterRequest;
import workflow.example.demo.model.dto.acteurNum1.TypeProfilInscription;
import workflow.example.demo.model.entity.Entreprise;
import workflow.example.demo.model.entity.Role;
import workflow.example.demo.model.entity.SecteurActivitee;
import workflow.example.demo.model.entity.User;
import workflow.example.demo.model.security.CustomUserDetails;
import workflow.example.demo.repository.EntrepriseRepository;
import workflow.example.demo.repository.UserRepository;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntrepriseRepository entrepriseRepository;
    private final UserMapper userMapper;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            EntrepriseRepository entrepriseRepository,
            UserMapper userMapper,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.entrepriseRepository = entrepriseRepository;
        this.userMapper = userMapper;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        String username = request.getUsername().trim();

        if (userRepository.findByUsername(username) != null) {
            throw ApiException.conflict(
                    "Ce nom d'utilisateur est déjà utilisé.",
                    Map.of("username", "Choisissez un autre nom d'utilisateur."));
        }
        if (userRepository.findByEmailIgnoreCase(email) != null) {
            throw ApiException.conflict(
                    "Cette adresse e-mail est déjà utilisée.",
                    Map.of("email", "Utilisez une autre adresse e-mail."));
        }

        User user = userMapper.mapToEntity(request);
        if (user.getDateNaissance() == null) {
            user.setDateNaissance(java.sql.Date.valueOf(java.time.LocalDate.of(1995, 1, 1)));
        }
        if (user.getDateEmbauche() == null) {
            user.setDateEmbauche(java.sql.Date.valueOf(java.time.LocalDate.now()));
        }
        if (user.getDerniereConnexion() == null) {
            user.setDerniereConnexion(java.time.LocalDateTime.now());
        }
        if (user.getAdresse() == null) {
            user.setAdresse("Non renseignée");
        }
        if (user.getPhotoProfil() == null) {
            user.setPhotoProfil("");
        }
        if (user.getNomPoste() == null) {
            user.setNomPoste("Dirigeant");
        }
        user.setUsername(username);
        user.setEmail(email);
        user.setTelephone(request.getTelephone());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setActif(true);
        user.setEquipe(null);

        if (request.getModeInscription() == ModeInscription.CREER_ENTREPRISE) {
            registerCompanyOwner(request, user);
        } else if (request.getModeInscription() == ModeInscription.REJOINDRE_ENTREPRISE) {
            registerCompanyMember(request, user);
        } else {
            throw ApiException.badRequest(
                    "Le mode d'inscription est invalide.",
                    Map.of("modeInscription", "Choisissez CREER_ENTREPRISE ou REJOINDRE_ENTREPRISE."));
        }

        User savedUser = userRepository.save(user);
        return createAuthResponse(savedUser);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email);
        if (user == null || user.getPassword() == null
                || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw ApiException.unauthorized("Adresse e-mail ou mot de passe incorrect.");
        }
        if (!user.isActif()) {
            throw ApiException.forbidden("Ce compte est inactif. Contactez un administrateur.");
        }

        user.setDerniereConnexion(LocalDateTime.now());
        User updatedUser = userRepository.save(user);
        return createAuthResponse(updatedUser);
    }

    @Transactional(readOnly = true)
    public AuthUserResponse getCurrentUser(String email) {
        User user = userRepository.findByEmailIgnoreCase(email);
        if (user == null) {
            throw ApiException.notFound("Utilisateur connecté introuvable.");
        }
        if (!user.isActif()) {
            throw ApiException.forbidden("Ce compte est inactif.");
        }
        return toUserResponse(user);
    }

    private void registerCompanyOwner(RegisterRequest request, User user) {
        if (request.getNomEntreprise() == null || request.getNomEntreprise().isBlank()) {
            throw ApiException.badRequest(
                    "Le nom de l'entreprise est obligatoire.",
                    Map.of("nomEntreprise", "Renseignez le nom de l'entreprise."));
        }
        SecteurActivitee sector = request.getSecteurActivitee();
        if (sector == null) {
            throw ApiException.badRequest(
                    "Le secteur d'activité est obligatoire.",
                    Map.of("secteurActivitee", "Choisissez un secteur d'activité."));
        }

        Entreprise entreprise = new Entreprise();
        entreprise.setNom(request.getNomEntreprise().trim());
        entreprise.setSecteurActivitee(sector);
        entreprise.setDateCreation(java.time.LocalDate.now());
        user.setEntreprise(entrepriseRepository.save(entreprise));
        user.setRole(Role.CEO);
    }

    private void registerCompanyMember(RegisterRequest request, User user) {
        if (request.getEntrepriseId() == null) {
            throw ApiException.badRequest(
                    "L'entreprise est obligatoire pour rejoindre une organisation.",
                    Map.of("entrepriseId", "Choisissez une entreprise."));
        }
        TypeProfilInscription profile = request.getTypeProfil();
        if (profile == null) {
            throw ApiException.badRequest(
                    "Le type de profil est obligatoire.",
                    Map.of("typeProfil", "Choisissez EMPLOYEE, STAGIAIRE ou FREELANCE."));
        }

        Entreprise entreprise = entrepriseRepository.findById(request.getEntrepriseId())
                .orElseThrow(() -> ApiException.notFound("Entreprise introuvable."));
        user.setEntreprise(entreprise);
        user.setRole(switch (profile) {
            case EMPLOYEE -> Role.EMPLOYEE;
            case STAGIAIRE -> Role.STAGIAIRE;
            case FREELANCE -> Role.FREELANCE;
        });
    }

    private AuthResponse createAuthResponse(User user) {
        CustomUserDetails userDetails = new CustomUserDetails(user);
        return new AuthResponse(jwtService.generateToken(userDetails), toUserResponse(user));
    }

    private AuthUserResponse toUserResponse(User user) {
        Long entrepriseId = user.getEntreprise() == null ? null : user.getEntreprise().getId();
        Long equipeId = user.getEquipe() == null ? null : user.getEquipe().getId();
        return new AuthUserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole(),
                entrepriseId,
                equipeId);
    }
}
