import {useRef,useState} from "react";
import {Link} from "react-router-dom";
import {useNavigate} from "react-router-dom";
import {Icon} from "../components/Icon";
import {API_URL} from "../api";

function frontRole(role) {
  if(role === "CHEF") return "chef";
  if(role === "EMPLOYEE" || role === "STAGIAIRE" || role === "FREELANCE") return "employee";
  return "admin";
}

function roleLabel(role) {
  if(role === "CHEF") return "Chef d'équipe";
  if(role === "STAGIAIRE") return "Stagiaire";
  if(role === "FREELANCE") return "Freelance";
  if(role === "EMPLOYEE") return "Employé";
  return "Directeur général (CEO)";
}

function frontRoute(role) {
  if(role === "CHEF") return "/chef";
  if(role === "EMPLOYEE" || role === "STAGIAIRE" || role === "FREELANCE") return "/employee";
  return "/dashboard";
}

export default function Login() {
  const navigate=useNavigate();
  const [email,setEmail]=useState("");
  const [password,setPassword]=useState("");
  const [role,setRole]=useState("admin");
  const [show,setShow]=useState(false);
  const [errors,setErrors]=useState({});
  const [loading,setLoading]=useState(false);
  const emailRef=useRef(null);
  const passwordRef=useRef(null);

  const submit=async e=>{
    e.preventDefault();
    const next={};
    if(!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) next.email="Entrez une adresse e-mail valide.";
    if(password.length<8) next.password="Le mot de passe doit contenir au moins 8 caractères.";
    if(Object.keys(next).length) {
      setErrors(next);
      (next.email ? emailRef : passwordRef).current?.focus();
      return;
    }
    setLoading(true);
    setErrors({});
    try {
      const response=await fetch(`${API_URL}/api/auth/login`,{
        method:"POST",
        headers:{"Content-Type":"application/json"},
        body:JSON.stringify({email:email.trim(),password})
      });
      const data=await response.json().catch(()=>({message:"Réponse invalide du serveur."}));
      if(!response.ok) {
        const serverErrors=data.errors||{};
        setErrors({...serverErrors,email:serverErrors.email||(!serverErrors.password&&!serverErrors.request&&data.message?data.message:undefined),password:serverErrors.password});
        (serverErrors.email || response.status!==403 ? emailRef : passwordRef).current?.focus();
        return;
      }
      const sessionRole=frontRole(data.user?.role);
      const existingSettings=JSON.parse(localStorage.getItem("workflow_admin_settings")||"null")||{};
      const profile={
        name:[data.user?.firstName,data.user?.lastName].filter(Boolean).join(" "),
        email:data.user?.email||email.trim(),
        phone:"",
        role:roleLabel(data.user?.role)
      };
      localStorage.setItem("workflow_admin_session",JSON.stringify({
        email:data.user?.email||email.trim(),role:sessionRole,token:data.token,user:data.user
      }));
      localStorage.setItem("workflow_admin_settings",JSON.stringify({
        ...existingSettings,profile,
        theme:existingSettings.theme||"dark",
        accent:existingSettings.accent||"#7c5cff",
        density:existingSettings.density||"comfortable",
        app:existingSettings.app||{company:"Atlas Numérique",timezone:"Africa/Tunis",lateThreshold:3}
      }));
      navigate(frontRoute(data.user?.role));
    } catch {
      setErrors({password:"Impossible de contacter le serveur. Vérifiez que le backend est démarré."});
      passwordRef.current?.focus();
    } finally {
      setLoading(false);
    }
  };

  return <div className="auth-page">
    <aside className="auth-side" aria-hidden="true">
      <div className="auth-rings"><i/><i/><i/></div>
      <div className="auth-side-top"><span className="brand-mark"><Icon name="target" size={24}/></span><strong>Cadran</strong></div>
      <div className="auth-side-mid"><h2>Toute votre entreprise, en un seul écran.</h2>
        <p>Projets, équipes et performance : pilotez Atlas Numérique avec une vue claire sur ce qui compte vraiment aujourd'hui.</p>
      </div>
      <div className="auth-stats"><div><strong>14</strong><span>Projets suivis</span></div><div><strong>28</strong><span>Collaborateurs</span></div><div><strong>96%</strong><span>Taux de livraison</span></div></div>
    </aside>
    <main className="auth-main"><div className="auth-card">
      <div className="auth-brand-mobile"><span className="brand-mark"><Icon name="target" size={22}/></span><strong>Cadran</strong></div>
      <h1>Bon retour</h1><p>Connectez-vous à votre espace.</p>
      <form onSubmit={submit} noValidate>
        <div className="field"><label>Rôle</label><div className="segmented" aria-label="Choix du rôle">
          <button type="button" aria-pressed={role === "admin"} className={role === "admin" ? "active" : ""} onClick={()=>setRole("admin")}>CEO</button>
          <button type="button" aria-pressed={role === "chef"} className={role === "chef" ? "active" : ""} onClick={()=>setRole("chef")}>Chef</button>
          <button type="button" aria-pressed={role === "employee"} className={role === "employee" ? "active" : ""} onClick={()=>setRole("employee")}>Employé</button>
        </div></div>
        <div className={`field ${errors.email?"has-error":""}`}><label htmlFor="login-email">Adresse e-mail</label><div className="input-icon"><Icon name="mail" size={18}/><input ref={emailRef} id="login-email" className="input" type="email" value={email} onChange={e=>setEmail(e.target.value)} placeholder="vous@entreprise.tn" aria-invalid={!!errors.email} aria-describedby={errors.email?"login-email-error":undefined}/></div>{errors.email&&<p id="login-email-error" className="field-error">{errors.email}</p>}</div>
        <div className={`field ${errors.password?"has-error":""}`}><label htmlFor="login-password">Mot de passe</label><div className="input-icon"><Icon name="lock" size={18}/><input ref={passwordRef} id="login-password" className="input" type={show?"text":"password"} value={password} onChange={e=>setPassword(e.target.value)} placeholder="••••••••" aria-invalid={!!errors.password} aria-describedby={errors.password?"login-password-error":undefined}/><button type="button" className="btn-icon eye" aria-label={show?"Masquer le mot de passe":"Afficher le mot de passe"} onClick={()=>setShow(v=>!v)}><Icon name={show?"eye-off":"eye"} size={18}/></button></div>{errors.password&&<p id="login-password-error" className="field-error">{errors.password}</p>}</div>
        <div className="auth-row"><label className="check"><input type="checkbox" defaultChecked/><span>Se souvenir de moi</span></label><button type="button" className="link" onClick={()=>alert("Fonction de démonstration")}>Mot de passe oublié ?</button></div>
        <button type="submit" className="btn btn-primary btn-block" disabled={loading}>{loading?"Connexion en cours...":"Se connecter"}</button>
        <p className="auth-hint"><Link className="link" to="/inscription">Pas encore de compte ? S'inscrire</Link></p>
      </form>
      <p className="auth-foot">© 2026 Atlas Numérique — Espace {role === "chef" ? "Chef" : "Administrateur"}</p>
    </div></main>
  </div>
}
