import {useCallback,useEffect,useState} from "react";

export function useFetch(loader, dependencies = []) {
  const [data,setData] = useState(null);
  const [loading,setLoading] = useState(true);
  const [error,setError] = useState(null);
  const reload=useCallback(async()=>{setLoading(true);setError(null);try{setData(await loader());}catch(e){setError(e);}finally{setLoading(false);};},dependencies);
  useEffect(()=>{reload();},[reload]);
  return {data,loading,error,reload,setData};
}

export function Loader(){return <div className="card card-pad"><strong>Chargement...</strong></div>}
export function ErrorState({error,reload}){return <div className="card card-pad"><strong>Impossible de charger les données</strong><p className="muted-p">{error?.message||"Erreur réseau"}</p>{reload&&<button className="btn btn-ghost" onClick={reload}>Réessayer</button>}</div>}
export function EmptyState({message="Aucune donnée"}){return <div className="card card-pad"><strong>{message}</strong></div>}
