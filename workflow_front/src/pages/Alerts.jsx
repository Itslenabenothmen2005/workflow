import {useMemo,useState} from "react";
import {Icon} from "../components/Icon";
import {adminApi} from "../api";
import {useFetch,Loader,ErrorState,EmptyState} from "../hooks";

export default function Alerts(){
 const [level,setLevel]=useState("all"),[search,setSearch]=useState(""),[type,setType]=useState("all");
 const alerts=useFetch(()=>adminApi.alerts({size:100}),[]);
 const all=alerts.data?.content||[];
 const filtered=useMemo(()=>all.filter(a=>(level==="all"||a.level?.toLowerCase()===level)&&(type==="all"||a.type?.toLowerCase()===type)&&(!search||`${a.title||""} ${a.description||""}`.toLowerCase().includes(search.toLowerCase()))),[all,level,type,search]);
 async function action(id,kind){try{if(kind==="read")await adminApi.markAlertRead(id);else await adminApi.archiveAlert(id);alerts.reload();}catch(error){alert(error.message)}}
 async function markAll(){try{await Promise.all(all.filter(a=>!a.read).map(a=>adminApi.markAlertRead(a.id)));alerts.reload();}catch(error){alert(error.message)}}
 if(alerts.loading)return <Loader/>;
 if(alerts.error)return <ErrorState error={alerts.error} reload={alerts.reload}/>;
 return <>
  <div className="toolbar alerts-toolbar"><div className="stat-pills">{[["all",`Toutes (${all.length})`],["urgent",`Urgentes (${all.filter(a=>a.level==="URGENT").length})`],["warning",`Avertissements (${all.filter(a=>a.level==="WARNING").length})`],["info",`Informations (${all.filter(a=>a.level==="INFO").length})`]].map(([v,l])=><button key={v} className={`stat-pill ${level===v?"active":""}`} onClick={()=>setLevel(v)}>{l}</button>)}</div><div className="filters alerts-filters"><div className="field compact-field"><div className="input-icon"><Icon name="search" size={18}/><input className="input alerts-search" value={search} onChange={e=>setSearch(e.target.value)} placeholder="Rechercher une alerte..."/></div></div><button className="btn btn-primary" onClick={markAll}>Marquer tout comme lu</button></div></div>
  <div className="stack-gap">{filtered.length===0?<EmptyState message="Aucune alerte"/>:filtered.map(a=>{const tone=a.level==="URGENT"?"danger":a.level==="WARNING"?"warn":"info";return <div className={`card card-pad ${!a.read?"unread":""}`} key={a.id}><div className="alert-row"><div className={`tone-ico tone-${tone}`}><Icon name={a.level==="URGENT"?"zap":"alert"} /></div><div className="alert-content"><strong>{a.title}</strong><p>{a.description}</p>{a.projectId&&<small>Projet : #{a.projectId}</small>}<small>{a.dateCreation}</small></div><div className="alert-actions">{!a.read&&<button className="btn btn-sm btn-ghost" onClick={()=>action(a.id,"read")}>Marquer comme lu</button>}<button className="btn btn-sm btn-ghost" onClick={()=>action(a.id,"archived")}>Archiver</button></div></div></div>})}</div>
 </>
}
