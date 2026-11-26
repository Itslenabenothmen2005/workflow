import {useMemo,useState} from "react";
import {Icon} from "../components/Icon";
import {adminApi} from "../api";
import {useFetch,Loader,ErrorState,EmptyState} from "../hooks";
import {avatarStyle,initials,statusClass} from "../utils";

function Avatar({name}){return <span className="avatar" style={{"--size":"36px",...avatarStyle(name)}}>{initials(name)}</span>}

export default function Chiefs(){
 const [q,setQ]=useState(""),[status,setStatus]=useState("all");
 const [open,setOpen]=useState(false),[openTeam,setOpenTeam]=useState(false);
 const chefs=useFetch(()=>adminApi.chefs({size:100}),[]);
 const teams=useFetch(()=>adminApi.teams(),[]);
 const list=chefs.data?.content||[];
 const filtered=useMemo(()=>list.filter(c=>(!q||`${c.name||""} ${c.email||""}`.toLowerCase().includes(q.toLowerCase()))&&(status==="all"||(status==="active"&&c.status==="Actif")||(status==="inactive"&&c.status==="Inactif"))),[list,q,status]);

 async function toggle(c){try{await adminApi.setUserActive("chefs",c.id,c.status==="Inactif");chefs.reload();}catch(error){alert(error.message)}}

 async function submitChef(event){
  event.preventDefault();
  const form=new FormData(event.currentTarget);
  try{
   await adminApi.createChef({
    name:form.get("name"),
    email:form.get("email"),
    phone:form.get("phone"),
    teamId:form.get("teamId")?Number(form.get("teamId")):null,
    status:"Actif"
   });
   setOpen(false);
   chefs.reload();
  }catch(error){alert(error.message);}
 }

 async function submitTeam(event){
  event.preventDefault();
  const form=new FormData(event.currentTarget);
  try{
   await adminApi.createTeam({
    name:form.get("name"),
    description:form.get("description"),
    color:form.get("color")||"#7c5cff",
    chefId:form.get("chefId")?Number(form.get("chefId")):null
   });
   setOpenTeam(false);
   teams.reload();
   chefs.reload();
  }catch(error){alert(error.message);}
 }

 if(chefs.loading)return <Loader/>;
 if(chefs.error)return <ErrorState error={chefs.error} reload={chefs.reload}/>;
 const teamList=teams.data||[];

 return <>
  <div className="stat-pills"><button className={`stat-pill ${status==="all"?"active":""}`} onClick={()=>setStatus("all")}><strong>{list.length}</strong> chefs</button><button className={`stat-pill ${status==="active"?"active":""}`} onClick={()=>setStatus("active")}><strong>{list.filter(c=>c.status==="Actif").length}</strong> actifs</button><button className={`stat-pill ${status==="inactive"?"active":""}`} onClick={()=>setStatus("inactive")}><strong>{list.filter(c=>c.status==="Inactif").length}</strong> inactifs</button></div>
  <div className="toolbar"><div className="filters"><div className="field"><div className="input-icon"><Icon name="search"/><input className="input search" value={q} onChange={e=>setQ(e.target.value)} placeholder="Rechercher un chef..."/></div></div><button className="btn btn-ghost" onClick={()=>setOpenTeam(true)}>Nouvelle équipe</button><button className="btn btn-primary" onClick={()=>setOpen(true)}>Nouveau chef</button></div></div>
  <div className="card card-body flush"><div className="table-wrap"><table className="table responsive"><thead><tr><th>Nom</th><th>Équipe</th><th>Téléphone</th><th>Statut</th><th>Actions</th></tr></thead><tbody>{filtered.map(c=><tr key={c.id}><td className="cell-main"><div className="person"><Avatar name={c.name}/><div><strong>{c.name}</strong><small>{c.email}</small></div></div></td><td>{c.teamName||"—"}</td><td>{c.phone||"—"}</td><td><span className={statusClass(c.status)}>{c.status}</span></td><td className="actions"><button className="btn btn-ghost btn-sm" onClick={()=>toggle(c)}>{c.status==="Actif"?"Désactiver":"Activer"}</button></td></tr>)}</tbody></table></div>{filtered.length===0&&<EmptyState message="Aucun chef"/>}</div>

  {open&&<div className="modal-backdrop"><form className="modal-box" onSubmit={submitChef}><div className="modal-head"><h2>Nouveau chef d'équipe</h2><button type="button" className="btn-icon" onClick={()=>setOpen(false)}>×</button></div><div className="form-grid"><div className="field full"><label>Nom complet</label><input className="input" name="name" required placeholder="Ex: Jean Dupont"/></div><div className="field"><label>Email</label><input className="input" type="email" name="email" required placeholder="chef@entreprise.com"/></div><div className="field"><label>Téléphone</label><input className="input" name="phone" placeholder="+216 ..."/></div><div className="field full"><label>Équipe</label><select className="select" name="teamId"><option value="">Aucune</option>{teamList.map(t=><option key={t.id} value={t.id}>{t.name}</option>)}</select></div></div><div className="modal-foot"><button type="button" className="btn btn-ghost" onClick={()=>setOpen(false)}>Annuler</button><button className="btn btn-primary">Créer le chef</button></div></form></div>}

  {openTeam&&<div className="modal-backdrop"><form className="modal-box" onSubmit={submitTeam}><div className="modal-head"><h2>Nouvelle équipe</h2><button type="button" className="btn-icon" onClick={()=>setOpenTeam(false)}>×</button></div><div className="form-grid"><div className="field full"><label>Nom de l'équipe</label><input className="input" name="name" required placeholder="Ex: Équipe Web, Équipe Mobile..."/></div><div className="field full"><label>Description</label><textarea className="textarea" name="description"/></div><div className="field"><label>Couleur</label><input className="input" type="color" name="color" defaultValue="#7c5cff"/></div><div className="field"><label>Chef d'équipe</label><select className="select" name="chefId"><option value="">Sélectionner</option>{list.map(c=><option key={c.id} value={c.id}>{c.name}</option>)}</select></div></div><div className="modal-foot"><button type="button" className="btn btn-ghost" onClick={()=>setOpenTeam(false)}>Annuler</button><button className="btn btn-primary">Créer l'équipe</button></div></form></div>}
 </>
}
