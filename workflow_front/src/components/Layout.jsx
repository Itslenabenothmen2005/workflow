import {useEffect,useMemo,useState} from "react";
import {Link,useLocation,useNavigate} from "react-router-dom";
import {Icon} from "./Icon";
import {adminApi,chefApi,employeeApi,messagingApi} from "../api";
import {useFetch} from "../hooks";
import {ago,avatarStyle,initials} from "../utils";
import {connectRealtime,disconnectRealtime,subscribeRealtime} from "../realtime";

function getSession() {
  try {
    const raw = localStorage.getItem("workflow_admin_session");
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

function getSessionRole() {
  const role = getSession()?.role;
  return role === "chef" || role === "employee" ? role : "admin";
}

function getEmployeeNotifications(employee) {
  return [];
}

const ADMIN_NAV = [
  {title:"Pilotage",items:[
    ["dashboard","Dashboard","/dashboard"],
    ["globe","Vue globale","/vue-globale"],
    ["chart","Statistiques","/statistiques"]
  ]},
  {title:"Organisation",items:[
    ["briefcase","Chefs","/chefs"],
    ["users","Employees","/employees"],
    ["layers","Équipes","/equipes"],
    ["folder","Projets","/projets"]
  ]},
  {title:"Suivi",items:[
    ["bell","Alertes","/alertes"],
    ["message","Messages","/messages"]
  ]},
  {title:"Compte",items:[["settings","Paramètres","/parametres"]]}
];

const CHEF_NAV = [
  {title:"Pilotage",items:[
    ["dashboard","Dashboard","/chef"],
    ["chart","Présences","/chef/presences"],
    ["folder","Projets","/chef/projets"]
  ]},
  {title:"Opérations",items:[
    ["users","Mon équipe","/chef/equipe"],
    ["check","Tâches","/chef/taches"],
    ["calendar","Réunions","/chef/reunions"],
    ["calendar","Congés","/chef/conges"]
  ]},
  {title:"Suivi",items:[
    ["bell","Notifications","/chef/notifications"],
    ["message","Messages","/chef/messages"],
    ["shield","Rapports","/chef/rapports"]
  ]},
  {title:"Paramètres",items:[["settings","Paramètres","/chef/parametres"]]}
];

const EMPLOYEE_NAV = [
  {title:"Mon activité",items:[
    ["dashboard","Dashboard","/employee"],
    ["folder","Mes projets","/employee/projets"],
    ["check","Mes tâches","/employee/taches"],
    ["calendar","Calendrier","/employee/calendrier"]
  ]},
  {title:"Vie d'équipe",items:[
    ["clock","Mes présences","/employee/presences"],
    ["calendar","Mes congés","/employee/conges"],
    ["shield","Mes rapports","/employee/rapports"],
    ["calendar","Mes réunions","/employee/reunions"],
    ["message","Messages","/employee/messages"]
  ]},
  {title:"Suivi",items:[
    ["bell","Notifications","/employee/notifications"]
  ]},
  {title:"Compte",items:[
    ["settings","Paramètres","/employee/parametres"]
  ]}
];

function Avatar({name,size=36}) {
  return <span className="avatar" style={{"--size":`${size}px`,...avatarStyle(name)}} aria-hidden="true">{initials(name)}</span>;
}

export function useAppSettings() {
  const sessionRole = getSessionRole();
  const session = getSession();
  const employee = null;
  const sessionUser = session?.user;
  const sessionProfile = sessionUser ? {
    name:[sessionUser.firstName,sessionUser.lastName].filter(Boolean).join(" ") || session?.email || "",
    email:sessionUser.email || session?.email || "",
    phone:sessionUser.telephone || "",
    role:sessionUser.role==="CHEF"?"Chef d'équipe":sessionUser.role==="CEO"?"Directeur général (CEO)":sessionUser.role==="STAGIAIRE"?"Stagiaire":sessionUser.role==="FREELANCE"?"Freelance":"Employé"
  } : null;
  const fallbackProfile = sessionProfile || (sessionRole === "chef" ? {
    name:"Chef",
    email:session?.email || "",
    phone:"",
    role:"Chef d'équipe"
  } : sessionRole === "employee" ? {
    name:employee?.name || "Employé",
    email:employee?.email || session?.email || "",
    phone:employee?.phone || "",
    role:employee?.profile || "Employé"
  } : {
    name:"CEO",
    email:session?.email || "",
    phone:"",
    role:"Directeur général (CEO)"
  });

  const [settings,setSettings]=useState(()=>{
    const saved = JSON.parse(localStorage.getItem("workflow_admin_settings")||"null");
    return saved || {
      theme:"dark",accent:"#7c5cff",density:"comfortable",
      profile:fallbackProfile,
      app:{company:"Atlas Numérique",timezone:"Africa/Tunis",lateThreshold:3}
    };
  });

  useEffect(()=>{
    setSettings(current => {
      const hasRealProfile = current.profile?.name && current.profile.name !== "CEO" && current.profile.name !== "Chef" && current.profile.name !== "Employé";
      if(hasRealProfile) return current;
      return {...current, profile: {...current.profile, ...fallbackProfile}};
    });
  }, [sessionRole]);

  useEffect(()=>{
    localStorage.setItem("workflow_admin_settings",JSON.stringify(settings));
    document.documentElement.dataset.theme=settings.theme==="light"?"light":"dark";
    document.documentElement.dataset.density=settings.density;
    document.documentElement.style.setProperty("--accent",settings.accent);
  },[settings]);

  return [settings,setSettings];
}

export default function Layout({title,subtitle,actions,children}) {
  const location=useLocation();
  const navigate=useNavigate();
  const [settings,setSettings]=useAppSettings();
  const [drawer,setDrawer]=useState(false);
  const [query,setQuery]=useState("");
  const [notifOpen,setNotifOpen]=useState(false);
  const [profileOpen,setProfileOpen]=useState(false);
  const role = getSessionRole();
  const adminChefs = useFetch(()=>role==="admin"?adminApi.chefs({size:100}):Promise.resolve({content:[]}),[role]);
  const adminEmployees = useFetch(()=>role==="admin"?adminApi.employees({size:100}):Promise.resolve({content:[]}),[role]);
  const adminProjects = useFetch(()=>role==="admin"?adminApi.projects({size:100}):Promise.resolve({content:[]}),[role]);
  const adminAlerts = useFetch(()=>role==="admin"?adminApi.alerts({size:100}):Promise.resolve({content:[]}),[role]);
  const roleNotifications = useFetch(
    ()=>role==="chef"?chefApi.notifications():role==="employee"?employeeApi.notifications():Promise.resolve([]),
    [role]
  );
  const unreadConversations = useFetch(()=>messagingApi.conversations().catch(()=>[]),[role,location.pathname]);

  useEffect(()=>{
    const session = getSession();
    if (session?.token) {
      connectRealtime(session.token);
    }
    const unsub = subscribeRealtime(frame => {
      if (frame.type === "NOTIFICATION_NEW") {
        roleNotifications.reload();
      } else if (frame.type === "MESSAGE_NEW" || frame.type === "CONVERSATION_NEW" || frame.type === "CONVERSATION_READ") {
        unreadConversations.reload();
      }
    });
    return () => { unsub(); };
  },[role]);

  useEffect(()=>{
    document.title = role === "employee" ? "Workflow Employé" : role === "chef" ? "Workflow Chef" : "Workflow Admin";
  },[role,location.pathname]);

  const NAV = role === "chef" ? CHEF_NAV : role === "employee" ? EMPLOYEE_NAV : ADMIN_NAV;

  const unread = role === "admin"
    ? (adminAlerts.data?.content||[]).filter(a => !a.read && !a.archived).length
    : (roleNotifications.data||[]).filter(n => !n.read).length;

  const unreadMessagesCount = useMemo(
    () => (unreadConversations.data || []).reduce((sum, c) => sum + (c.unread || 0), 0),
    [unreadConversations.data]
  );

  const results=useMemo(()=>{
    const q=query.trim().toLowerCase();
    if(!q) return [];
    const prefix = role === "chef" ? "/chef" : "";
    const index = role === "chef" ? [] : role === "employee" ? [] : [
      ...(adminChefs.data?.content||[]).map(c=>({name:c.name,sub:`Chef · équipe ${c.teamName||"—"}`,to:`/chefs?q=${encodeURIComponent(c.name)}`,icon:"briefcase"})),
      ...(adminEmployees.data?.content||[]).map(e=>({name:e.name,sub:`Employee · équipe ${e.teamName||"—"}`,to:`/employees?q=${encodeURIComponent(e.name)}`,icon:"user"})),
      ...(adminProjects.data?.content||[]).map(p=>({name:p.name,sub:`Projet · ${p.status?.toLowerCase()||"—"}`,to:`/projets?q=${encodeURIComponent(p.name)}`,icon:"folder"}))
    ];
    return index.filter(x=>x.name.toLowerCase().includes(q)).slice(0,7);
  },[query,role]);

  function logout(){
    disconnectRealtime();
    localStorage.removeItem("workflow_admin_session");
    navigate("/login");
  }

  async function markAllRead(){
    if (role === "admin") {
      await Promise.all((adminAlerts.data?.content||[]).filter(a=>!a.read).map(a=>adminApi.markAlertRead(a.id)));
      adminAlerts.reload();
    } else if (role === "chef") {
      await Promise.all((roleNotifications.data||[]).filter(n=>!n.read).map(n=>chefApi.markNotificationRead(n.id)));
      roleNotifications.reload();
    } else if (role === "employee") {
      await Promise.all((roleNotifications.data||[]).filter(n=>!n.read).map(n=>employeeApi.markNotificationRead(n.id)));
      roleNotifications.reload();
    }
    setNotifOpen(false);
  }

  const dashboardHome = role === "employee" ? "/employee" : role === "chef" ? "/chef" : "/dashboard";
  const profileRoute = role === "employee" ? "/employee/parametres" : role === "chef" ? "/chef/parametres" : "/parametres";
  const alertsRoute = role === "employee" ? "/employee/notifications" : role === "chef" ? "/chef/notifications" : "/alertes";
  const messagesRoute = role === "employee" ? "/employee/messages" : role === "chef" ? "/chef/messages" : "/messages";
  const notificationItems = role === "admin"
    ? (adminAlerts.data?.content||[]).filter(alert=>!alert.archived)
    : (roleNotifications.data||[]).filter(n=>!n.read);

  return <div className="app">
    <a className="skip-link" href="#main">Aller au contenu</a>

    <aside className={`sidebar ${drawer?"open":""}`}>
      <Link className="brand" to={dashboardHome} onClick={()=>setDrawer(false)}>
        <span className="brand-mark"><Icon name="target" size={24}/></span>
        <span className="brand-text"><strong>Cadran</strong><small>{role === "chef" ? "Espace chef" : role === "employee" ? "Espace employé" : "Espace administrateur"}</small></span>
      </Link>
      <nav className="nav" aria-label="Navigation principale">
        {NAV.map(group=><div key={group.title}>
          <p className="nav-title">{group.title}</p>
          {group.items.map(([icon,label,to])=><Link
            key={to} to={to} onClick={()=>setDrawer(false)}
            className="nav-link" aria-current={location.pathname===to?"page":undefined}>
            <Icon name={icon} size={20}/><span>{label}</span>
            {to === alertsRoute && unread>0 && <span className="nav-badge">{unread}</span>}
            {to === messagesRoute && unreadMessagesCount>0 && <span className="nav-badge">{unreadMessagesCount}</span>}
          </Link>)}
        </div>)}
      </nav>
      <div className="sidebar-foot">
        <div className="me"><Avatar name={settings.profile.name} size={38}/><div>
          <strong>{settings.profile.name}</strong><small>{settings.profile.role}</small>
        </div></div>
        <button className="nav-link nav-logout" onClick={logout}><Icon name="logout" size={20}/><span>Déconnexion</span></button>
      </div>
    </aside>

    {drawer && <div className="backdrop show" onClick={()=>setDrawer(false)}/>} 
    <div className="main">
      <header className="topbar">
        <button className="btn-icon menu-btn" onClick={()=>setDrawer(v=>!v)} aria-label="Ouvrir le menu"><Icon name="menu" size={22}/></button>
        <div className="gsearch">
          <label className="search"><span className="sr-only">Recherche globale</span><Icon name="search" size={18}/>
            <input value={query} onChange={e=>setQuery(e.target.value)} onKeyDown={e=>e.key==="Escape"&&setQuery("")}
              type="search" placeholder={role === "chef" ? "Rechercher un membre, un projet, une réunion…" : role === "employee" ? "Rechercher un projet, une tâche, une réunion…" : "Rechercher un chef, un projet, un employee…"} autoComplete="off"/>
          </label>
          <kbd>/</kbd>
          {query && <div className="gsearch-panel">
            {results.length ? results.map(r=><Link key={r.to+r.name} className="gsearch-item" to={r.to} onClick={()=>setQuery("")}>
              <span className="g-ico"><Icon name={r.icon} size={18}/></span><div><strong>{r.name}</strong><small>{r.sub}</small></div>
            </Link>) : <div className="gsearch-empty">Aucun résultat pour « {query} »</div>}
          </div>}
        </div>

        <div className="topbar-right">
          <div className="clock">{new Date().toLocaleString("fr-FR",{weekday:"short",day:"numeric",month:"short",hour:"2-digit",minute:"2-digit"})}</div>
          <div className="pop-wrap">
            <button className="btn-icon has-dot" onClick={()=>setNotifOpen(v=>!v)} aria-label="Notifications">
              <Icon name="bell" size={21}/>{unread>0&&<span className="dot"/>}
            </button>
            {notifOpen&&<div className="popover notif-panel">
              <div className="notif-head"><strong>Notifications</strong><button className="link" onClick={markAllRead}>Tout marquer comme lu</button></div>
              <div className="notif-list">{notificationItems.slice(0,5).map(item => {
                const isAlert = role === "admin";
                const title = item.title;
                const subtitleText = isAlert ? (item.dateCreation || "") : (item.message || item.date || "");
                const level = String(item.level||"").toLowerCase();
                const tone = level === "urgent" ? "danger" : level === "warning" ? "warn" : "info";
                return <Link className="notif-item" to={alertsRoute} key={item.id} onClick={()=>setNotifOpen(false)}>
                  <span className={`tone-ico tone-${tone}`}><Icon name={level==="urgent"?"zap":level==="warning"?"alert":"info"} size={18}/></span>
                  <div><p>{title}</p><small>{subtitleText}</small></div>
                </Link>;
              })}</div>
              <div className="notif-foot"><Link className="link" to={alertsRoute}>{role === "employee" ? "Voir toutes les notifications" : "Voir toutes les alertes"}</Link></div>
            </div>}
          </div>

          <div className="pop-wrap">
            <button className="profile-btn" onClick={()=>setProfileOpen(v=>!v)}>
              <Avatar name={settings.profile.name} size={32}/><span className="pname">{settings.profile.name}</span><Icon name="chevron-down" size={16}/>
            </button>
            {profileOpen&&<div className="popover">
              <Link className="menu-item" to={profileRoute}><Icon name="user" size={18}/>Mon profil</Link>
              <Link className="menu-item" to={`${profileRoute}#affichage`}><Icon name="sun" size={18}/>Préférences d'affichage</Link>
              <Link className="menu-item" to={alertsRoute}><Icon name="bell" size={18}/>{role === "employee" ? "Notifications" : "Alertes"}</Link>
              <div className="menu-sep"/>
              <button className="menu-item danger" onClick={logout}><Icon name="logout" size={18}/>Se déconnecter</button>
            </div>}
          </div>
        </div>
      </header>

      <main className="content" id="main" tabIndex="-1">
        <div className="page-head"><div><h1>{title}</h1>{subtitle&&<p>{subtitle}</p>}</div><div className="page-actions">{actions}</div></div>
        {children}
      </main>
    </div>
  </div>
}
