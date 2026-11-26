import {useEffect,useMemo,useRef,useState} from "react";
import {Icon} from "../components/Icon";
import {getSession,messagingApi} from "../api";
import {Loader,ErrorState,EmptyState} from "../hooks";
import {avatarStyle,initials} from "../utils";
import {getOnlineUserIds,isRealtimeConnected,sendRealtime,subscribeRealtime} from "../realtime";

function Avatar({name,size=36,online=false}) {
  return <span className="avatar-wrap">
    <span className="avatar" style={{"--size":`${size}px`,...avatarStyle(name)}}>{initials(name)}</span>
    {online && <span className="online-dot" title="En ligne"/>}
  </span>;
}

function formatMessageTime(iso) {
  if (!iso) return "";
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return "";
  const now = new Date();
  const sameDay = date.toDateString() === now.toDateString();
  if (sameDay) {
    return date.toLocaleTimeString("fr-FR", {hour:"2-digit", minute:"2-digit"});
  }
  return date.toLocaleString("fr-FR", {day:"2-digit", month:"short", hour:"2-digit", minute:"2-digit"});
}

function roleBadgeLabel(role) {
  if (role === "CEO") return "CEO";
  if (role === "CHEF") return "Chef";
  if (role === "STAGIAIRE") return "Stagiaire";
  if (role === "FREELANCE") return "Freelance";
  return "Employé";
}

