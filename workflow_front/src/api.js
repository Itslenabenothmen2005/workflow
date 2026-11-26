export const API_URL = process.env.REACT_APP_API_URL || "http://localhost:8089";

function toQueryString(params = {}) {
  const clean = Object.entries(params).filter(([_, v]) => v !== undefined && v !== null && v !== "");
  return clean.length ? `?${new URLSearchParams(clean).toString()}` : "";
}

export function getSession() {
  try { return JSON.parse(localStorage.getItem("workflow_admin_session") || "null"); }
  catch { return null; }
}

export async function api(path, options = {}) {
  const session = getSession();
  const headers = {"Content-Type":"application/json", ...(options.headers || {})};
  if(session?.token) headers.Authorization = `Bearer ${session.token}`;
  const response = await fetch(`${API_URL}${path}`, {...options, headers});
  const data = await response.json().catch(() => null);
  if(!response.ok) {
    const error = new Error(data?.message || "Erreur API");
    error.status = response.status;
    error.errors = data?.errors || {};
    throw error;
  }
  return data;
}

export const adminApi = {
  dashboard: () => api("/api/admin/dashboard"),
  statistics: () => api("/api/admin/statistiques"),
  chefs: (params = {}) => api(`/api/admin/chefs${toQueryString(params)}`),
  createChef: (body) => api("/api/admin/chefs", {method:"POST", body:JSON.stringify(body)}),
  employees: (params = {}) => api(`/api/admin/employees${toQueryString(params)}`),
  createEmployee: (body) => api("/api/admin/employees", {method:"POST", body:JSON.stringify(body)}),
  teams: () => api("/api/admin/teams"),
  createTeam: (body) => api("/api/admin/teams", {method:"POST", body:JSON.stringify(body)}),
  clients: () => api("/api/admin/clients"),
  createClient: (body) => api("/api/admin/clients", {method:"POST", body:JSON.stringify(body)}),
  setUserActive: (kind,id,active) => api(`/api/admin/${kind}/${id}/actif?actif=${active}`, {method:"PATCH"}),
  projects: (params = {}) => api(`/api/admin/projets${toQueryString(params)}`),
  createProject: (body) => api("/api/admin/projets", {method:"POST", body:JSON.stringify(body)}),
  changeProjectStatus: (id,status) => api(`/api/admin/projets/${id}/statut?status=${status}`, {method:"PUT"}),
  archiveProject: (id,archivee) => api(`/api/admin/projets/${id}/archive?archivee=${archivee}`, {method:"PATCH"}),
  alerts: (params = {}) => api(`/api/admin/alertes${toQueryString(params)}`),
  markAlertRead: (id) => api(`/api/admin/alertes/${id}/lue`, {method:"PATCH"}),
  archiveAlert: (id) => api(`/api/admin/alertes/${id}/archivee`, {method:"PATCH"})
};

export const chefApi = {
  dashboard: () => api("/api/chef/dashboard"),
  team: () => api("/api/chef/equipe"),
  projects: () => api("/api/chef/projets"),
  project: (id) => api(`/api/chef/projets/${id}`),
  tasks: (params = {}) => api(`/api/chef/taches${toQueryString(params)}`),
  createTask: (body) => api("/api/chef/taches", {method:"POST", body:JSON.stringify(body)}),
  updateTaskStatus: (id,status) => api(`/api/chef/taches/${id}/statut?status=${status}`, {method:"PATCH"}),
  presences: () => api("/api/chef/presences"),
  leaves: () => api("/api/chef/conges"),
  validateLeave: (id,commentaire) => api(`/api/chef/conges/${id}/valider`, {method:"PATCH", body:JSON.stringify({commentaire})}),
  refuseLeave: (id,commentaire) => api(`/api/chef/conges/${id}/refuser`, {method:"PATCH", body:JSON.stringify({commentaire})}),
  reports: () => api("/api/chef/rapports"),
  validateReport: (id,commentaire) => api(`/api/chef/rapports/${id}/valider`, {method:"PATCH", body:JSON.stringify({commentaire})}),
  refuseReport: (id,commentaire) => api(`/api/chef/rapports/${id}/refuser`, {method:"PATCH", body:JSON.stringify({commentaire})}),
  meetings: () => api("/api/chef/reunions"),
  createMeeting: (body) => api("/api/chef/reunions", {method:"POST", body:JSON.stringify(body)}),
  conversations: () => api("/api/chef/conversations"),
  sendMessage: (id,text) => api(`/api/chef/conversations/${id}/messages`, {method:"POST", body:JSON.stringify({text})}),
  notifications: () => api("/api/chef/notifications"),
  markNotificationRead: (id) => api(`/api/chef/notifications/${id}/lue`, {method:"PATCH"})
};

export const employeeApi = {
  dashboard: () => api("/api/employee/dashboard"),
  projects: () => api("/api/employee/projets"),
  project: (id) => api(`/api/employee/projets/${id}`),
  tasks: () => api("/api/employee/taches"),
  updateTaskStatus: (id,status) => api(`/api/employee/taches/${id}/statut?status=${status}`, {method:"PATCH"}),
  presences: () => api("/api/employee/presences"),
  pointer: (heure) => api(`/api/employee/presences/pointer${heure?`?heure=${heure}`:""}`, {method:"POST"}),
  leaves: () => api("/api/employee/conges"),
  submitLeave: (body) => api("/api/employee/conges", {method:"POST", body:JSON.stringify(body)}),
  reports: () => api("/api/employee/rapports"),
  submitReport: (body) => api("/api/employee/rapports", {method:"POST", body:JSON.stringify(body)}),
  meetings: () => api("/api/employee/reunions"),
  conversations: () => api("/api/employee/conversations"),
  sendMessage: (id,text) => api(`/api/employee/conversations/${id}/messages`, {method:"POST", body:JSON.stringify({text})}),
  notifications: () => api("/api/employee/notifications"),
  markNotificationRead: (id) => api(`/api/employee/notifications/${id}/lue`, {method:"PATCH"}),
  updateProfile: (body) => api("/api/employee/profil", {method:"PUT", body:JSON.stringify(body)})
};

export const messagingApi = {
  conversations: () => api("/api/messages/conversations"),
  contacts: () => api("/api/messages/contacts"),
  openDirect: (recipientId) => api("/api/messages/conversations/direct", {method:"POST", body:JSON.stringify({recipientId})}),
  sendMessage: (id, text) => api(`/api/messages/conversations/${id}/messages`, {method:"POST", body:JSON.stringify({text})}),
  markRead: (id) => api(`/api/messages/conversations/${id}/read`, {method:"PATCH"})
};
