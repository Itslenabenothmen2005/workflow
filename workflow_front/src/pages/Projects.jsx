import {useMemo,useState} from "react";
import {Icon} from "../components/Icon";
import {adminApi} from "../api";
import {useFetch,Loader,ErrorState,EmptyState} from "../hooks";
import {formatDate,statusClass,riskClass} from "../utils";
import {projectStatusLabel,riskLabel} from "../labels";

export default function Projects(){
 const [q,setQ]=useState(""),[status,setStatus]=useState("Tous"),[risk,setRisk]=useState("Tous");
 const [open,setOpen]=useState(false),[openClient,setOpenClient]=useState(false);
 const projects=useFetch(()=>adminApi.projects({size:100}),[]);
 const clients=useFetch(()=>adminApi.clients(),[]);
 const chefs=useFetch(()=>adminApi.chefs({size:100}),[]);
 const teams=useFetch(()=>adminApi.teams(),[]);
 const all=projects.data?.content||[];
 const list=useMemo(()=>all.filter(p=>(!q||`${p.name||""} ${p.client||""}`.toLowerCase().includes(q.toLowerCase()))&&(status==="Tous"||projectStatusLabel(p.status)===status)&&(risk==="Tous"||riskLabel(p.risk)===risk)),[all,q,status,risk]);

 async function updateStatus(id,status){try{await adminApi.changeProjectStatus(id,status);projects.reload();}catch(error){alert(error.message)}}

 async function submitProject(event){
  event.preventDefault();
  const form=new FormData(event.currentTarget);
  try{
   await adminApi.createProject({
    name:form.get("name"),
    description:form.get("description"),
    clientId:form.get("clientId")?Number(form.get("clientId")):null,
    chefId:form.get("chefId")?Number(form.get("chefId")):null,
    teamIds:form.get("teamId")?[Number(form.get("teamId"))]:[],
    progress:Number(form.get("progress")||0),
    start:form.get("start")||null,
    end:form.get("end")||null,
    status:form.get("status")||"A_FAIRE",
    risk:form.get("risk")||"FAIBLE"
   });
   setOpen(false);
   projects.reload();
  }catch(error){alert(error.message);}
 }

 async function submitClient(event){
  event.preventDefault();
  const form=new FormData(event.currentTarget);
  try{
   await adminApi.createClient({
    name:form.get("name"),
    sector:form.get("sector"),
    city:form.get("city")
   });
   setOpenClient(false);
   clients.reload();
  }catch(error){alert(error.message);}
 }

 if(projects.loading) return <Loader/>;
 if(projects.error) return <ErrorState error={projects.error} reload={projects.reload}/>;
 const clientList=clients.data||[], chefList=chefs.data?.content||[], teamList=teams.data||[];

 return <>
  <div className="toolbar"><div className="stat-pills"><button className={`stat-pill ${status==="Tous"?"active":""}`} onClick={()=>setStatus("Tous")}>Tous ({all.length})</button>{["A_FAIRE","EN_COURS","TERMINE"].map(s=><button key={s} className={`stat-pill ${status===projectStatusLabel(s)?"active":""}`} onClick={()=>setStatus(projectStatusLabel(s))}>{projectStatusLabel(s)} ({all.filter(p=>p.status===s).length})</button>)}</div><div className="filters"><div className="field"><div className="input-icon"><Icon name="search"/><input className="input search" value={q} onChange={e=>setQ(e.target.value)} placeholder="Rechercher..."/></div></div><select className="select" value={risk} onChange={e=>setRisk(e.target.value)}><option value="Tous">Tous les risques</option><option value="faible">Faible</option><option value="moyen">Moyen</option><option value="élevé">Élevé</option></select><button className="btn btn-ghost" onClick={()=>setOpenClient(true)}>Nouveau client</button><button className="btn btn-primary" onClick={()=>setOpen(true)}>Nouveau projet</button></div></div>
  <div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Projet</th><th>Client</th><th>Chef</th><th>Équipe</th><th>Échéance</th><th>Statut</th><th>Risque</th><th>Progression</th></tr></thead><tbody>{list.map(p=><tr key={p.id}><td className="cell-main"><strong>{p.name}</strong></td><td>{p.client||"—"}</td><td>{p.chef||"—"}</td><td>{p.team||"—"}</td><td>{p.end?formatDate(p.end):"—"}</td><td><select className="small-select" value={p.status} onChange={e=>updateStatus(p.id,e.target.value)}>{["A_FAIRE","EN_COURS","TERMINE"].map(s=><option key={s} value={s}>{projectStatusLabel(s)}</option>)}</select></td><td><span className={riskClass(riskLabel(p.risk))}>{riskLabel(p.risk)}</span></td><td><div className="prog-cell"><div className="progress"><i style={{"--v":`${p.progress||0}%`}}/></div><span>{p.progress||0}%</span></div></td></tr>)}</tbody></table></div>{list.length===0&&<EmptyState message="Aucun projet"/>}</div>

  {open&&<div className="modal-backdrop"><form className="modal-box" onSubmit={submitProject}><div className="modal-head"><h2>Créer un projet</h2><button type="button" className="btn-icon" onClick={()=>setOpen(false)}>×</button></div><div className="form-grid"><div className="field full"><label>Nom du projet</label><input className="input" name="name" required/></div><div className="field full"><label>Description</label><textarea className="textarea" name="description"/></div><div className="field"><label>Client</label><select className="select" name="clientId"><option value="">Sélectionner</option>{clientList.map(c=><option key={c.id} value={c.id}>{c.name}</option>)}</select></div><div className="field"><label>Chef de projet</label><select className="select" name="chefId"><option value="">Sélectionner</option>{chefList.map(c=><option key={c.id} value={c.id}>{c.name}</option>)}</select></div><div className="field"><label>Équipe</label><select className="select" name="teamId"><option value="">Sélectionner</option>{teamList.map(t=><option key={t.id} value={t.id}>{t.name}</option>)}</select></div><div className="field"><label>Statut</label><select className="select" name="status"><option value="A_FAIRE">À faire</option><option value="EN_COURS">En cours</option><option value="TERMINE">Terminé</option></select></div><div className="field"><label>Risque</label><select className="select" name="risk"><option value="FAIBLE">Faible</option><option value="MOYEN">Moyen</option><option value="ELEVE">Élevé</option></select></div><div className="field"><label>Progression (%)</label><input className="input" type="number" name="progress" defaultValue={0} min={0} max={100}/></div><div className="field"><label>Date de début</label><input className="input" type="date" name="start"/></div><div className="field"><label>Date de fin</label><input className="input" type="date" name="end"/></div></div><div className="modal-foot"><button type="button" className="btn btn-ghost" onClick={()=>setOpen(false)}>Annuler</button><button className="btn btn-primary">Créer le projet</button></div></form></div>}

  {openClient&&<div className="modal-backdrop"><form className="modal-box" onSubmit={submitClient}><div className="modal-head"><h2>Nouveau client</h2><button type="button" className="btn-icon" onClick={()=>setOpenClient(false)}>×</button></div><div className="form-grid"><div className="field full"><label>Nom du client</label><input className="input" name="name" required/></div><div className="field"><label>Secteur</label><input className="input" name="sector" placeholder="Ex: Santé, Industrie..."/></div><div className="field"><label>Ville</label><input className="input" name="city" placeholder="Ex: Tunis, Paris..."/></div></div><div className="modal-foot"><button type="button" className="btn btn-ghost" onClick={()=>setOpenClient(false)}>Annuler</button><button className="btn btn-primary">Créer le client</button></div></form></div>}
 </>
}
