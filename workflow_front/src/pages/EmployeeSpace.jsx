import {useEffect,useMemo,useState} from "react";
import {Link,useParams} from "react-router-dom";
import {Icon} from "../components/Icon";
import {employeeApi,getSession} from "../api";
import {useFetch,Loader,ErrorState,EmptyState} from "../hooks";
import {useAppSettings} from "../components/Layout";
import {formatDate,avatarStyle,initials,statusClass} from "../utils";
import {taskStatusLabel,taskPriorityLabel,leaveStatusLabel,reportStatusLabel,presenceStatusLabel,projectStatusLabel} from "../labels";

function Avatar({name,size=36}) { return <span className="avatar" style={{"--size":`${size}px`,...avatarStyle(name)}} aria-hidden="true">{initials(name)}</span>; }

function useToast() {
  const [toast,setToast]=useState(null);
  function push(message,type="success"){setToast({message,type});window.setTimeout(()=>setToast(null),2600);}
  return {toast,push};
}

function Toast({toast}) {
  return toast?<div className="toasts"><div className={`toast toast-${toast.type}`}><Icon name={toast.type==="danger"?"alert":"check-circle"} size={18}/><span>{toast.message}</span></div></div>:null;
}

function apiError(error) {
  return error?.status===403?"Accès refusé : cette donnée ne vous appartient pas."
    :error?.status===401?"Votre session a expiré. Reconnectez-vous."
    :error?.message||"Erreur réseau";
}

export function EmployeeDashboard(){
 const dashboard=useFetch(()=>employeeApi.dashboard(),[]);
 const tasks=useFetch(()=>employeeApi.tasks(),[]);
 const meetings=useFetch(()=>employeeApi.meetings(),[]);
 const notifications=useFetch(()=>employeeApi.notifications(),[]);
 const session=getSession();
 if(dashboard.loading||tasks.loading||meetings.loading||notifications.loading)return <Loader/>;
 if(dashboard.error)return <ErrorState error={dashboard.error} reload={dashboard.reload}/>;
 const d=dashboard.data||{};
 const ownTasks=tasks.data||[];
 const upcoming=ownTasks.filter(t=>t.status!=="FAIT").slice(0,4);
 const nextMeetings=(meetings.data||[]).filter(m=>m.date>=new Date().toISOString().slice(0,10)).slice(0,3);
 return <>
  <div className="card card-pad employee-welcome"><div className="employee-welcome-profile"><Avatar name={session?.email||"Employé"} size={48}/><div><h2>Bonjour</h2><p>{session?.email}</p><span className="employee-team-label">Votre espace employé</span></div></div><Link className="btn btn-ghost btn-sm" to="/employee/parametres"><Icon name="user" size={16}/>Mon profil</Link></div>
  <div className="grid grid-kpi employee-kpi-grid">
   {[["À faire",d.tachesAFaire,"accent"],["En cours",d.tachesEnCours,"info"],["Terminées",d.tachesTerminees,"ok"],["Urgentes ou retard",d.urgentesOuRetard,"danger"],["Projets en cours",d.projetsEnCours,"info"]].map(([label,value,tone])=><div className="card kpi" key={label}><div className="kpi-top"><div className={`kpi-ico tone-${tone}`}><Icon name="check" size={20}/></div><div>{label}</div></div><div className="kpi-value">{value||0}</div></div>)}
  </div>
  <div className="grid cols-2 employee-dashboard-grid">
   <div className="card"><div className="card-head"><h3>Prochaines échéances</h3><Link className="link" to="/employee/taches">Toutes mes tâches</Link></div><div className="card-body flush">{upcoming.length?upcoming.map(t=><div className="list-item" key={t.id}><div className="list-main"><strong>{t.title}</strong><small>{t.projectName||"—"} · {t.dueDate?formatDate(t.dueDate):"—"}</small></div><span className={statusClass(taskStatusLabel(t.status))}>{taskStatusLabel(t.status)}</span></div>):<EmptyState message="Aucune échéance"/>}</div></div>
   <div className="card"><div className="card-head"><h3>Prochaines réunions</h3><Link className="link" to="/employee/reunions">Mon planning</Link></div><div className="card-body flush">{nextMeetings.length?nextMeetings.map(m=><div className="list-item" key={m.id}><div className="list-main"><strong>{m.title}</strong><small>{formatDate(m.date)} · {m.time}</small></div></div>):<EmptyState message="Aucune réunion"/>}</div></div>
   <div className="card"><div className="card-head"><h3>Congés en attente</h3></div><div className="card-body"><div className="kpi-value">{d.congesEnAttente||0}</div><Link className="btn btn-ghost btn-sm" to="/employee/conges">Mes congés</Link></div></div>
   <div className="card"><div className="card-head"><h3>Notifications</h3><Link className="link" to="/employee/notifications">Tout voir</Link></div><div className="card-body flush">{(notifications.data||[]).slice(0,4).map(n=><div className="list-item" key={n.id}><div className="list-main"><strong>{n.title}</strong><small>{n.message}</small></div></div>)}</div></div>
  </div>
 </>
}

