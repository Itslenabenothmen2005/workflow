import {useEffect,useMemo,useRef,useState} from "react";
import {Link,useNavigate} from "react-router-dom";
import {Icon} from "../components/Icon";
import {API_URL} from "../api";
const SECTORS=["INFORMATIQUE","AUTRE"];

function frontRole(role) {
  if(role==="CHEF") return "chef";
  if(role==="EMPLOYEE"||role==="STAGIAIRE"||role==="FREELANCE") return "employee";
  return "admin";
}

function frontRoute(role) {
  if(role==="CHEF") return "/chef";
  if(role==="EMPLOYEE"||role==="STAGIAIRE"||role==="FREELANCE") return "/employee";
  return "/dashboard";
}

export default function Register() {
  const navigate=useNavigate();
  const [mode,setMode]=useState("CREATE");
  const [companies,setCompanies]=useState([]);
  const [loadingCompanies,setLoadingCompanies]=useState(true);
  const [loading,setLoading]=useState(false);
  const [show,setShow]=useState(false);
  const [showConfirmation,setShowConfirmation]=useState(false);
  const [success,setSuccess]=useState("");
  const [errors,setErrors]=useState({});
  const [form,setForm]=useState({
    firstName:"",lastName:"",username:"",email:"",telephone:"",
    dateNaissance:"",password:"",confirmation:"",
    nomEntreprise:"",secteurActivitee:"INFORMATIQUE",
    entrepriseId:"",typeProfil:"EMPLOYEE"
  });
  const refs=useRef({});

  useEffect(()=>{
    let ignore=false;
    fetch(`${API_URL}/api/entreprises/public`)
      .then(async response=>{
        if(!response.ok) throw new Error();
        return response.json();
      })
      .then(data=>{if(!ignore)setCompanies(Array.isArray(data)?data:[]);})
      .catch(()=>{if(!ignore)setCompanies([]);})
      .finally(()=>{if(!ignore)setLoadingCompanies(false);});
    return ()=>{ignore=true;};
  },[]);

  const passwordStrength=useMemo(()=>{
    let score=0;
    if(form.password.length>=8) score++;
    if(/[A-Z]/.test(form.password)&&/[a-z]/.test(form.password)) score++;
    if(/\d/.test(form.password)) score++;
    if(/[^A-Za-z0-9]/.test(form.password)) score++;
    return {score,label:["Très faible","Faible","Correct","Fort","Très fort"][score]};
  },[form.password]);

  function setField(field,value) {
    setForm(current=>({...current,[field]:value}));
    setErrors(current=>({...current,[field]:undefined}));
  }

  function focusFirst(nextErrors) {
    const first=Object.keys(nextErrors).find(key=>nextErrors[key]);
    if(first && refs.current[first]) refs.current[first].focus();
  }

  function validate() {
    const next={};
    if(!form.firstName.trim()) next.firstName="Le prénom est obligatoire.";
    if(!form.lastName.trim()) next.lastName="Le nom est obligatoire.";
    if(!form.username.trim()) next.username="Le nom d'utilisateur est obligatoire.";
    if(!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) next.email="Entrez une adresse e-mail valide.";
    if(form.password.length<8) next.password="Le mot de passe doit contenir au moins 8 caractères.";
    if(form.confirmation!==form.password) next.confirmation="Les mots de passe ne sont pas identiques.";
    if(!form.dateNaissance) next.dateNaissance="La date de naissance est obligatoire.";
    else if(new Date(`${form.dateNaissance}T00:00:00`)>=new Date()) next.dateNaissance="La date de naissance doit être dans le passé.";
    if(mode==="CREATE") {
      if(!form.nomEntreprise.trim()) next.nomEntreprise="Le nom de l'entreprise est obligatoire.";
      if(!form.secteurActivitee) next.secteurActivitee="Sélectionnez un secteur d'activité.";
    } else {
      if(!form.entrepriseId) next.entrepriseId="Sélectionnez une entreprise.";
      if(!["EMPLOYEE","STAGIAIRE","FREELANCE"].includes(form.typeProfil)) next.typeProfil="Sélectionnez un profil.";
    }
    setErrors(next);
    focusFirst(next);
    return Object.keys(next).length===0;
  }

  async function login(email,password) {
    const response=await fetch(`${API_URL}/api/auth/login`,{
      method:"POST",
      headers:{"Content-Type":"application/json"},
      body:JSON.stringify({email,password})
    });
    const data=await response.json().catch(()=>null);
    if(!response.ok||!data?.token) return null;
    return data;
  }

  function saveSession(data) {
    const sessionRole=frontRole(data.user?.role);
    const existingSettings=JSON.parse(localStorage.getItem("workflow_admin_settings")||"null")||{};
    const profile={
      name:`${data.user?.firstName||""} ${data.user?.lastName||""}`.trim(),
      email:data.user?.email||form.email.trim(),
      phone:form.telephone||"",
      role:data.user?.role==="CHEF"?"Chef d'équipe":data.user?.role==="CEO"?"Directeur général (CEO)":"Employé"
    };
    localStorage.setItem("workflow_admin_session",JSON.stringify({
      email:data.user?.email||form.email.trim(),role:sessionRole,token:data.token,user:data.user
    }));
    localStorage.setItem("workflow_admin_settings",JSON.stringify({
      ...existingSettings,profile,
      theme:existingSettings.theme||"dark",
      accent:existingSettings.accent||"#7c5cff",
      density:existingSettings.density||"comfortable",
      app:existingSettings.app||{company:form.nomEntreprise||"Atlas Numérique",timezone:"Africa/Tunis",lateThreshold:3}
    }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if(!validate()) return;
    setLoading(true);
    setErrors({});
    setSuccess("");
    const payload={
      username:form.username.trim(),
      email:form.email.trim().toLowerCase(),
      password:form.password,
      firstName:form.firstName.trim(),
      lastName:form.lastName.trim(),
      telephone:form.telephone.trim()||null,
      dateNaissance:form.dateNaissance,
      modeInscription:mode==="CREATE"?"CREER_ENTREPRISE":"REJOINDRE_ENTREPRISE",
      ...(mode==="CREATE"
        ? {nomEntreprise:form.nomEntreprise.trim(),secteurActivitee:form.secteurActivitee}
        : {entrepriseId:Number(form.entrepriseId),typeProfil:form.typeProfil})
    };
    try {
      const response=await fetch(`${API_URL}/api/auth/register`,{
        method:"POST",
        headers:{"Content-Type":"application/json"},
        body:JSON.stringify(payload)
      });
      const data=await response.json().catch(()=>({message:"Réponse invalide du serveur."}));
      if(!response.ok) {
        const serverErrors=data.errors||{};
        const normalized={
          email:serverErrors.email,
          username:serverErrors.username,
          password:serverErrors.password,
          nomEntreprise:serverErrors.nomEntreprise,
          secteurActivitee:serverErrors.secteurActivitee,
          entrepriseId:serverErrors.entrepriseId,
          typeProfil:serverErrors.typeProfil,
          firstName:serverErrors.firstName,
          lastName:serverErrors.lastName,
          dateNaissance:serverErrors.dateNaissance,
          _global:(response.status===409||response.status===400)&&!Object.values(serverErrors).some(Boolean)?data.message:undefined
        };
        setErrors(normalized);
        focusFirst(normalized);
        return;
      }
      let auth=data;
      if(!auth.token) auth=await login(payload.email,payload.password);
      if(auth?.token) {
        saveSession(auth);
        setSuccess("Compte créé. Redirection...");
        setTimeout(()=>navigate(frontRoute(auth.user?.role)),150);
      } else {
        setSuccess("Compte créé. Vous pouvez maintenant vous connecter.");
        setTimeout(()=>navigate("/login"),900);
      }
    } catch {
      setErrors({_global:"Impossible de contacter le serveur. Vérifiez que le backend est démarré."});
    } finally {
      setLoading(false);
    }
  }

  const fieldError=(name)=><>{errors[name]&&<p className="field-error" id={`${name}-error`}>{errors[name]}</p>}</>;

  return <div className="auth-page">
    <aside className="auth-side" aria-hidden="true">
      <div className="auth-rings"><i/><i/><i/></div>
      <div className="auth-side-top"><span className="brand-mark"><Icon name="target" size={24}/></span><strong>Cadran</strong></div>
      <div className="auth-side-mid"><h2>Créez votre espace de travail.</h2>
        <p>Rassemblez vos projets, vos équipes et vos collaborateurs dans une seule application.</p>
      </div>
      <div className="auth-stats"><div><strong>14</strong><span>Projets suivis</span></div><div><strong>28</strong><span>Collaborateurs</span></div><div><strong>96%</strong><span>Taux de livraison</span></div></div>
    </aside>
    <main className="auth-main"><div className="auth-card register-card">
      <div className="auth-brand-mobile"><span className="brand-mark"><Icon name="target" size={22}/></span><strong>Cadran</strong></div>
      <h1>Créer un compte</h1><p>Configurez votre accès à Cadran.</p>
      {errors._global&&<p className="form-error" role="alert">{errors._global}</p>}
      {success&&<p className="form-success" role="status">{success}</p>}
      <form onSubmit={handleSubmit} noValidate>
        <div className="field"><label>Mode d'inscription</label><div className="segmented register-mode" aria-label="Mode d'inscription">
          <button type="button" aria-pressed={mode==="CREATE"} className={mode==="CREATE"?"active":""} onClick={()=>setMode("CREATE")}>Créer mon entreprise</button>
          <button type="button" aria-pressed={mode==="JOIN"} className={mode==="JOIN"?"active":""} onClick={()=>setMode("JOIN")}>Rejoindre une entreprise</button>
        </div></div>

        {mode==="CREATE" ? <>
          <div className={`field ${errors.nomEntreprise?"has-error":""}`}><label htmlFor="nomEntreprise">Nom de l'entreprise</label><div className="input-icon"><Icon name="briefcase" size={18}/><input ref={element=>refs.current.nomEntreprise=element} id="nomEntreprise" className="input" value={form.nomEntreprise} onChange={event=>setField("nomEntreprise",event.target.value)} aria-invalid={!!errors.nomEntreprise} aria-describedby={errors.nomEntreprise?"nomEntreprise-error":undefined}/></div>{fieldError("nomEntreprise")}</div>
          <div className={`field ${errors.secteurActivitee?"has-error":""}`}><label htmlFor="secteurActivitee">Secteur d'activité</label><select ref={element=>refs.current.secteurActivitee=element} id="secteurActivitee" className="select" value={form.secteurActivitee} onChange={event=>setField("secteurActivitee",event.target.value)} aria-invalid={!!errors.secteurActivitee}>{SECTORS.map(sector=><option key={sector} value={sector}>{sector==="INFORMATIQUE"?"Informatique":"Autre"}</option>)}</select>{fieldError("secteurActivitee")}</div>
        </> : <>
          <div className={`field ${errors.entrepriseId?"has-error":""}`}><label htmlFor="entrepriseId">Entreprise</label><select ref={element=>refs.current.entrepriseId=element} id="entrepriseId" className="select" value={form.entrepriseId} onChange={event=>setField("entrepriseId",event.target.value)} disabled={loadingCompanies} aria-invalid={!!errors.entrepriseId}><option value="">Sélectionner une entreprise</option>{companies.map(company=><option key={company.id} value={company.id}>{company.nom}</option>)}</select>{loadingCompanies&&<p className="field-hint">Chargement des entreprises...</p>}{fieldError("entrepriseId")}</div>
          <div className={`field ${errors.typeProfil?"has-error":""}`}><label>Profil</label><div className="segmented profile-mode" aria-label="Profil"><button type="button" aria-pressed={form.typeProfil==="EMPLOYEE"} className={form.typeProfil==="EMPLOYEE"?"active":""} onClick={()=>setField("typeProfil","EMPLOYEE")}>Salarié</button><button type="button" aria-pressed={form.typeProfil==="STAGIAIRE"} className={form.typeProfil==="STAGIAIRE"?"active":""} onClick={()=>setField("typeProfil","STAGIAIRE")}>Stagiaire</button><button type="button" aria-pressed={form.typeProfil==="FREELANCE"} className={form.typeProfil==="FREELANCE"?"active":""} onClick={()=>setField("typeProfil","FREELANCE")}>Freelance</button></div>{fieldError("typeProfil")}</div>
        </>}

        <div className="register-grid">
          <div className={`field ${errors.firstName?"has-error":""}`}><label htmlFor="firstName">Prénom</label><input ref={element=>refs.current.firstName=element} id="firstName" className="input" value={form.firstName} onChange={event=>setField("firstName",event.target.value)} aria-invalid={!!errors.firstName} aria-describedby={errors.firstName?"firstName-error":undefined}/>{fieldError("firstName")}</div>
          <div className={`field ${errors.lastName?"has-error":""}`}><label htmlFor="lastName">Nom</label><input ref={element=>refs.current.lastName=element} id="lastName" className="input" value={form.lastName} onChange={event=>setField("lastName",event.target.value)} aria-invalid={!!errors.lastName} aria-describedby={errors.lastName?"lastName-error":undefined}/>{fieldError("lastName")}</div>
          <div className={`field ${errors.username?"has-error":""}`}><label htmlFor="username">Nom d'utilisateur</label><input ref={element=>refs.current.username=element} id="username" className="input" value={form.username} onChange={event=>setField("username",event.target.value)} aria-invalid={!!errors.username} aria-describedby={errors.username?"username-error":undefined}/>{fieldError("username")}</div>
          <div className={`field ${errors.email?"has-error":""}`}><label htmlFor="register-email">Adresse e-mail</label><input ref={element=>refs.current.email=element} id="register-email" className="input" type="email" value={form.email} onChange={event=>setField("email",event.target.value)} aria-invalid={!!errors.email} aria-describedby={errors.email?"email-error":undefined}/>{fieldError("email")}</div>
          <div className="field"><label htmlFor="telephone">Téléphone (optionnel)</label><input id="telephone" className="input" type="tel" value={form.telephone} onChange={event=>setField("telephone",event.target.value)} /></div>
          <div className={`field ${errors.dateNaissance?"has-error":""}`}><label htmlFor="dateNaissance">Date de naissance</label><input ref={element=>refs.current.dateNaissance=element} id="dateNaissance" className="input" type="date" max={new Date().toISOString().slice(0,10)} value={form.dateNaissance} onChange={event=>setField("dateNaissance",event.target.value)} aria-invalid={!!errors.dateNaissance} aria-describedby={errors.dateNaissance?"dateNaissance-error":undefined}/>{fieldError("dateNaissance")}</div>
          <div className={`field ${errors.password?"has-error":""}`}><label htmlFor="register-password">Mot de passe</label><div className="input-icon"><Icon name="lock" size={18}/><input ref={element=>refs.current.password=element} id="register-password" className="input" type={show?"text":"password"} value={form.password} onChange={event=>setField("password",event.target.value)} aria-invalid={!!errors.password} aria-describedby={errors.password?"password-error":"password-strength"} /><button type="button" className="btn-icon eye" aria-label={show?"Masquer le mot de passe":"Afficher le mot de passe"} onClick={()=>setShow(value=>!value)}><Icon name={show?"eye-off":"eye"} size={18}/></button></div><div className={`password-strength strength-${passwordStrength.score}`} id="password-strength"><i/><i/><i/><i/><span>{form.password?passwordStrength.label:"8 caractères minimum"}</span></div>{fieldError("password")}</div>
          <div className={`field ${errors.confirmation?"has-error":""}`}><label htmlFor="confirmation">Confirmation</label><div className="input-icon"><Icon name="lock" size={18}/><input ref={element=>refs.current.confirmation=element} id="confirmation" className="input" type={showConfirmation?"text":"password"} value={form.confirmation} onChange={event=>setField("confirmation",event.target.value)} aria-invalid={!!errors.confirmation} aria-describedby={errors.confirmation?"confirmation-error":undefined}/><button type="button" className="btn-icon eye" aria-label={showConfirmation?"Masquer la confirmation":"Afficher la confirmation"} onClick={()=>setShowConfirmation(value=>!value)}><Icon name={showConfirmation?"eye-off":"eye"} size={18}/></button></div>{fieldError("confirmation")}</div>
        </div>
        <button type="submit" className="btn btn-primary btn-block" disabled={loading}>{loading?"Création en cours...":"Créer mon compte"}</button>
        <p className="auth-hint"><Link className="link" to="/login">Déjà un compte ? Se connecter</Link></p>
      </form>
    </div></main>
  </div>
}
