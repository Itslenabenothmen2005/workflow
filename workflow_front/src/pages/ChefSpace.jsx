import {useState} from "react";
import {Link,useParams} from "react-router-dom";
import {Icon} from "../components/Icon";
import {chefApi,getSession} from "../api";
import {useFetch,Loader,ErrorState,EmptyState} from "../hooks";
import {formatDate,statusClass,riskClass,avatarStyle,initials} from "../utils";
import {projectStatusLabel,riskLabel,taskStatusLabel,taskPriorityLabel,leaveStatusLabel,reportStatusLabel,presenceStatusLabel} from "../labels";

function Avatar({name,size=32}){return <span className="avatar" style={{"--size":`${size}px`,...avatarStyle(name)}}>{initials(name)}</span>}
function useToast(){const [toast,setToast]=useState(null);function push(message,type="success"){setToast({message,type});window.setTimeout(()=>setToast(null),2600)}return {toast,push}}
function Toast({toast}){return toast?<div className="toasts"><div className={`toast toast-${toast.type}`}><Icon name={toast.type==="danger"?"alert":"check-circle"} size={18}/><span>{toast.message}</span></div></div>:null}
function apiError(error){return error?.status===403?"Accès refusé : cette ressource appartient à une autre équipe ou à une autre entreprise.":error?.status===401?"Votre session a expiré. Reconnectez-vous.":error?.message||"Erreur réseau"}

export function ChefDashboard(){
 const data=useFetch(()=>chefApi.dashboard(),[]);
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const d=data.data||{};
 const cards=[["Membres",d.membres,"users"],["Projets actifs",d.projetsActifs,"folder"],["Tâches en cours",d.tachesEnCours,"check"],["Retards",d.retards,"alert"],["Rapports à valider",d.rapportsAValider,"shield"],["Réunions",d.reunions,"calendar"]];
 return <div className="grid grid-kpi stack-gap">{cards.map(([label,value,icon])=><div className="card kpi" key={label}><div className="kpi-top"><div className="kpi-ico"><Icon name={icon} size={22}/></div><div>{label}</div></div><div className="kpi-value">{value||0}</div></div>)}</div>;
}

export function ChefTeam(){
 const data=useFetch(()=>chefApi.team(),[]);
 const [q,setQ]=useState("");
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const all=data.data||[], rows=all.filter(m=>`${m.name||""} ${m.email||""}`.toLowerCase().includes(q.toLowerCase()));
 return <><div className="toolbar"><div className="field"><div className="input-icon"><Icon name="search"/><input className="input search" value={q} onChange={e=>setQ(e.target.value)} placeholder="Rechercher un membre..."/></div></div></div><div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Nom</th><th>Poste</th><th>Charge</th><th>Projets</th><th>Statut</th></tr></thead><tbody>{rows.map(m=><tr key={m.id}><td className="cell-main"><div className="person"><Avatar name={m.name}/><div><strong>{m.name}</strong><small>{m.email}</small></div></div></td><td>{m.profile||"—"}</td><td>{m.charge||0}%</td><td>{m.projectCount||0}</td><td>{m.status}</td></tr>)}</tbody></table></div>{rows.length===0&&<EmptyState message="Aucun membre"/>}</div></>;
}

export function ChefProjects(){
 const data=useFetch(()=>chefApi.projects(),[]);
 const [q,setQ]=useState("");
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const rows=(data.data||[]).filter(p=>p.name?.toLowerCase().includes(q.toLowerCase()));
 return <><div className="toolbar"><div className="filters"><div className="field"><div className="input-icon"><Icon name="search"/><input className="input search" value={q} onChange={e=>setQ(e.target.value)} placeholder="Rechercher un projet..."/></div></div></div></div><div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Projet</th><th>Client</th><th>Échéance</th><th>Statut</th><th>Risque</th><th>Progression</th></tr></thead><tbody>{rows.map(p=><tr key={p.id}><td className="cell-main"><Link to={`/chef/projets/${p.id}`}><strong>{p.name}</strong></Link></td><td>{p.client||"—"}</td><td>{p.end?formatDate(p.end):"—"}</td><td><span className={statusClass(projectStatusLabel(p.status))}>{projectStatusLabel(p.status)}</span></td><td><span className={riskClass(riskLabel(p.risk))}>{riskLabel(p.risk)}</span></td><td><div className="prog-cell"><div className="progress"><i style={{"--v":`${p.progress||0}%`}}/></div><span>{p.progress||0}%</span></div></td></tr>)}</tbody></table></div>{rows.length===0&&<EmptyState message="Aucun projet"/>}</div></>;
}

