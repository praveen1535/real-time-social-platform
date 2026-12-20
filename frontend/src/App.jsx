import { useEffect, useRef, useState } from 'react';
import { api } from './api.js';
import { connectWebSocket, sendChatMessage } from './ws.js';

const initials = (name) => name.split(' ').map((w) => w[0]).slice(0, 2).join('').toUpperCase();
const time = (iso) => new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

export default function App() {
  const [user, setUser] = useState(() => JSON.parse(localStorage.getItem('user') || 'null'));
  const [users, setUsers] = useState([]);
  const [query, setQuery] = useState('');
  const [selected, setSelected] = useState(null); // user object of open chat
  const [messages, setMessages] = useState([]);
  const [draft, setDraft] = useState('');
  const [notifications, setNotifications] = useState([]);
  const [showNotifs, setShowNotifs] = useState(false);
  const [toast, setToast] = useState('');
  const [bio, setBio] = useState('');
  const wsRef = useRef(null);
  const selectedRef = useRef(null);
  const bottomRef = useRef(null);
  selectedRef.current = selected;

  const showToast = (text) => { setToast(text); setTimeout(() => setToast(''), 4000); };
  const unread = notifications.filter((n) => !n.readFlag).length;

  async function loadUsers(q = query) {
    try { setUsers(await api(`/api/users/search?q=${encodeURIComponent(q)}`)); } catch (e) { showToast(e.message); }
  }
  async function loadNotifications() {
    try { setNotifications(await api('/api/notifications')); } catch {}
  }

  // After login: load data and open the WebSocket for live messages/notifications.
  useEffect(() => {
    if (!user) return;
    setBio(user.bio || '');
    loadUsers('');
    loadNotifications();
    const client = connectWebSocket(localStorage.getItem('token'), {
      onMessage: (msg) => {
        const open = selectedRef.current;
        const involvesOpenChat = open &&
          (msg.senderUsername === open.username || msg.receiverUsername === open.username);
        if (involvesOpenChat) {
          setMessages((prev) => (prev.some((m) => m.id === msg.id) ? prev : [...prev, msg]));
        } else if (msg.senderUsername !== user.username) {
          showToast(`💬 New message from @${msg.senderUsername}: ${msg.content}`);
        }
      },
      onNotification: (n) => {
        setNotifications((prev) => [n, ...prev]);
        if (n.type === 'FOLLOW') showToast(`🔔 ${n.text}`);
      },
    });
    wsRef.current = client;
    return () => client.deactivate();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user?.username]);

  useEffect(() => { bottomRef.current?.scrollIntoView({ behavior: 'smooth' }); }, [messages]);

  async function openChat(u) {
    setSelected(u);
    setMessages(await api(`/api/messages/${u.username}`));
  }

  async function send(e) {
    e.preventDefault();
    if (!draft.trim() || !selected) return;
    const content = draft.trim();
    setDraft('');
    if (wsRef.current?.connected) {
      sendChatMessage(wsRef.current, selected.username, content); // server echoes it back live
    } else {
      const msg = await api('/api/messages', {
        method: 'POST', body: JSON.stringify({ receiverUsername: selected.username, content }),
      });
      setMessages((prev) => [...prev, msg]);
    }
  }

  async function toggleFollow(u) {
    const updated = await api(`/api/users/${u.username}/follow`, { method: u.following ? 'DELETE' : 'POST' });
    setUsers((prev) => prev.map((x) => (x.username === u.username ? updated : x)));
    if (selected?.username === u.username) setSelected(updated);
    const me = await api('/api/auth/me');
    setUser(me); localStorage.setItem('user', JSON.stringify(me));
  }

  async function saveBio() {
    const me = await api('/api/users/me', { method: 'PUT', body: JSON.stringify({ name: user.name, bio }) });
    setUser(me); localStorage.setItem('user', JSON.stringify(me));
    showToast('Profile updated');
  }

  async function markAllRead() {
    await api('/api/notifications/read-all', { method: 'PATCH' });
    setNotifications((prev) => prev.map((n) => ({ ...n, readFlag: true })));
  }

  function logout() {
    localStorage.removeItem('token'); localStorage.removeItem('user');
    setUser(null); setSelected(null); setMessages([]);
  }

  if (!user) return <AuthScreen onLogin={(data) => {
    localStorage.setItem('token', data.token);
    localStorage.setItem('user', JSON.stringify(data.user));
    setUser(data.user);
  }} />;

  return (
    <div className="app">
      <header>
        <div className="brand">🔗 Connect</div>
        <div className="header-right">
          <div className="bell-wrap">
            <button className="icon-btn" onClick={() => { setShowNotifs(!showNotifs); if (!showNotifs) loadNotifications(); }}>
              🔔{unread > 0 && <span className="badge">{unread}</span>}
            </button>
            {showNotifs && (
              <div className="notif-panel">
                <div className="notif-head"><strong>Notifications</strong>
                  <button className="link" onClick={markAllRead}>Mark all read</button></div>
                {notifications.length === 0 && <p className="muted">Nothing yet.</p>}
                {notifications.map((n) => (
                  <div key={n.id} className={`notif ${n.readFlag ? '' : 'unread'}`}>
                    {n.type === 'FOLLOW' ? '👥' : '💬'} {n.text}
                    <div className="muted small">{new Date(n.createdAt).toLocaleString()}</div>
                  </div>
                ))}
              </div>
            )}
          </div>
          <span className="muted">@{user.username}</span>
          <button className="btn ghost" onClick={logout}>Logout</button>
        </div>
      </header>

      <main>
        <aside className="sidebar">
          <section className="card profile">
            <div className="avatar big">{initials(user.name)}</div>
            <h2>{user.name}</h2>
            <p className="muted">@{user.username}</p>
            <p className="counts"><strong>{user.followerCount}</strong> followers · <strong>{user.followingCount}</strong> following</p>
            <textarea value={bio} onChange={(e) => setBio(e.target.value)} placeholder="Write a short bio…" rows={2} />
            <button className="btn" onClick={saveBio}>Save bio</button>
          </section>

          <section className="card">
            <h3>People</h3>
            <input className="search" placeholder="Search name or username…"
              value={query} onChange={(e) => { setQuery(e.target.value); loadUsers(e.target.value); }} />
            {users.map((u) => (
              <div key={u.username} className={`user-row ${selected?.username === u.username ? 'active' : ''}`}>
                <button className="user-main" onClick={() => openChat(u)}>
                  <span className="avatar">{initials(u.name)}</span>
                  <span className="user-meta">
                    <strong>{u.name}</strong>
                    <span className="muted small">@{u.username} · {u.followerCount} followers</span>
                    {u.bio && <span className="muted small">{u.bio}</span>}
                  </span>
                </button>
                <button className={`btn small ${u.following ? 'ghost' : ''}`} onClick={() => toggleFollow(u)}>
                  {u.following ? 'Unfollow' : 'Follow'}
                </button>
              </div>
            ))}
            {users.length === 0 && <p className="muted">No users found.</p>}
          </section>
        </aside>

        <section className="card chat">
          {selected ? (
            <>
              <div className="chat-head">
                <span className="avatar">{initials(selected.name)}</span>
                <div><strong>{selected.name}</strong><div className="muted small">@{selected.username} · {selected.bio}</div></div>
              </div>
              <div className="messages">
                {messages.map((m) => (
                  <div key={m.id} className={`bubble ${m.senderUsername === user.username ? 'mine' : 'theirs'}`}>
                    {m.content}<span className="msg-time">{time(m.createdAt)}</span>
                  </div>
                ))}
                {messages.length === 0 && <p className="muted center">Say hello to {selected.name} 👋</p>}
                <div ref={bottomRef} />
              </div>
              <form className="send-box" onSubmit={send}>
                <input value={draft} onChange={(e) => setDraft(e.target.value)} placeholder={`Message @${selected.username}…`} />
                <button className="btn" type="submit">Send</button>
              </form>
            </>
          ) : (
            <div className="empty">
              <h2>Welcome, {user.name.split(' ')[0]} 👋</h2>
              <p className="muted">Pick a person on the left to start a real-time chat.
                Open this app in a second browser window as another demo user and watch messages arrive instantly.</p>
            </div>
          )}
        </section>
      </main>
      {toast && <div className="toast">{toast}</div>}
    </div>
  );
}

