import {DonutChart,SimpleBars} from "../components/Charts";
import {adminApi} from "../api";
import {useFetch,Loader,ErrorState} from "../hooks";

export default function Overview(){
 const projects=useFetch(()=>adminApi.projects({size:100}),[]);
 const chefs=useFetch(()=>adminApi.chefs({size:100}),[]);
 const employees=useFetch(()=>adminApi.employees({size:100}),[]);
 if(projects.loading||chefs.loading||employees.loading) return <Loader/>;
 if(projects.error) return <ErrorState error={projects.error} reload={projects.reload}/>;
 const ps=projects.data?.content||[], cs=chefs.data?.content||[], es=employees.data?.content||[];
 const task=ps.reduce((a,p)=>({done:a.done+(p.tasks?.done||0),doing:a.doing+(p.tasks?.doing||0),todo:a.todo+(p.tasks?.todo||0),late:a.late+(p.tasks?.late||0)}),{done:0,doing:0,todo:0,late:0});
 const teamMap=new Map();
 ps.forEach(p=>{if(p.teamId==null)return;const item=teamMap.get(p.teamId)||{label:p.team||`Équipe ${p.teamId}`,value:0,count:0,color:"#7c5cff"};item.value+=p.progress||0;item.count++;teamMap.set(p.teamId,item)});
 const teams=[...teamMap.values()].map(t=>({...t,value:t.count?Math.round(t.value/t.count):0}));
 return <>
  <div className="stat-pills"><span className="stat-pill"><strong>{ps.length}</strong> projets</span><span className="stat-pill"><strong>{teams.length}</strong> équipes</span><span className="stat-pill"><strong>{cs.length}</strong> chefs</span><span className="stat-pill"><strong>{es.length}</strong> employees</span></div>
  <div className="grid cols-2-1"><div className="card"><div className="card-head"><h2>Avancement par équipe</h2></div><div className="card-body"><SimpleBars items={teams}/></div></div><div className="card card-pad"><h2>Répartition des tâches</h2><DonutChart centerLabel="Tâches" items={[{label:"Terminées",value:task.done,color:"var(--ok)"},{label:"En cours",value:task.doing,color:"var(--info)"},{label:"À faire",value:task.todo,color:"var(--text-3)"},{label:"En retard",value:task.late,color:"var(--danger)"}]}/></div></div>
  <div className="card"><div className="card-head table-section-head"><h2>Détail par équipe</h2></div><div className="table-wrap"><table className="table responsive"><thead><tr><th>Équipe</th><th>Chefs</th><th>Employees</th><th>Projets</th><th>Avancement moyen</th></tr></thead><tbody>{teams.map((t,i)=><tr key={i}><td><span className="team-tag" style={{"--c":t.color}}>{t.label}</span></td><td>{cs.filter(c=>c.teamName===t.label).length}</td><td>{es.filter(e=>e.teamName===t.label).length}</td><td>{t.count}</td><td>{t.value}%</td></tr>)}</tbody></table></div></div>
 </>
}
