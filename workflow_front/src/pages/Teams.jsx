import {useMemo,useState} from "react";
import {Icon} from "../components/Icon";
import {adminApi} from "../api";
import {useFetch,Loader,ErrorState,EmptyState} from "../hooks";
import {avatarStyle,initials} from "../utils";

function Avatar({name}){return <span className="avatar" style={{"--size":"36px",...avatarStyle(name)}}>{initials(name)}</span>}

export default function Teams(){
 const [q,setQ]=useState("");
 const [openTeam,setOpenTeam]=useState(false);
 const teams=useFetch(()=>adminApi.teams(),[]);
 const chefs=useFetch(()=>adminApi.chefs({size:100}),[]);
 const teamList=teams.data||[];
 const chefList=chefs.data?.content||[];

 const filtered=useMemo(()=>teamList.filter(t=>
  !q||`${t.name||''} ${t.description||''} ${t.chefName||''}`.toLowerCase().includes(q.toLowerCase())
 ),[teamList,q]);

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
  }catch(error){alert(error.message);}
 }

 if(teams.loading)return <Loader/>;
 if(teams.error)return <ErrorState error={teams.error} reload={teams.reload}/>;

 return <>
  <div className="stat-pills">
   <button className="stat-pill active"><strong>{teamList.length}</strong> équipes</button>
  </div>

  <div className="toolbar"><div className="filters">
   <div className="field"><div className="input-icon"><Icon name="search"/><input className="input search" value={q} onChange={e=>setQ(e.target.value)} placeholder="Rechercher une équipe..."/></div></div>
   <button className="btn btn-primary" onClick={()=>setOpenTeam(true)}>Nouvelle équipe</button>
  </div></div>

  <div className="card card-body flush"><div className="table-wrap"><table className="table responsive">
   <thead><tr><th>Équipe</th><th>Chef</th><th>Membres</th><th>Description</th></tr></thead>
   <tbody>{filtered.map(t=><tr key={t.id}>
    <td className="cell-main"><div className="person">
     <span className="avatar" style={{"--size":"36px",background:t.color||"#7c5cff",color:"#fff"}}>{initials(t.name)}</span>
     <div><strong>{t.name}</strong></div>
    </div></td>
    <td>{t.chefName ? <div className="person"><Avatar name={t.chefName}/><div><strong>{t.chefName}</strong></div></div> : "—"}</td>
    <td><span className="badge">{t.memberCount} membre{t.memberCount!==1?"s":""}</span></td>
    <td>{t.description||"—"}</td>
   </tr>)}</tbody>
  </table></div>{filtered.length===0&&<EmptyState message="Aucune équipe"/>}</div>

  {openTeam&&<div className="modal-backdrop"><form className="modal-box" onSubmit={submitTeam}><div className="modal-head"><h2>Nouvelle équipe</h2><button type="button" className="btn-icon" onClick={()=>setOpenTeam(false)}>×</button></div><div className="form-grid"><div className="field full"><label>Nom de l'équipe</label><input className="input" name="name" required placeholder="Ex: Équipe Web, Équipe Mobile..."/></div><div className="field full"><label>Description</label><textarea className="textarea" name="description"/></div><div className="field"><label>Couleur</label><input className="input" type="color" name="color" defaultValue="#7c5cff"/></div><div className="field"><label>Chef d'équipe</label><select className="select" name="chefId"><option value="">Sélectionner</option>{chefList.map(c=><option key={c.id} value={c.id}>{c.name}</option>)}</select></div></div><div className="modal-foot"><button type="button" className="btn btn-ghost" onClick={()=>setOpenTeam(false)}>Annuler</button><button className="btn btn-primary">Créer l'équipe</button></div></form></div>}
 </>
}
