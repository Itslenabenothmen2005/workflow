import {useState} from "react";
import {Icon} from "../components/Icon";
import {HealthGauge,Sparkline,BarChart} from "../components/Charts";
import {adminApi} from "../api";
import {useFetch,Loader,ErrorState,EmptyState} from "../hooks";
import {ago,avatarStyle,initials,formatDate,riskClass,statusClass} from "../utils";
import {projectStatusLabel,riskLabel} from "../labels";

function Avatar({name,size=24}){return <span className="avatar" style={{"--size":`${size}px`,...avatarStyle(name)}}>{initials(name)}</span>}

export default function Dashboard(){
 const [collapsed,setCollapsed]=useState(false);
 const dashboard=useFetch(()=>adminApi.dashboard(),[]);
 const statistics=useFetch(()=>adminApi.statistics(),[]);
 const projects=useFetch(()=>adminApi.projects({size:100}),[]);
 const alerts=useFetch(()=>adminApi.alerts({size:5}),[]);
 if(dashboard.loading||statistics.loading||projects.loading||alerts.loading) return <Loader/>;
 if(dashboard.error) return <ErrorState error={dashboard.error} reload={dashboard.reload}/>;
 const d=dashboard.data;
 const stats=statistics.data;
 const all=projects.data?.content||[];
 const active=all.filter(p=>p.status==="EN_COURS");
 const termines=all.filter(p=>p.status==="TERMINE");
 const enRetard=all.filter(p=>p.status==="EN_RETARD"||p.delayDays>0);
 const risky=[...all].filter(p=>p.status!=="TERMINE").sort((a,b)=>(b.delayDays||0)-(a.delayDays||0));
 const alertItems=alerts.data?.content||[];
 return <>
  <div className="grid grid-kpi stack-gap">
   {[
    ["folder","Total projets",d.projetsTotal,"var(--accent)",stats?.total||[]],
    ["clock","Projets en cours",active.length,"var(--info)",stats?.active||[]],
    ["check-circle","Projets terminés",termines.length,"var(--ok)",stats?.done||[]],
    ["alert","Projets en retard",d.projetsEnRetard,"var(--danger)",stats?.late||[]]
   ].map(([icon,label,value,color,data])=><div className="card kpi" key={label}>
    <div className="kpi-top"><div className="kpi-ico" style={{color}}><Icon name={icon} size={24}/></div><div>{label}</div></div>
    <div className="kpi-value">{value}</div><div className="kpi-foot"><div className="trend flat">--</div><Sparkline data={data} color={color} labels={stats?.months||[]} name={label}/></div>
   </div>)}
  </div>
  <div className="dashboard-preview-wrap"><button className="btn btn-sm btn-ghost preview-collapse" onClick={()=>setCollapsed(v=>!v)}><Icon name={collapsed?"chevron-down":"chevron-up"} size={16}/>{collapsed?"Afficher l’aperçu":"Réduire l’aperçu"}</button>
   {!collapsed&&<div className="dashboard-preview">
    <div className="grid cols-2-1 stack-gap" style={{marginTop:"1.5rem"}}>
     <div className="card"><div className="card-head"><h3>Évolution des projets</h3></div><div className="card-body chart-box"><BarChart labels={stats?.months||[]} series={[{name:"Total",data:stats?.total||[],color:"var(--accent)"},{name:"Terminés",data:stats?.done||[],color:"var(--ok)"}]}/></div></div>
     <div className="card"><div className="card-head"><h3>Santé globale</h3></div><div className="card-body"><div className="health-center"><HealthGauge value={d.health}/></div><div className="list-main"><div className="list-item"><span>Respect des délais</span><strong>{d.onTime}%</strong></div><div className="list-item"><span>Projets achevés</span><strong>{termines.length} / {all.length}</strong></div><div className="list-item"><span>Productivité</span><strong>{d.productivity}%</strong></div></div></div></div>
    </div>
    <div className="grid cols-2-1 stack-gap" style={{marginTop:"1.5rem"}}>
     <div className="card"><div className="card-head"><h3>Activités récentes</h3></div><div className="card-body flush"><div className="feed"><ul>{d.activitesRecentes?.length?d.activitesRecentes.map(a=><li key={a.id}><span className={`tone-ico tone-${a.tone||"info"}`}><Icon name={a.icon||"info"} size={16}/></span><div className="list-main"><p>{a.text}</p><small>{a.meta}</small></div></li>):<li><EmptyState message="Aucune activité récente"/></li>}</ul></div></div></div>
     <div className="card"><div className="card-head"><h3>Alertes récentes</h3></div><div className="card-body flush"><div className="list-main">{alertItems.map(a=><div className="list-item" key={a.id}><span className={`tone-ico tone-${a.level==="URGENT"?"danger":a.level==="WARNING"?"warn":"info"}`}><Icon name={a.level==="URGENT"?"zap":"alert"} size={18}/></span><div className="list-main"><strong>{a.title}</strong><small>{a.dateCreation}</small></div></div>)}</div></div><div className="card-foot" style={{textAlign:"center"}}><a className="link" href="/alertes">Voir toutes les alertes</a></div></div>
    </div>
    <div className="card" style={{marginTop:"1.5rem"}}><div className="card-head"><h3>Risques de retard</h3></div><div className="table-wrap"><table className="table responsive"><thead><tr><th>Projet</th><th>Client</th><th>Chef</th><th>Échéance</th><th>Retard</th><th>Risque</th><th>Progression</th></tr></thead><tbody>{risky.slice(0,5).map(p=><tr key={p.id}><td data-label="Projet" className="cell-main"><strong>{p.name}</strong><div><span className={statusClass(projectStatusLabel(p.status))}>{projectStatusLabel(p.status)}</span></div></td><td>{p.client||"-"}</td><td>{p.chef?<div className="person"><Avatar name={p.chef}/><span>{p.chef}</span></div>:"-"}</td><td>{p.end?formatDate(p.end):"-"}</td><td>{p.delayDays>0?<span className="tone-danger">{p.delayDays} j</span>:"-"}</td><td><span className={riskClass(riskLabel(p.risk))}>{riskLabel(p.risk)}</span></td><td><div className="prog-cell"><div className="progress"><i style={{"--v":`${p.progress||0}%`}}/></div><span>{p.progress||0}%</span></div></td></tr>)}</tbody></table></div></div>
   </div>}
  </div>
 </>
}
