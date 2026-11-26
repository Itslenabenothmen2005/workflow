# backend_workflow

## Architecture backend

```text
Controller → Service (Dashboard, UserManagement, Project, Team, Task, Report, Alert) → Repository
```

Les contrôleurs REST délèguent la logique aux services spécialisés ci-dessus. Les entités sont
isolées dans la couche model/entity et les accès aux données passent exclusivement par les
repositories Spring Data JPA.
