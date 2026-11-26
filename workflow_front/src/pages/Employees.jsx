import {useMemo,useState} from "react";
import {Icon} from "../components/Icon";
import {adminApi} from "../api";
import {useFetch,Loader,ErrorState,EmptyState} from "../hooks";
import {avatarStyle,initials,statusClass} from "../utils";
import {profileLabel} from "../labels";

function Avatar({name}){return <span className="avatar" style={{"--size":"36px",...avatarStyle(name)}}>{initials(name)}</span>}

export default function Employees(){
 const [q,setQ]=useState(""),[status,setStatus]=useState("all"),[teamId,setTeamId]=useState(""),[profile,setProfile]=useState("");
 const [open,setOpen]=useState(false);
 const employees=useFetch(()=>adminApi.employees({size:100,teamId:teamId||undefined,status:status==="all"?undefined:status==="active"?"ACTIF":"INACTIF",profile:profile||undefined}),[teamId,status,profile]);
 const teams=useFetch(()=>adminApi.teams(),[]);
 const list=employees.data?.content||[];
 const filtered=useMemo(()=>list.filter(e=>!q||`${e.name||""} ${e.email||""}`.toLowerCase().includes(q.toLowerCase())),[list,q]);

 async function toggle(e){try{await adminApi.setUserActive("employees",e.id,e.status==="Inactif");employees.reload();}catch(error){alert(error.message)}}

 async function submitEmployee(event){
  event.preventDefault();
  const form=new FormData(event.currentTarget);
  try{
   await adminApi.createEmployee({
    name:form.get("name"),
    email:form.get("email"),
    phone:form.get("phone"),
    teamId:form.get("teamId")?Number(form.get("teamId")):null,
    profile:form.get("profile")||"EMPLOYEE",
    role:form.get("profile")||"EMPLOYEE",
    status:"Actif"
   });
   setOpen(false);
   employees.reload();
  }catch(error){alert(error.message);}
 }

 if(employees.loading)return <Loader/>;
 if(employees.error)return <ErrorState error={employees.error} reload={employees.reload}/>;
 const teamList=teams.data||[];

 return <>
  <div className="stat-pills"><button className={`stat-pill ${status==="all"?"active":""}`} onClick={()=>setStatus("all")}><strong>{list.length}</strong> employees</button><button className={`stat-pill ${status==="active"?"active":""}`} onClick={()=>setStatus("active")}><strong>{list.filter(e=>e.status==="Actif").length}</strong> actifs</button><button className={`stat-pill ${status==="inactive"?"active":""}`} onClick={()=>setStatus("inactive")}><strong>{list.filter(e=>e.status==="Inactif").length}</strong> inactifs</button></div>
  <div className="toolbar"><div className="filters"><div className="field"><div className="input-icon"><Icon name="search"/><input className="input search" value={q} onChange={e=>setQ(e.target.value)} placeholder="Rechercher un employee..."/></div></div><select className="select" value={teamId} onChange={e=>setTeamId(e.target.value)}><option value="">Toutes les équipes</option>{teamList.map(t=><option key={t.id} value={t.id}>{t.name}</option>)}</select><select className="select" value={profile} onChange={e=>setProfile(e.target.value)}><option value="">Tous les profils</option><option value="EMPLOYEE">Salarié</option><option value="FREELANCE">Freelance</option><option value="STAGIAIRE">Stagiaire</option></select><button className="btn btn-primary" onClick={()=>setOpen(true)}>Nouvel employé</button></div></div>
  <div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Nom</th><th>Profil</th><th>Équipe</th><th>Statut</th><th>Actions</th></tr></thead><tbody>{filtered.map(e=><tr key={e.id}><td className="cell-main"><div className="person"><Avatar name={e.name}/><div><strong>{e.name}</strong><small>{e.email}</small></div></div></td><td><span className="badge badge-info">{profileLabel(e.profile)}</span></td><td>{e.teamName||"—"}</td><td><span className={statusClass(e.status)}>{e.status}</span></td><td className="actions"><button className="btn btn-ghost btn-sm" onClick={()=>toggle(e)}>{e.status==="Actif"?"Désactiver":"Activer"}</button></td></tr>)}</tbody></table></div>{filtered.length===0&&<EmptyState message="Aucun employé"/>}</div>

  {open&&<div className="modal-backdrop"><form className="modal-box" onSubmit={submitEmployee}><div className="modal-head"><h2>Nouvel employé</h2><button type="button" className="btn-icon" onClick={()=>setOpen(false)}>×</button></div><div className="form-grid"><div className="field full"><label>Nom complet</label><input className="input" name="name" required placeholder="Ex: Sarah Martin"/></div><div className="field"><label>Email</label><input className="input" type="email" name="email" required placeholder="employe@entreprise.com"/></div><div className="field"><label>Téléphone</label><input className="input" name="phone" placeholder="+216 ..."/></div><div className="field"><label>Profil / Type</label><select className="select" name="profile"><option value="EMPLOYEE">Salarié</option><option value="FREELANCE">Freelance</option><option value="STAGIAIRE">Stagiaire</option></select></div><div className="field full"><label>Équipe</label><select className="select" name="teamId"><option value="">Aucune</option>{teamList.map(t=><option key={t.id} value={t.id}>{t.name}</option>)}</select></div></div><div className="modal-foot"><button type="button" className="btn btn-ghost" onClick={()=>setOpen(false)}>Annuler</button><button className="btn btn-primary">Créer l'employé</button></div></form></div>}
 </>
}
