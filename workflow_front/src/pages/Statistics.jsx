import {LineChart,BarChart} from "../components/Charts";
import {Icon} from "../components/Icon";
import {adminApi} from "../api";
import {useFetch,Loader,ErrorState} from "../hooks";

export default function Statistics(){
 const stats=useFetch(()=>adminApi.statistics(),[]);
 const dashboard=useFetch(()=>adminApi.dashboard(),[]);
 if(stats.loading||dashboard.loading) return <Loader/>;
 if(stats.error) return <ErrorState error={stats.error} reload={stats.reload}/>;
 const s=stats.data||{};
 const d=dashboard.data||{};
 const punctuality=(s.total||[]).map((total,index)=>{
  if(!total) return 100;
  return Math.round(((total-(s.late?.[index]||0))/total)*100);
 });
 const productivitySeries=[{name:"Productivité",data:s.productivity||[],color:"var(--accent)"}];
 const punctualitySeries=[{name:"Ponctualité",data:punctuality,color:"var(--warn)"}];
 return <>
  <div className="grid grid-kpi">
   <div className="card card-pad kpi"><div className="kpi-ico tone-ok"><Icon name="check-circle"/></div><div className="kpi-value">{d.onTime||0}%</div><div className="kpi-foot">Taux de ponctualité</div></div>
   <div className="card card-pad kpi"><div className="kpi-ico tone-accent"><Icon name="trend-up"/></div><div className="kpi-value">{d.productivity||0}%</div><div className="kpi-foot">Productivité</div></div>
   <div className="card card-pad kpi"><div className="kpi-ico tone-warn"><Icon name="folder"/></div><div className="kpi-value">{d.projetsTotal||0}</div><div className="kpi-foot">Projets suivis</div></div>
   <div className="card card-pad kpi"><div className="kpi-ico tone-info"><Icon name="shield"/></div><div className="kpi-value">{d.health||0}%</div><div className="kpi-foot">Santé globale</div></div>
  </div>
  <h3 className="section-title">Évolution des projets</h3>
  <div className="grid cols-2">
   <div className="card card-pad">
    <div className="chart-container"><LineChart labels={s.months||[]} series={[{name:"Total",data:s.total||[],color:"var(--accent)"},{name:"Terminés",data:s.done||[],color:"var(--ok)"},{name:"En retard",data:s.late||[],color:"var(--danger)"}]}/></div>
   </div>
   <div className="card card-pad">
    <div className="chart-container"><BarChart labels={s.months||[]} series={[{name:"Actifs",data:s.active||[],color:"var(--info)"},{name:"Retards",data:s.late||[],color:"var(--danger)"}]}/></div>
   </div>
  </div>
  <h3 className="section-title">Productivité et respect des délais</h3>
  <div className="grid cols-2">
   <div className="card card-pad">
    <div className="chart-container">
     <LineChart labels={s.months||[]} series={productivitySeries} unit="%"/>
    </div>
   </div>
   <div className="card card-pad">
    <div className="chart-container">
     <LineChart labels={s.months||[]} series={punctualitySeries} unit="%"/>
    </div>
   </div>
  </div>
 </>
}