export function EmployeeProjects(){
 const data=useFetch(()=>employeeApi.projects(),[]);
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const projects=data.data||[];
 return <div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Projet</th><th>Statut</th><th>Progression</th><th>Échéance</th><th>Responsable</th></tr></thead><tbody>{projects.map(p=><tr key={p.id}><td className="cell-main"><Link className="link" to={`/employee/projets/${p.id}`}><strong>{p.name}</strong></Link></td><td><span className={statusClass(projectStatusLabel(p.status))}>{projectStatusLabel(p.status)}</span></td><td><div className="prog-cell"><div className="progress"><i style={{"--v":`${p.progress||0}%`}}/></div><span>{p.progress||0}%</span></div></td><td>{p.end?formatDate(p.end):"—"}</td><td>{p.chef||"—"}</td></tr>)}</tbody></table></div>{projects.length===0&&<EmptyState message="Aucun projet ne vous est associé"/>}</div>;
}

export function EmployeeProjectDetail(){
 const {id}=useParams();
 const data=useFetch(()=>employeeApi.project(Number(id)),[id]);
 const tasks=useFetch(()=>employeeApi.tasks(),[]);
 if(data.loading||tasks.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const project=data.data, ownTasks=(tasks.data||[]).filter(t=>String(t.projectId)===String(id));
 return <div className="grid cols-2-1 stack-gap"><div className="card card-pad"><h2>{project.name}</h2><div className="detail-grid" style={{marginTop:20}}><div><dt>Statut</dt><dd>{projectStatusLabel(project.status)}</dd></div><div><dt>Progression</dt><dd>{project.progress||0}%</dd></div><div><dt>Échéance</dt><dd>{project.end?formatDate(project.end):"—"}</dd></div><div><dt>Responsable</dt><dd>{project.chef||"—"}</dd></div></div></div><div className="card card-pad"><h3>Votre participation</h3><p>{ownTasks.length} tâche(s)</p></div><div className="card" style={{gridColumn:"1 / -1"}}><div className="card-head"><h3>Mes tâches</h3></div><div className="card-body flush">{ownTasks.length?ownTasks.map(t=><div className="list-item" key={t.id}><div className="list-main"><strong>{t.title}</strong><small>Échéance · {t.dueDate?formatDate(t.dueDate):"—"}</small></div><span>{taskStatusLabel(t.status)}</span></div>):<EmptyState message="Aucune tâche dans ce projet"/>}</div></div></div>;
}

export function EmployeeTasks(){
 const data=useFetch(()=>employeeApi.tasks(),[]);
 const [filter,setFilter]=useState("Toutes"),[toast,setToast]=useState(null);
 async function updateStatus(task,status){
  try{await employeeApi.updateTaskStatus(task.id,status);await data.reload();setToast({message:"Tâche mise à jour",type:"success"});}catch(error){setToast({message:apiError(error),type:"danger"});}
 }
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const all=data.data||[];
 const list=all.filter(t=>filter==="Toutes"||taskStatusLabel(t.status)===filter||(filter==="En retard"&&t.enRetard));
 return <><div className="card employee-task-board"><div className="toolbar"><div className="stat-pills">{["Toutes","À faire","En cours","En révision","Terminée","En retard"].map(s=><button key={s} className={`stat-pill ${filter===s?"active":""}`} onClick={()=>setFilter(s)}>{s}{s==="Toutes"?` (${all.length})`:""}</button>)}</div></div><div className="card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Tâche</th><th>Projet</th><th>Priorité</th><th>Échéance</th><th>Statut</th><th>Avancement</th></tr></thead><tbody>{list.map(t=><tr key={t.id}><td className="cell-main"><strong>{t.title}</strong></td><td>{t.projectName||"—"}</td><td><span className="badge badge-info">{taskPriorityLabel(t.priority)}</span></td><td>{t.dueDate?formatDate(t.dueDate):"—"}</td><td>{t.enRetard?"En retard":taskStatusLabel(t.status)}</td><td><select className="small-select" value={t.status} onChange={e=>updateStatus(t,e.target.value)}>{["A_FAIRE","EN_COURS","EN_REVISION","FAIT"].map(s=><option key={s} value={s}>{taskStatusLabel(s)}</option>)}</select></td></tr>)}</tbody></table></div>{list.length===0&&<EmptyState message="Aucune tâche dans ce filtre"/>}</div></div><Toast toast={toast}/></>;
}
export function EmployeeCalendar(){
 const tasks=useFetch(()=>employeeApi.tasks(),[]);
 const meetings=useFetch(()=>employeeApi.meetings(),[]);
 const leaves=useFetch(()=>employeeApi.leaves(),[]);
 if(tasks.loading||meetings.loading||leaves.loading)return <Loader/>;
 const taskItems=tasks.data||[], meetingItems=meetings.data||[], leaveItems=leaves.data||[];
 const start=new Date();start.setHours(0,0,0,0);
 const dates=Array.from({length:7},(_,i)=>new Date(start.getFullYear(),start.getMonth(),start.getDate()+i));
 return <div className="card card-pad"><h3>Semaine courante</h3><div className="employee-calendar-grid">{dates.map(date=>{const key=date.toISOString().slice(0,10);return <div className="calendar-date-cell" key={key}><div className="calendar-date-head">{date.toLocaleDateString("fr-FR",{weekday:"short",day:"numeric"})}</div>{taskItems.filter(t=>t.dueDate===key).map(t=><div className="employee-calendar-event task" key={t.id}>{t.title}</div>)}{meetingItems.filter(m=>m.date===key).map(m=><div className="employee-calendar-event meeting" key={m.id}>{m.title}</div>)}{leaveItems.filter(l=>l.start<=key&&l.end>=key).map(l=><div className="employee-calendar-event leave" key={l.id}>{l.type}</div>)}</div>})}</div></div>;
}

export function EmployeeAttendance(){
 const data=useFetch(()=>employeeApi.presences(),[]);
 const [toast,setToast]=useState(null);
 async function pointer(){try{await employeeApi.pointer();await data.reload();setToast({message:"Présence enregistrée",type:"success"});}catch(error){setToast({message:apiError(error),type:"danger"});}}
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const rows=data.data||[];
 return <><div className="toolbar"><button className="btn btn-primary" onClick={pointer}>Pointer mon arrivée</button></div><div className="grid cols-3 stack-gap"><div className="card card-pad"><h3>Présent</h3><div className="kpi-value">{rows.filter(r=>r.status==="PRESENT").length}</div></div><div className="card card-pad"><h3>Retards</h3><div className="kpi-value">{rows.filter(r=>r.status==="RETARD").length}</div></div><div className="card card-pad"><h3>Absents</h3><div className="kpi-value">{rows.filter(r=>r.status==="ABSENT").length}</div></div></div><div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Date</th><th>Heure</th><th>Statut</th></tr></thead><tbody>{rows.map(r=><tr key={r.id}><td>{r.date?formatDate(r.date):"—"}</td><td>{r.time||"—"}</td><td>{presenceStatusLabel(r.status)}</td></tr>)}</tbody></table></div></div><Toast toast={toast}/></>;
}

export function EmployeeLeave(){
 const data=useFetch(()=>employeeApi.leaves(),[]);
 const [open,setOpen]=useState(false),[toast,setToast]=useState(null);
 async function submit(event){
  event.preventDefault();
  const form=new FormData(event.currentTarget);
  try{await employeeApi.submitLeave({type:form.get("type"),start:form.get("start"),end:form.get("end"),reason:form.get("reason")});setOpen(false);await data.reload();setToast({message:"Demande envoyée",type:"success"});}catch(error){setToast({message:apiError(error),type:"danger"});}
 }
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const rows=data.data||[];
 return <><div className="toolbar"><h3 className="section-title">Mes demandes</h3><button className="btn btn-primary" onClick={()=>setOpen(true)}>Nouvelle demande</button></div><div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Type</th><th>Début</th><th>Fin</th><th>Motif</th><th>Statut</th></tr></thead><tbody>{rows.map(r=><tr key={r.id}><td>{r.type}</td><td>{r.start?formatDate(r.start):"—"}</td><td>{r.end?formatDate(r.end):"—"}</td><td>{r.reason||"—"}</td><td>{leaveStatusLabel(r.status)}</td></tr>)}</tbody></table></div>{rows.length===0&&<EmptyState message="Aucune demande"/>}</div>{open&&<div className="modal-backdrop"><form className="modal-box" onSubmit={submit}><div className="modal-head"><h2>Nouvelle demande</h2><button type="button" className="btn-icon" onClick={()=>setOpen(false)}>×</button></div><div className="form-grid"><div className="field full"><label>Type</label><select className="select" name="type" required><option>ANNUEL</option><option>MALADIE</option><option>SANS_SOLDE</option><option>PERSONNEL</option></select></div><div className="field"><label>Début</label><input className="input" type="date" name="start" required/></div><div className="field"><label>Fin</label><input className="input" type="date" name="end" required/></div><div className="field full"><label>Motif</label><textarea className="textarea" name="reason" required/></div></div><div className="modal-foot"><button type="button" className="btn btn-ghost" onClick={()=>setOpen(false)}>Annuler</button><button className="btn btn-primary">Envoyer</button></div></form></div>}<Toast toast={toast}/></>;
}

export function EmployeeMeetings(){
 const data=useFetch(()=>employeeApi.meetings(),[]);
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const rows=data.data||[];
 return <div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Réunion</th><th>Date</th><th>Heure</th><th>Durée</th><th>Participants</th></tr></thead><tbody>{rows.map(m=><tr key={m.id}><td className="cell-main"><strong>{m.title}</strong><small>{m.description}</small></td><td>{m.date?formatDate(m.date):"—"}</td><td>{m.time||"—"}</td><td>{m.duration} min</td><td>{m.participants?.join(", ")||"—"}</td></tr>)}</tbody></table></div>{rows.length===0&&<EmptyState message="Aucune réunion"/>}</div>;
}

export function EmployeeMessages(){
 const data=useFetch(()=>employeeApi.conversations(),[]);
 const [activeId,setActiveId]=useState(null),[draft,setDraft]=useState("");
 const [toast,setToast]=useState(null);
 async function send(event){event.preventDefault();const active=activeId||(data.data||[])[0]?.id;if(!active)return;try{await employeeApi.sendMessage(active,draft);setDraft("");await data.reload();setToast({message:"Message envoyé",type:"success"});}catch(error){setToast({message:apiError(error),type:"danger"});}}
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const conversations=data.data||[], active=conversations.find(c=>c.id===activeId)||conversations[0];
 return <div className="chat-shell"><aside className="chat-list card">{conversations.map(c=><button key={c.id} className={`chat-row ${active?.id===c.id?"active":""}`} onClick={()=>setActiveId(c.id)}><div className="chat-row-main"><strong>{c.title}</strong><small>{c.preview}</small></div></button>)}</aside>{active?<div className="chat-panel card"><div className="chat-header"><strong>{active.title}</strong></div><div className="chat-body">{active.messages?.map(m=><div key={m.id} className={`chat-bubble ${m.me?"mine":""}`}><strong>{m.sender}</strong><p>{m.text}</p></div>)}</div><form className="chat-composer" onSubmit={send}><input className="input" value={draft} onChange={e=>setDraft(e.target.value)} placeholder="Écrire un message…"/><button className="btn btn-primary">Envoyer</button></form></div>:<EmptyState message="Aucune conversation"/>}<Toast toast={toast}/></div>;
}

export function EmployeeNotifications(){
 const data=useFetch(()=>employeeApi.notifications(),[]);
 const [toast,setToast]=useState(null);
 async function markRead(id){try{await employeeApi.markNotificationRead(id);await data.reload();setToast({message:"Notification lue",type:"success"});}catch(error){setToast({message:apiError(error),type:"danger"});}}
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const rows=data.data||[];
 return <><div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Notification</th><th>Type</th><th>Date</th><th>Action</th></tr></thead><tbody>{rows.map(n=><tr key={n.id}><td className="cell-main"><strong>{n.title}</strong><small>{n.message}</small></td><td>{n.type}</td><td>{n.date?formatDate(n.date):"—"}</td><td><button className="btn btn-ghost btn-sm" disabled={n.read} onClick={()=>markRead(n.id)}>{n.read?"Lue":"Marquer comme lue"}</button></td></tr>)}</tbody></table></div>{rows.length===0&&<EmptyState message="Aucune notification"/>}</div><Toast toast={toast}/></>;
}

export function EmployeeReports(){
 const data=useFetch(()=>employeeApi.reports(),[]);
 const projects=useFetch(()=>employeeApi.projects(),[]);
 const [open,setOpen]=useState(false),[toast,setToast]=useState(null);
 async function submit(event){
  event.preventDefault();
  const form=new FormData(event.currentTarget);
  try{await employeeApi.submitReport({projectId:Number(form.get("projectId")),date:form.get("date"),tasks:String(form.get("tasks")||"").split("\n").filter(Boolean),problems:String(form.get("problems")||"").split("\n").filter(Boolean)});setOpen(false);await data.reload();setToast({message:"Rapport soumis",type:"success"});}catch(error){setToast({message:apiError(error),type:"danger"});}
 }
 if(data.loading||projects.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const rows=data.data||[], ownProjects=projects.data||[];
 return <><div className="toolbar"><h3 className="section-title">Mes rapports</h3><button className="btn btn-primary" onClick={()=>setOpen(true)}>Nouveau rapport</button></div><div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Projet</th><th>Date</th><th>Statut</th><th>Compte rendu</th></tr></thead><tbody>{rows.map(r=><tr key={r.id}><td>{r.projectName||"—"}</td><td>{r.date?formatDate(r.date):"—"}</td><td>{reportStatusLabel(r.status)}</td><td><small>{r.tasks?.join(", ")}</small></td></tr>)}</tbody></table></div>{rows.length===0&&<EmptyState message="Aucun rapport"/>}</div>{open&&<div className="modal-backdrop"><form className="modal-box" onSubmit={submit}><div className="modal-head"><h2>Nouveau rapport</h2><button type="button" className="btn-icon" onClick={()=>setOpen(false)}>×</button></div><div className="form-grid"><div className="field full"><label>Projet</label><select className="select" name="projectId" required><option value="">Sélectionner</option>{ownProjects.map(p=><option key={p.id} value={p.id}>{p.name}</option>)}</select></div><div className="field full"><label>Date</label><input className="input" type="date" name="date" required/></div><div className="field full"><label>Tâches réalisées (une par ligne)</label><textarea className="textarea" name="tasks" rows={4}/></div><div className="field full"><label>Problèmes (un par ligne)</label><textarea className="textarea" name="problems" rows={4}/></div></div><div className="modal-foot"><button type="button" className="btn btn-ghost" onClick={()=>setOpen(false)}>Annuler</button><button className="btn btn-primary">Soumettre</button></div></form></div>}<Toast toast={toast}/></>;
}

export function EmployeeSettings(){
 const [settings,setSettings]=useAppSettings();
 const [profile,setProfile]=useState(settings.profile);
 const [toast,setToast]=useState(null);
 useEffect(()=>setProfile(settings.profile),[settings.profile]);
 async function save(){
  try{await employeeApi.updateProfile({name:profile.name,phone:profile.phone});setSettings(s=>({...s,profile:{...s.profile,...profile}}));setToast({message:"Profil enregistré",type:"success"});}catch(error){setToast({message:apiError(error),type:"danger"});}
 }
 return <><div className="grid cols-1 stack-gap"><div className="card card-pad"><h3>Profil personnel</h3><div className="grid cols-2"><div className="field"><label>Nom complet</label><input className="input" value={profile.name||""} onChange={e=>setProfile(p=>({...p,name:e.target.value}))}/></div><div className="field"><label>E-mail</label><input className="input" value={profile.email||""} disabled/></div><div className="field"><label>Téléphone</label><input className="input" value={profile.phone||""} onChange={e=>setProfile(p=>({...p,phone:e.target.value}))}/></div></div><button className="btn btn-primary" style={{marginTop:16}} onClick={save}>Enregistrer</button></div></div><Toast toast={toast}/></>;
}