export function ChefProjectDetail(){
 const {id}=useParams();
 const data=useFetch(()=>chefApi.project(Number(id)),[id]);
 const tasks=useFetch(()=>chefApi.tasks({size:100}),[id]);
 if(data.loading||tasks.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const project=data.data, related=(tasks.data?.content||[]).filter(t=>String(t.projectId)===String(id));
 return <div className="grid cols-2-1 stack-gap"><div className="card card-pad"><h2>{project.name}</h2><div className="detail-grid" style={{marginTop:20}}><div><dt>Statut</dt><dd>{projectStatusLabel(project.status)}</dd></div><div><dt>Progression</dt><dd>{project.progress||0}%</dd></div><div><dt>Échéance</dt><dd>{project.end?formatDate(project.end):"—"}</dd></div><div><dt>Risque</dt><dd>{riskLabel(project.risk)}</dd></div></div></div><div className="card" style={{gridColumn:"1/-1"}}><div className="card-head"><h3>Tâches du projet</h3></div><div className="card-body flush">{related.length?related.map(t=><div className="list-item" key={t.id}><div className="list-main"><strong>{t.title}</strong><small>{t.assigneeName||"—"} · {t.dueDate||"—"}</small></div><span>{taskStatusLabel(t.status)}</span></div>):<EmptyState message="Aucune tâche"/>}</div></div></div>;
}

export function ChefTasks(){
 const data=useFetch(()=>chefApi.tasks({size:100}),[]);
 const projects=useFetch(()=>chefApi.projects(),[]);
 const team=useFetch(()=>chefApi.team(),[]);
 const [open,setOpen]=useState(false),[toast,setToast]=useState(null);
 async function submit(event){
  event.preventDefault();
  const form=new FormData(event.currentTarget);
  try{await chefApi.createTask({title:form.get("title"),description:form.get("description"),projectId:Number(form.get("projectId")),assigneeId:Number(form.get("assigneeId")),status:form.get("status"),priority:form.get("priority"),dueDate:form.get("dueDate")});setOpen(false);await data.reload();setToast({message:"Tâche créée",type:"success"});}catch(error){setToast({message:apiError(error),type:"danger"});}
 }
 async function changeStatus(id,status){try{await chefApi.updateTaskStatus(id,status);await data.reload();setToast({message:"Statut mis à jour",type:"success"});}catch(error){setToast({message:apiError(error),type:"danger"});}
 }
 if(data.loading||projects.loading||team.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const tasks=data.data?.content||[], projectRows=projects.data||[], members=team.data||[];
 const statusKeys=["A_FAIRE","EN_COURS","EN_REVISION","FAIT","EN_RETARD"];
 return <><div className="toolbar"><button className="btn btn-primary" onClick={()=>setOpen(true)}>Nouvelle tâche</button></div><div className="kanban-grid">{statusKeys.map(status=><div className="kanban-column" key={status}><div className="kanban-head"><strong>{taskStatusLabel(status)}</strong><span>{tasks.filter(t=>t.status===status).length}</span></div><div className="kanban-body">{tasks.filter(t=>t.status===status).map(t=><div className="task-card" key={t.id}><div className="task-top"><span>{taskPriorityLabel(t.priority)}</span><select className="small-select" value={t.status} onChange={e=>changeStatus(t.id,e.target.value)}>{statusKeys.filter(s=>s!=="EN_RETARD").map(s=><option key={s} value={s}>{taskStatusLabel(s)}</option>)}</select></div><strong>{t.title}</strong><small>{t.projectName||"—"}</small><div className="task-meta"><span>{t.assigneeName||"—"}</span><span>{t.dueDate||"—"}</span></div></div>)}</div></div>)}</div>{open&&<div className="modal-backdrop"><form className="modal-box" onSubmit={submit}><div className="modal-head"><h2>Créer une tâche</h2><button type="button" className="btn-icon" onClick={()=>setOpen(false)}>×</button></div><div className="form-grid"><div className="field full"><label>Intitulé</label><input className="input" name="title" required/></div><div className="field full"><label>Description</label><textarea className="textarea" name="description"/></div><div className="field"><label>Projet</label><select className="select" name="projectId">{projectRows.map(p=><option key={p.id} value={p.id}>{p.name}</option>)}</select></div><div className="field"><label>Assigné à</label><select className="select" name="assigneeId">{members.map(m=><option key={m.id} value={m.id}>{m.name}</option>)}</select></div><div className="field"><label>Priorité</label><select className="select" name="priority"><option value="URGENTE">Urgent</option><option value="HAUTE">Haute</option><option value="MOYENNE">Moyenne</option><option value="BASSE">Faible</option></select></div><div className="field"><label>Statut</label><select className="select" name="status"><option value="A_FAIRE">À faire</option><option value="EN_COURS">En cours</option><option value="EN_REVISION">En révision</option></select></div><div className="field"><label>Échéance</label><input className="input" type="date" name="dueDate"/></div></div><div className="modal-foot"><button type="button" className="btn btn-ghost" onClick={()=>setOpen(false)}>Annuler</button><button className="btn btn-primary">Créer</button></div></form></div>}<Toast toast={toast}/></>;
}

export function ChefAttendance(){
 const data=useFetch(()=>chefApi.presences(),[]);
 const [q,setQ]=useState("");
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const rows=(data.data||[]).filter(r=>r.employeeName?.toLowerCase().includes(q.toLowerCase()));
 return <><div className="toolbar"><div className="field"><div className="input-icon"><Icon name="search"/><input className="input search" value={q} onChange={e=>setQ(e.target.value)} placeholder="Rechercher un employé..."/></div></div></div><div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Employé</th><th>Date</th><th>Heure</th><th>Statut</th></tr></thead><tbody>{rows.map(r=><tr key={r.id}><td><div className="person"><Avatar name={r.employeeName}/><strong>{r.employeeName}</strong></div></td><td>{r.date?formatDate(r.date):"—"}</td><td>{r.time||"—"}</td><td>{presenceStatusLabel(r.status)}</td></tr>)}</tbody></table></div></div></>;
}

export function ChefLeave(){
 const data=useFetch(()=>chefApi.leaves(),[]);
 const [toast,setToast]=useState(null);
 async function decide(id,status,commentaire){try{if(status==="VALIDE")await chefApi.validateLeave(id,commentaire);else await chefApi.refuseLeave(id,commentaire);await data.reload();setToast({message:status==="VALIDE"?"Congé validé":"Congé refusé",type:status==="VALIDE"?"success":"danger"});}catch(error){setToast({message:apiError(error),type:"danger"});}}
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const rows=data.data||[];
 return <><div className="card card-body flush"><div className="table-wrap"><table className="table responsive table-actions"><thead><tr><th>Employé</th><th>Type</th><th>Début</th><th>Fin</th><th>Statut</th><th>Actions</th></tr></thead><tbody>{rows.map(r=><tr key={r.id}><td><div className="person"><Avatar name={r.employeeName}/><strong>{r.employeeName}</strong></div></td><td>{r.type}</td><td>{r.start?formatDate(r.start):"—"}</td><td>{r.end?formatDate(r.end):"—"}</td><td>{leaveStatusLabel(r.status)}</td><td>{r.status==="EN_ATTENTE"?<div className="inline-actions"><button className="btn btn-primary btn-sm" onClick={()=>decide(r.id,"VALIDE","")}>Valider</button><button className="btn btn-ghost btn-sm" onClick={()=>{const reason=prompt("Motif du refus");if(reason!==null)decide(r.id,"REFUSE",reason)}}>Refuser</button></div>:leaveStatusLabel(r.status)}</td></tr>)}</tbody></table></div>{rows.length===0&&<EmptyState message="Aucune demande"/>}</div><Toast toast={toast}/></>;
}

export function ChefReports(){
 const data=useFetch(()=>chefApi.reports(),[]);
 const [selected,setSelected]=useState(null),[toast,setToast]=useState(null);
 async function decide(id,status){const commentaire=status==="REFUSE"?(prompt("Motif du refus")||""):"";try{if(status==="VALIDE")await chefApi.validateReport(id,commentaire);else await chefApi.refuseReport(id,commentaire);await data.reload();setSelected(null);setToast({message:status==="VALIDE"?"Rapport validé":"Rapport refusé",type:status==="VALIDE"?"success":"danger"});}catch(error){setToast({message:apiError(error),type:"danger"});}}
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const rows=data.data||[];
 return <><div className="card card-body flush"><div className="table-wrap"><table className="table responsive table-actions"><thead><tr><th>Employé</th><th>Projet</th><th>Date</th><th>Statut</th><th>Actions</th></tr></thead><tbody>{rows.map(r=><tr key={r.id}><td><strong>{r.employeeName}</strong></td><td>{r.projectName||"—"}</td><td>{r.date?formatDate(r.date):"—"}</td><td>{reportStatusLabel(r.status)}</td><td><button className="btn btn-ghost btn-sm" onClick={()=>setSelected(r)}>Consulter</button>{r.status==="A_VALIDER"&&<><button className="btn btn-primary btn-sm" onClick={()=>decide(r.id,"VALIDE")}>Valider</button><button className="btn btn-ghost btn-sm" onClick={()=>decide(r.id,"REFUSE")}>Refuser</button></>}</td></tr>)}</tbody></table></div></div>{selected&&<div className="modal-backdrop"><div className="modal-box"><div className="modal-head"><h2>Compte rendu</h2><button className="btn-icon" onClick={()=>setSelected(null)}>×</button></div><div className="form-grid"><h3>Tâches réalisées</h3><ul>{selected.tasks?.map((t,i)=><li key={i}>{t}</li>)}</ul><h3>Problèmes</h3><ul>{selected.problems?.map((p,i)=><li key={i}>{p}</li>)}</ul></div></div></div>}<Toast toast={toast}/></>;
}

export function ChefMeetings(){
 const data=useFetch(()=>chefApi.meetings(),[]);
 const projects=useFetch(()=>chefApi.projects(),[]);
 const team=useFetch(()=>chefApi.team(),[]);
 const [open,setOpen]=useState(false),[toast,setToast]=useState(null);
 async function submit(event){event.preventDefault();const form=new FormData(event.currentTarget);try{await chefApi.createMeeting({title:form.get("title"),description:form.get("description"),date:form.get("date"),time:form.get("time"),duration:Number(form.get("duration")),location:form.get("location"),projectId:form.get("projectId")?Number(form.get("projectId")):null,participantIds:Array.from(form.getAll("participants")).map(Number)});setOpen(false);await data.reload();setToast({message:"Réunion créée",type:"success"});}catch(error){setToast({message:apiError(error),type:"danger"});}}
 if(data.loading||projects.loading||team.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const rows=data.data||[], projectRows=projects.data||[], members=team.data||[];
 return <><div className="toolbar"><button className="btn btn-primary" onClick={()=>setOpen(true)}>Créer une réunion</button></div><div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Titre</th><th>Date</th><th>Heure</th><th>Durée</th><th>Lieu</th></tr></thead><tbody>{rows.map(m=><tr key={m.id}><td><strong>{m.title}</strong><small>{m.description}</small></td><td>{m.date?formatDate(m.date):"—"}</td><td>{m.time||"—"}</td><td>{m.duration} min</td><td>{m.location||"—"}</td></tr>)}</tbody></table></div></div>{open&&<div className="modal-backdrop"><form className="modal-box" onSubmit={submit}><div className="modal-head"><h2>Créer une réunion</h2><button type="button" className="btn-icon" onClick={()=>setOpen(false)}>×</button></div><div className="form-grid"><div className="field full"><label>Objet</label><input className="input" name="title" required/></div><div className="field"><label>Jour</label><input className="input" type="date" name="date" required/></div><div className="field"><label>Heure</label><input className="input" type="time" name="time" required/></div><div className="field"><label>Durée</label><input className="input" type="number" name="duration" defaultValue={60}/></div><div className="field"><label>Lieu</label><input className="input" name="location"/></div><div className="field full"><label>Projet</label><select className="select" name="projectId"><option value="">Aucun</option>{projectRows.map(p=><option key={p.id} value={p.id}>{p.name}</option>)}</select></div><div className="field full"><label>Participants</label><div className="checkbox-group">{members.map(m=><label key={m.id} className="check check-inline"><input type="checkbox" name="participants" value={m.id}/><span>{m.name}</span></label>)}</div></div><div className="field full"><label>Description</label><textarea className="textarea" name="description"/></div></div><div className="modal-foot"><button type="button" className="btn btn-ghost" onClick={()=>setOpen(false)}>Annuler</button><button className="btn btn-primary">Créer</button></div></form></div>}<Toast toast={toast}/></>;
}

export function ChefMessages(){
 const data=useFetch(()=>chefApi.conversations(),[]);
 const [activeId,setActiveId]=useState(null),[draft,setDraft]=useState("");
 const [toast,setToast]=useState(null);
 async function send(event){event.preventDefault();const active=activeId||(data.data||[])[0]?.id;if(!active)return;try{await chefApi.sendMessage(active,draft);setDraft("");await data.reload();setToast({message:"Message envoyé",type:"success"});}catch(error){setToast({message:apiError(error),type:"danger"});}}
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const rows=data.data||[], active=rows.find(r=>r.id===activeId)||rows[0];
 return <div className="chat-shell"><aside className="chat-list card">{rows.map(r=><button key={r.id} className={`chat-row ${active?.id===r.id?"active":""}`} onClick={()=>setActiveId(r.id)}><div className="chat-row-main"><strong>{r.title}</strong><small>{r.preview}</small></div></button>)}</aside>{active?<div className="chat-panel card"><div className="chat-header"><strong>{active.title}</strong></div><div className="chat-body">{active.messages?.map(m=><div key={m.id} className={`chat-bubble ${m.me?"mine":""}`}><strong>{m.sender}</strong><p>{m.text}</p></div>)}</div><form className="chat-composer" onSubmit={send}><input className="input" value={draft} onChange={e=>setDraft(e.target.value)} placeholder="Écrire un message..."/><button className="btn btn-primary">Envoyer</button></form></div>:<EmptyState message="Aucune conversation"/>}<Toast toast={toast}/></div>;
}

export function ChefNotifications(){
 const data=useFetch(()=>chefApi.notifications(),[]);
 const [toast,setToast]=useState(null);
 async function read(id){try{await chefApi.markNotificationRead(id);await data.reload();setToast({message:"Notification lue",type:"success"});}catch(error){setToast({message:apiError(error),type:"danger"});}}
 if(data.loading)return <Loader/>;
 if(data.error)return <ErrorState error={data.error} reload={data.reload}/>;
 const rows=data.data||[];
 return <><div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Type</th><th>Libellé</th><th>Date</th><th>Action</th></tr></thead><tbody>{rows.map(n=><tr key={n.id}><td>{n.type}</td><td className="cell-main"><strong>{n.title}</strong><small>{n.message}</small></td><td>{n.date?formatDate(n.date):"—"}</td><td><button className="btn btn-ghost btn-sm" disabled={n.read} onClick={()=>read(n.id)}>{n.read?"Lue":"Marquer comme lue"}</button></td></tr>)}</tbody></table></div>{rows.length===0&&<EmptyState message="Aucune notification"/>}</div><Toast toast={toast}/></>;
}