function AuthScreen({ onLogin }) {
  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({ name: '', username: '', email: 'praveen@demo.com', password: 'Demo@123' });
  const [error, setError] = useState('');
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  async function submit(e) {
    e.preventDefault(); setError('');
    try {
      const data = await api(`/api/auth/${mode}`, {
        method: 'POST',
        body: JSON.stringify(mode === 'login' ? { email: form.email, password: form.password } : form),
      });
      onLogin(data);
    } catch (err) { setError(err.message); }
  }

  return (
    <div className="auth-wrap">
      <form className="card auth" onSubmit={submit}>
        <h1>🔗 Connect</h1>
        <p className="muted">A real-time social platform — follow people, chat instantly, get notified live.</p>
        {mode === 'register' && <>
          <input placeholder="Full name" value={form.name} onChange={set('name')} required />
          <input placeholder="Username" value={form.username} onChange={set('username')} required />
        </>}
        <input placeholder="Email" type="email" value={form.email} onChange={set('email')} required />
        <input placeholder="Password" type="password" value={form.password} onChange={set('password')} required />
        {error && <p className="error">{error}</p>}
        <button className="btn big-btn" type="submit">{mode === 'login' ? 'Login' : 'Create account'}</button>
        <button type="button" className="link" onClick={() => setMode(mode === 'login' ? 'register' : 'login')}>
          {mode === 'login' ? 'New here? Create an account' : 'Already have an account? Login'}
        </button>
        <p className="muted small">Demo login is pre-filled: praveen@demo.com / Demo@123<br />
          (also priya@, rahul@, ananya@demo.com — same password)</p>
      </form>
    </div>
  );
}