export default function Messages() {
  const session = getSession();
  const currentUserId = session?.user?.id;

  const [conversations, setConversations] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [activeId, setActiveId] = useState(null);
  const [search, setSearch] = useState("");
  const [draft, setDraft] = useState("");
  const [sending, setSending] = useState(false);
  const [wsConnected, setWsConnected] = useState(() => isRealtimeConnected());
  const [onlineIds, setOnlineIds] = useState(() => getOnlineUserIds());
  const [typingByConv, setTypingByConv] = useState({});
  const [contactsOpen, setContactsOpen] = useState(false);
  const [contacts, setContacts] = useState([]);
  const [contactSearch, setContactSearch] = useState("");
  const [contactsLoading, setContactsLoading] = useState(false);
  const [toast, setToast] = useState(null);

  const activeIdRef = useRef(activeId);
  activeIdRef.current = activeId;
  const chatBodyRef = useRef(null);
  const typingStopTimer = useRef(null);
  const isTypingRef = useRef(false);

  function pushToast(message, type="success") {
    setToast({message, type});
    window.setTimeout(() => setToast(null), 2600);
  }

  async function loadConversations(silent=false) {
    if (!silent) {
      setLoading(true);
      setError(null);
    }
    try {
      const list = await messagingApi.conversations();
      setConversations(list || []);
      if (list && list.length > 0 && !activeIdRef.current) {
        setActiveId(list[0].id);
      }
    } catch (e) {
      if (!silent) setError(e);
    } finally {
      if (!silent) setLoading(false);
    }
  }

  useEffect(() => {
    loadConversations(false);
  }, []);

  useEffect(() => {
    const unsubscribe = subscribeRealtime(frame => {
      if (frame.type === "WS_STATUS") {
        setWsConnected(!!frame.payload?.connected);
      } else if (frame.type === "CONNECTED") {
        setWsConnected(true);
        setOnlineIds(new Set(frame.payload?.onlineUserIds || []));
      } else if (frame.type === "USER_ONLINE" && frame.payload?.userId != null) {
        setOnlineIds(prev => new Set(prev).add(frame.payload.userId));
      } else if (frame.type === "USER_OFFLINE" && frame.payload?.userId != null) {
        setOnlineIds(prev => {
          const next = new Set(prev);
          next.delete(frame.payload.userId);
          return next;
        });
      } else if (frame.type === "CONVERSATION_NEW" && frame.payload) {
        const conv = frame.payload;
        setConversations(prev => prev.some(c => c.id === conv.id) ? prev : [conv, ...prev]);
      } else if (frame.type === "CONVERSATION_READ" && frame.payload?.conversationId != null) {
        const cid = frame.payload.conversationId;
        setConversations(prev => prev.map(c => c.id === cid ? {...c, unread: 0} : c));
      } else if (frame.type === "TYPING" && frame.payload) {
        const {conversationId, userId, userName, typing} = frame.payload;
        if (userId === currentUserId) return;
        setTypingByConv(prev => {
          const current = {...(prev[conversationId] || {})};
          if (typing) current[userId] = userName;
          else delete current[userId];
          return {...prev, [conversationId]: current};
        });
      } else if (frame.type === "MESSAGE_NEW" && frame.payload) {
        const msg = frame.payload;
        const isCurrentActive = activeIdRef.current === msg.conversationId;
        let found = false;

        setConversations(prev => {
          const updated = prev.map(c => {
            if (c.id !== msg.conversationId) return c;
            found = true;
            const existingMessages = c.messages || [];
            if (existingMessages.some(m => m.id === msg.id)) {
              return c;
            }
            const nextMessages = [...existingMessages, msg];
            const nextUnread = msg.me || isCurrentActive ? 0 : (c.unread || 0) + 1;
            return {
              ...c,
              preview: msg.text,
              lastActivity: msg.time,
              unread: nextUnread,
              messages: nextMessages
            };
          });
          return [...updated].sort((a, b) => new Date(b.lastActivity || 0) - new Date(a.lastActivity || 0));
        });

        setTypingByConv(prev => {
          if (!prev[msg.conversationId]) return prev;
          const copy = {...prev[msg.conversationId]};
          delete copy[msg.senderId];
          return {...prev, [msg.conversationId]: copy};
        });

        if (!found) {
          loadConversations(true);
        } else if (isCurrentActive && !msg.me) {
          markConversationRead(msg.conversationId);
        }
      }
    });
    return unsubscribe;
  }, [currentUserId]);

  const active = useMemo(
    () => conversations.find(c => c.id === activeId) || conversations[0] || null,
    [conversations, activeId]
  );

  useEffect(() => {
    if (active && active.id !== activeId) {
      setActiveId(active.id);
    }
  }, [active, activeId]);

  useEffect(() => {
    if (active && active.unread > 0) {
      markConversationRead(active.id);
    }
  }, [active?.id]);

  useEffect(() => {
    if (chatBodyRef.current) {
      chatBodyRef.current.scrollTop = chatBodyRef.current.scrollHeight;
    }
  }, [active?.id, active?.messages?.length]);

  async function markConversationRead(conversationId) {
    setConversations(prev => prev.map(c => c.id === conversationId ? {...c, unread: 0} : c));
    if (!sendRealtime("MARK_READ", {conversationId})) {
      try {
        await messagingApi.markRead(conversationId);
      } catch {
        // Ignore silent read error
      }
    }
  }

  function handleDraftChange(value) {
    setDraft(value);
    if (!active) return;

    if (value.trim() && !isTypingRef.current) {
      isTypingRef.current = true;
      sendRealtime("TYPING", {conversationId: active.id, typing: true});
    }
    if (typingStopTimer.current) {
      window.clearTimeout(typingStopTimer.current);
    }
    typingStopTimer.current = window.setTimeout(() => {
      if (isTypingRef.current && active) {
        isTypingRef.current = false;
        sendRealtime("TYPING", {conversationId: active.id, typing: false});
      }
    }, 1500);
  }

  async function handleSend(event) {
    event.preventDefault();
    const text = draft.trim();
    if (!active || !text || sending) return;

    if (typingStopTimer.current) {
      window.clearTimeout(typingStopTimer.current);
    }
    if (isTypingRef.current) {
      isTypingRef.current = false;
      sendRealtime("TYPING", {conversationId: active.id, typing: false});
    }

    setDraft("");
    const sentViaWs = sendRealtime("SEND_MESSAGE", {conversationId: active.id, text});
    if (sentViaWs) {
      return;
    }

    setSending(true);
    try {
      const created = await messagingApi.sendMessage(active.id, text);
      setConversations(prev => prev.map(c => {
        if (c.id !== active.id) return c;
        const msgs = c.messages || [];
        if (msgs.some(m => m.id === created.id)) return c;
        return {
          ...c,
          preview: created.text,
          lastActivity: created.time,
          unread: 0,
          messages: [...msgs, created]
        };
      }));
    } catch (error) {
      setDraft(text);
      pushToast(error?.message || "Impossible d'envoyer le message.", "danger");
    } finally {
      setSending(false);
    }
  }

  async function openNewChatModal() {
    setContactsOpen(true);
    setContactSearch("");
    setContactsLoading(true);
    try {
      const list = await messagingApi.contacts();
      setContacts(list || []);
    } catch (error) {
      pushToast(error?.message || "Impossible de charger les contacts.", "danger");
    } finally {
      setContactsLoading(false);
    }
  }

  async function startDirectConversation(recipient) {
    try {
      const conv = await messagingApi.openDirect(recipient.id);
      setConversations(prev => {
        const exists = prev.some(c => c.id === conv.id);
        return exists ? prev.map(c => c.id === conv.id ? conv : c) : [conv, ...prev];
      });
      setActiveId(conv.id);
      setContactsOpen(false);
    } catch (error) {
      pushToast(error?.message || "Impossible d'ouvrir la discussion.", "danger");
    }
  }

  function isConversationOnline(conv) {
    if (!conv?.memberDetails?.length) return false;
    return conv.memberDetails.some(m => m.id !== currentUserId && (onlineIds.has(m.id) || m.online));
  }

  function otherParticipant(conv) {
    return (conv?.memberDetails || []).find(m => m.id !== currentUserId) || null;
  }

  const filteredConversations = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return conversations;
    return conversations.filter(c =>
      `${c.title || ""} ${c.preview || ""}`.toLowerCase().includes(q)
    );
  }, [conversations, search]);

  const filteredContacts = useMemo(() => {
    const q = contactSearch.trim().toLowerCase();
    if (!q) return contacts;
    return contacts.filter(u =>
      `${u.name || ""} ${u.email || ""} ${u.teamName || ""}`.toLowerCase().includes(q)
    );
  }, [contacts, contactSearch]);

  if (loading) return <Loader/>;
  if (error) return <ErrorState error={error} reload={() => loadConversations(false)}/>;

  const activeOther = active?.type === "DIRECTE" ? otherParticipant(active) : null;
  const activeOnlineCount = (active?.memberDetails || []).filter(m => m.id !== currentUserId && (onlineIds.has(m.id) || m.online)).length;
  const activeTypers = active ? Object.values(typingByConv[active.id] || {}) : [];

  return <>
    <div className="chat-shell employee-chat-shell">
      <aside className="chat-list card">
        <div className="chat-list-head">
          <div>
            <strong>Discussions</strong>
            <small className="chat-ws-status">
              <span className={`ws-dot ${wsConnected ? "online" : ""}`}/>
              {wsConnected ? "Temps réel actif" : "Reconnexion..."}
            </small>
          </div>
          <button type="button" className="btn btn-primary btn-sm" onClick={openNewChatModal}>
            <Icon name="plus" size={16}/>Nouveau
          </button>
        </div>

        <div className="chat-search-box">
          <div className="input-icon">
            <Icon name="search" size={16}/>
            <input
              className="input"
              value={search}
              onChange={e => setSearch(e.target.value)}
              placeholder="Rechercher une discussion..."
            />
          </div>
        </div>

        <div className="chat-list-items">
          {filteredConversations.length === 0 ? (
            <p className="chat-empty-hint">Aucune conversation trouvée.</p>
          ) : filteredConversations.map(c => {
            const isActive = active?.id === c.id;
            const online = isConversationOnline(c);
            return <button
              key={c.id}
              type="button"
              className={`chat-row ${isActive ? "active" : ""}`}
              onClick={() => setActiveId(c.id)}
            >
              <Avatar name={c.title} size={36} online={c.type === "DIRECTE" && online}/>
              <div className="chat-row-main">
                <div className="chat-row-top">
                  <strong>{c.title}</strong>
                  <small>{formatMessageTime(c.lastActivity)}</small>
                </div>
                <div className="chat-row-bottom">
                  <small className="chat-preview">{c.preview}</small>
                  {c.unread > 0 && <span className="chat-badge">{c.unread}</span>}
                </div>
              </div>
            </button>;
          })}
        </div>
      </aside>

      {active ? <div className="chat-panel card">
        <div className="chat-header">
          <div className="person">
            <Avatar name={active.title} size={38} online={active.type === "DIRECTE" && isConversationOnline(active)}/>
            <div>
              <strong>{active.title}</strong>
              <small>
                {active.type === "DIRECTE"
                  ? `${activeOther ? roleBadgeLabel(activeOther.role) + " · " : ""}${isConversationOnline(active) ? "En ligne" : "Hors ligne"}`
                  : `${(active.participants || []).length} participant(s)${activeOnlineCount > 0 ? ` · ${activeOnlineCount} en ligne` : ""}`}
              </small>
            </div>
          </div>
          <span className="badge badge-accent">{active.type === "DIRECTE" ? "Direct" : "Équipe"}</span>
        </div>

        <div className="chat-body" ref={chatBodyRef}>
          {(active.messages || []).length === 0 ? (
            <div className="chat-body-empty">
              <Icon name="message" size={28}/>
              <p>Démarrez la conversation instantanée avec un premier message.</p>
            </div>
          ) : active.messages.map(m => (
            <div key={m.id} className={`chat-bubble ${m.me ? "mine" : ""}`}>
              {!m.me && <strong>{m.sender}</strong>}
              <p>{m.text}</p>
              <small>{formatMessageTime(m.time)}</small>
            </div>
          ))}
          {activeTypers.length > 0 && (
            <div className="chat-typing">
              {activeTypers.join(", ")} {activeTypers.length > 1 ? "sont" : "est"} en train d'écrire…
            </div>
          )}
        </div>

        <form className="chat-composer" onSubmit={handleSend}>
          <input
            className="input"
            value={draft}
            onChange={e => handleDraftChange(e.target.value)}
            placeholder="Écrire un message instantané…"
            disabled={sending}
          />
          <button className="btn btn-primary" disabled={!draft.trim() || sending}>
            {sending ? "Envoi..." : "Envoyer"}
          </button>
        </form>
      </div> : <EmptyState message="Aucune conversation. Cliquez sur Nouveau pour démarrer une discussion."/>}
    </div>

    {contactsOpen && <div className="modal-backdrop">
      <div className="modal-box">
        <div className="modal-head">
          <h2>Nouvelle discussion directe</h2>
          <button type="button" className="btn-icon" onClick={() => setContactsOpen(false)}>×</button>
        </div>
        <div className="field" style={{marginTop:12}}>
          <div className="input-icon">
            <Icon name="search" size={16}/>
            <input
              className="input"
              value={contactSearch}
              onChange={e => setContactSearch(e.target.value)}
              placeholder="Rechercher un collègue, un chef, un CEO..."
              autoFocus
            />
          </div>
        </div>
        <div className="chat-modal-contacts">
          {contactsLoading ? <p>Chargement des collaborateurs...</p>
            : filteredContacts.length === 0 ? <p>Aucun collaborateur disponible.</p>
            : filteredContacts.map(u => {
              const online = onlineIds.has(u.id) || u.online;
              return <button
                key={u.id}
                type="button"
                className="chat-contact-item"
                onClick={() => startDirectConversation(u)}
              >
                <Avatar name={u.name} size={36} online={online}/>
                <div className="chat-contact-info">
                  <strong>{u.name}</strong>
                  <small>{roleBadgeLabel(u.role)}{u.teamName ? ` · Équipe ${u.teamName}` : ""} · {online ? "En ligne" : "Hors ligne"}</small>
                </div>
                <span className="btn btn-ghost btn-sm">Discuter</span>
              </button>;
            })}
        </div>
      </div>
    </div>}

    {toast && <div className="toasts"><div className={`toast toast-${toast.type}`}><Icon name={toast.type==="danger"?"alert":"check-circle"} size={18}/><span>{toast.message}</span></div></div>}
  </>;
}
