export const projectStatusLabel = (status) => ({
  A_FAIRE:"À faire", EN_COURS:"En cours", EN_PAUSE:"En pause",
  TERMINE:"Terminé", EN_RETARD:"En retard"
}[status] || status || "—");

export const projectStatusClass = (status) =>
  status==="TERMINE" ? "badge badge-ok" :
  status==="EN_RETARD" ? "badge badge-danger" :
  status==="EN_COURS" ? "badge badge-info" : "badge";

export const riskLabel = (risk) => ({
  FAIBLE:"faible", MOYEN:"moyen", ELEVE:"élevé"
}[risk] || risk || "—");

export const riskClassName = (risk) =>
  risk==="ELEVE" ? "badge badge-danger" :
  risk==="MOYEN" ? "badge badge-warn" : "badge badge-ok";

export const profileLabel = (profile) => ({
  EMPLOYEE:"Salarié", STAGIAIRE:"Stagiaire", FREELANCE:"Freelance"
}[profile] || profile || "—");

export const taskStatusLabel = (status) => ({
  A_FAIRE:"À faire", EN_COURS:"En cours", EN_REVISION:"En révision",
  FAIT:"Terminée", A_CORRIGER:"À corriger", TERMINE:"Terminée"
}[status] || status || "—");

export const taskPriorityLabel = (priority) => ({
  BASSE:"Faible", MOYENNE:"Moyenne", HAUTE:"Haute", URGENTE:"Urgent"
}[priority] || priority || "—");

export const leaveStatusLabel = (status) => ({
  EN_ATTENTE:"En attente", VALIDE:"Validé", REFUSE:"Refusé"
}[status] || status || "—");

export const reportStatusLabel = (status) => ({
  A_VALIDER:"À valider", VALIDE:"Validé", REFUSE:"Refusé"
}[status] || status || "—");

export const presenceStatusLabel = (status) => ({
  PRESENT:"Présent", RETARD:"Retard", ABSENT:"Absent"
}[status] || status || "—");
