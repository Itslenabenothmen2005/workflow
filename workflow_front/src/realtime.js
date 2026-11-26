import {API_URL} from "./api";

let socket = null;
let currentToken = null;
let reconnectTimer = null;
let pingTimer = null;
let reconnectAttempts = 0;
let intentionalClose = false;
let onlineUsers = new Set();
const listeners = new Set();

function toWsUrl(token) {
  const base = API_URL.replace(/^http:/i, "ws:").replace(/^https:/i, "wss:").replace(/\/$/, "");
  return `${base}/ws/chat?token=${encodeURIComponent(token)}`;
}

function emit(event) {
  listeners.forEach(fn => {
    try {
      fn(event);
    } catch {
      // Ignore subscriber errors
    }
  });
}

function clearTimers() {
  if (reconnectTimer) {
    window.clearTimeout(reconnectTimer);
    reconnectTimer = null;
  }
  if (pingTimer) {
    window.clearInterval(pingTimer);
    pingTimer = null;
  }
}

function scheduleReconnect() {
  if (intentionalClose || !currentToken) return;
  const delay = Math.min(1000 * Math.pow(2, reconnectAttempts), 10000);
  reconnectAttempts += 1;
  reconnectTimer = window.setTimeout(() => {
    if (!intentionalClose && currentToken) {
      openSocket();
    }
  }, delay);
}

function openSocket() {
  if (!currentToken) return;
  clearTimers();
  try {
    socket = new WebSocket(toWsUrl(currentToken));
  } catch {
    scheduleReconnect();
    return;
  }

  socket.onopen = () => {
    reconnectAttempts = 0;
    emit({type: "WS_STATUS", payload: {connected: true}});
    pingTimer = window.setInterval(() => {
      sendRealtime("PING", {});
    }, 25000);
  };

  socket.onmessage = evt => {
    try {
      const frame = JSON.parse(evt.data);
      if (frame.type === "CONNECTED") {
        onlineUsers = new Set(frame.payload?.onlineUserIds || []);
      } else if (frame.type === "USER_ONLINE" && frame.payload?.userId != null) {
        onlineUsers = new Set(onlineUsers).add(frame.payload.userId);
      } else if (frame.type === "USER_OFFLINE" && frame.payload?.userId != null) {
        const next = new Set(onlineUsers);
        next.delete(frame.payload.userId);
        onlineUsers = next;
      }
      emit(frame);
    } catch {
      // Ignore malformed JSON frames
    }
  };

  socket.onclose = () => {
    clearTimers();
    socket = null;
    emit({type: "WS_STATUS", payload: {connected: false}});
    scheduleReconnect();
  };

  socket.onerror = () => {
    // onclose will handle cleanup and reconnect
  };
}

export function connectRealtime(token) {
  if (!token) return;
  if (currentToken === token && socket && (socket.readyState === WebSocket.OPEN || socket.readyState === WebSocket.CONNECTING)) {
    return;
  }
  intentionalClose = false;
  currentToken = token;
  if (socket) {
    try { socket.close(); } catch {}
    socket = null;
  }
  openSocket();
}

export function disconnectRealtime() {
  intentionalClose = true;
  currentToken = null;
  onlineUsers = new Set();
  clearTimers();
  if (socket) {
    try { socket.close(); } catch {}
    socket = null;
  }
  emit({type: "WS_STATUS", payload: {connected: false}});
}

export function sendRealtime(type, payload = {}) {
  if (!socket || socket.readyState !== WebSocket.OPEN) {
    return false;
  }
  try {
    socket.send(JSON.stringify({type, payload}));
    return true;
  } catch {
    return false;
  }
}

export function isRealtimeConnected() {
  return !!socket && socket.readyState === WebSocket.OPEN;
}

export function getOnlineUserIds() {
  return new Set(onlineUsers);
}

export function subscribeRealtime(listener) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}
