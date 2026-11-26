# Comptes de démonstration — profil `dev`

Le seed est exécuté uniquement lorsque Spring utilise le profil `dev`.

```powershell
cd backend_workflow\demo
$env:APP_JWT_SECRET="<clé Base64 de 32 octets>"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Il crée ou retrouve l’entreprise **Atlas Numérique**, puis insère les données de démonstration. Le seed est idempotent : il ne recrée rien si l’entreprise existe déjà.

## Comptes

| Rôle | Email | Mot de passe |
|---|---|---|
| CEO | `ceo@atlas-numerique.tn` | `AtlasCeo@2026` |
| Chef Alpha | `amine.trabelsi@atlas-numerique.tn` | `AtlasChef@2026` |
| Chef Atlas | `sarra.benyoussef@atlas-numerique.tn` | `AtlasChef@2026` |
| Employé | `yasmine.kefi@atlas-numerique.tn` | `AtlasEmploye@2026` |
| Employé | `oussama.benamor@atlas-numerique.tn` | `AtlasEmploye@2026` |
| Stagiaire | `aymen.khelifi@atlas-numerique.tn` | `AtlasEmploye@2026` |
| Freelance | `mariem.dridi@atlas-numerique.tn` | `AtlasEmploye@2026` |
| Employé | `hedi.sassi@atlas-numerique.tn` | `AtlasEmploye@2026` |

Tous les mots de passe sont stockés uniquement sous forme BCrypt. Ces comptes ne sont créés que dans le profil `dev`.
