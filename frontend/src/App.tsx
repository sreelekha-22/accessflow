import { useCallback, useEffect, useMemo, useState } from "react";
import type { FormEvent } from "react";
import { authApi, getAccessToken, requestApi, setAccessToken } from "./api";
import type { AccessRequest, AuditEvent, CurrentUser, RequestStatus, Role } from "./api";

type View = "my-requests" | "new-request" | "approvals" | "fulfillment";
type Notice = { kind: "success" | "error"; message: string } | null;

const roleLabels: Record<Role, string> = {
  REQUESTER: "Requester",
  APPROVER: "Approver",
  IT_FULFILLER: "IT fulfiller",
  ADMIN: "Administrator"
};

const statusLabels: Record<RequestStatus, string> = {
  PENDING_APPROVAL: "Pending approval",
  APPROVED: "Approved",
  REJECTED: "Rejected",
  CANCELLED: "Cancelled",
  FULFILLED: "Fulfilled"
};

function formatDate(value: string) {
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
    timeStyle: "short"
  }).format(new Date(value));
}

function StatusPill({ status }: { status: RequestStatus }) {
  return <span className={`status status-${status.toLowerCase().replaceAll("_", "-")}`}>{statusLabels[status]}</span>;
}

function Login({ onLogin }: { onLogin: (username: string, password: string) => Promise<void> }) {
  const [username, setUsername] = useState("requester");
  const [password, setPassword] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      await onLogin(username.trim(), password);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Unable to sign in.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="login-shell">
      <section className="login-card">
        <div className="brand-mark">A</div>
        <p className="eyebrow">INTERNAL ACCESS MANAGEMENT</p>
        <h1>Welcome to AccessFlow</h1>
        <p className="muted">Sign in to request, review, and manage access.</p>
        <form onSubmit={submit} className="stack-form">
          <label>Username<input autoComplete="username" value={username} onChange={e => setUsername(e.target.value)} required /></label>
          <label>Password<input type="password" autoComplete="current-password" value={password} onChange={e => setPassword(e.target.value)} required /></label>
          {error && <div className="inline-error" role="alert">{error}</div>}
          <button className="button button-primary button-wide" disabled={busy}>{busy ? "Signing in…" : "Sign in"}</button>
        </form>
        <p className="login-footnote">Local development sign-in · JWT expires after 15 minutes</p>
      </section>
    </main>
  );
}

function App() {
  const [user, setUser] = useState<CurrentUser | null>(null);
  const [checkingSession, setCheckingSession] = useState(Boolean(getAccessToken()));
  const [view, setView] = useState<View>("my-requests");
  const [requests, setRequests] = useState<AccessRequest[]>([]);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState<Notice>(null);
  const [selected, setSelected] = useState<AccessRequest | null>(null);
  const [audit, setAudit] = useState<AuditEvent[]>([]);
  const [auditLoading, setAuditLoading] = useState(false);
  const [rejectReasons, setRejectReasons] = useState<Record<string, string>>({});
  const [form, setForm] = useState({ targetResource: "", requestedAccessLevel: "READ_ONLY", businessJustification: "" });
  const [submitting, setSubmitting] = useState(false);

  const roles = user?.roles ?? [];
  const isRequester = roles.includes("REQUESTER");
  const isApprover = roles.includes("APPROVER");
  const isFulfiller = roles.includes("IT_FULFILLER");
  const views = useMemo(() => {
    const items: { id: View; label: string; icon: string }[] = [];
    if (isRequester) {
      items.push({ id: "my-requests", label: "My requests", icon: "▤" });
      items.push({ id: "new-request", label: "New request", icon: "+" });
    }
    if (isApprover) items.push({ id: "approvals", label: "Approval queue", icon: "✓" });
    if (isFulfiller) items.push({ id: "fulfillment", label: "Fulfillment", icon: "⚙" });
    return items;
  }, [isRequester, isApprover, isFulfiller]);

  const load = useCallback(async (target: View) => {
    setLoading(true);
    try {
      const result =
        target === "my-requests" ? await requestApi.mine() :
        target === "approvals" ? await requestApi.pending() :
        target === "fulfillment" ? await requestApi.fulfillment() : [];
      setRequests(result);
    } catch (e) {
      setNotice({ kind: "error", message: e instanceof Error ? e.message : "Could not load requests." });
    } finally {
      setLoading(false);
    }
  }, []);

  const establishSession = useCallback(async () => {
    const current = await authApi.me();
    setUser(current);
    const initial: View = current.roles.includes("REQUESTER") ? "my-requests" :
      current.roles.includes("APPROVER") ? "approvals" :
      current.roles.includes("IT_FULFILLER") ? "fulfillment" : "my-requests";
    setView(initial);
    return current;
  }, []);

  useEffect(() => {
    let active = true;
    if (getAccessToken()) {
      establishSession().then(current => {
        if (active) {
          const initial: View = current.roles.includes("REQUESTER") ? "my-requests" :
            current.roles.includes("APPROVER") ? "approvals" : "fulfillment";
          setView(initial);
        }
      }).catch(() => setAccessToken(null)).finally(() => {
        if (active) setCheckingSession(false);
      });
    }
    const unauthorized = () => {
      setUser(null);
      setNotice({ kind: "error", message: "Your session expired. Please sign in again." });
    };
    window.addEventListener("accessflow:unauthorized", unauthorized);
    return () => {
      active = false;
      window.removeEventListener("accessflow:unauthorized", unauthorized);
    };
  }, [establishSession]);

  useEffect(() => {
    if (user && view !== "new-request") void load(view);
  }, [user, view, load]);

  async function login(username: string, password: string) {
    const result = await authApi.login(username, password);
    setAccessToken(result.accessToken);
    try {
      const current = await establishSession();
      setNotice({ kind: "success", message: `Signed in as ${current.username}.` });
    } catch (error) {
      setAccessToken(null);
      throw error;
    }
  }

  function logout() {
    setAccessToken(null);
    setUser(null);
    setRequests([]);
    setSelected(null);
    setNotice(null);
  }

  async function submitRequest(event: FormEvent) {
    event.preventDefault();
    setSubmitting(true);
    setNotice(null);
    try {
      await requestApi.submit(form);
      setForm({ targetResource: "", requestedAccessLevel: "READ_ONLY", businessJustification: "" });
      setNotice({ kind: "success", message: "Your access request was submitted for approval." });
      setView("my-requests");
    } catch (e) {
      setNotice({ kind: "error", message: e instanceof Error ? e.message : "Could not submit request." });
    } finally {
      setSubmitting(false);
    }
  }

  async function performAction(action: () => Promise<AccessRequest>, success: string) {
    setNotice(null);
    try {
      await action();
      setNotice({ kind: "success", message: success });
      if (view !== "new-request") await load(view);
      if (selected) {
        const updated = await requestApi.mine().then(items => items.find(item => item.id === selected.id));
        if (updated) setSelected(updated);
      }
    } catch (e) {
      setNotice({ kind: "error", message: e instanceof Error ? e.message : "The action could not be completed." });
    }
  }

  async function openAudit(item: AccessRequest) {
    setSelected(item);
    setAudit([]);
    setAuditLoading(true);
    try {
      setAudit(await requestApi.audit(item.id));
    } catch (e) {
      setNotice({ kind: "error", message: e instanceof Error ? e.message : "Could not load audit history." });
    } finally {
      setAuditLoading(false);
    }
  }

  if (checkingSession) return <div className="loading-screen">Restoring your session…</div>;
  if (!user) return <Login onLogin={login} />;

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="sidebar-brand"><span className="brand-mark small">A</span><span>AccessFlow</span></div>
        <div className="workspace-label">WORKSPACE</div>
        <nav aria-label="Main navigation">
          {views.map(item => (
            <button key={item.id} type="button" aria-label={item.label} aria-current={view === item.id ? "page" : undefined} className={`nav-item ${view === item.id ? "active" : ""}`} onClick={() => { setView(item.id); setSelected(null); }}>
              <span className="nav-icon" aria-hidden="true">{item.icon}</span>{item.label}
            </button>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="avatar">{user.username.slice(0, 1).toUpperCase()}</div>
          <div className="user-meta"><strong>{user.username}</strong><span>{roles.map(role => roleLabels[role] ?? role).join(" · ")}</span></div>
          <button className="icon-button" onClick={logout} aria-label="Sign out" title="Sign out">↗</button>
        </div>
      </aside>

      <main className="main-content">
        <header className="topbar">
          <div><span className="eyebrow">ACCESS OPERATIONS</span><h1>{views.find(item => item.id === view)?.label ?? "AccessFlow"}</h1></div>
          <div className="topbar-right"><span className="secure-indicator"><i /> Secure session</span><button className="button button-quiet" onClick={() => view !== "new-request" && load(view)}>↻ Refresh</button></div>
        </header>

        {notice && <div className={`notice notice-${notice.kind}`} role="status"><span>{notice.message}</span><button onClick={() => setNotice(null)} aria-label="Dismiss notification">×</button></div>}

        {view === "new-request" && isRequester && (
          <section className="content-grid">
            <div className="panel form-panel">
              <div className="panel-heading"><div><p className="eyebrow">REQUEST ACCESS</p><h2>Tell us what you need</h2><p className="muted">Your request will be sent to an approver for review.</p></div><span className="step-badge">01 / 01</span></div>
              <form className="request-form" onSubmit={submitRequest}>
                <label>Resource name<input maxLength={120} placeholder="e.g. Finance Portal" value={form.targetResource} onChange={e => setForm({ ...form, targetResource: e.target.value })} required /></label>
                <label>Access level<select value={form.requestedAccessLevel} onChange={e => setForm({ ...form, requestedAccessLevel: e.target.value })}><option value="READ_ONLY">Read only</option><option value="READ_WRITE">Read and write</option><option value="ADMIN">Administrator</option><option value="CUSTOM">Other / custom</option></select></label>
                <label>Business justification<textarea maxLength={1000} rows={5} placeholder="Explain why you need this access and what work it supports." value={form.businessJustification} onChange={e => setForm({ ...form, businessJustification: e.target.value })} required /></label>
                <div className="form-footer"><span className="muted small-text">Only request the minimum access needed for your role.</span><button className="button button-primary" disabled={submitting}>{submitting ? "Submitting…" : "Submit request →"}</button></div>
              </form>
            </div>
            <aside className="side-note"><div className="note-icon">✦</div><h3>What happens next?</h3><ol><li><strong>Submitted</strong><span>Your request enters the approval queue.</span></li><li><strong>Reviewed</strong><span>An approver checks your business justification.</span></li><li><strong>Fulfilled</strong><span>IT records completion of the access workflow.</span></li></ol></aside>
          </section>
        )}

        {view !== "new-request" && (
          <section className="panel list-panel">
            <div className="list-heading"><div><h2>{view === "my-requests" ? "Your access requests" : view === "approvals" ? "Requests awaiting your decision" : "Approved requests awaiting IT"}</h2><p className="muted">{requests.length} {requests.length === 1 ? "request" : "requests"} in this queue</p></div>
              {isRequester && view === "my-requests" && <button className="button button-primary" onClick={() => setView("new-request")}>+ New request</button>}
            </div>
            {loading ? <div className="empty-state" role="status" aria-live="polite" aria-busy="true">Loading requests…</div> : requests.length === 0 ? (
              <div className="empty-state"><div className="empty-icon">✓</div><h3>You're all caught up</h3><p className="muted">There are no requests to show right now.</p></div>
            ) : (
              <div className="request-list" aria-label="Access requests">
                {requests.map(item => (
                  <article className="request-row" key={item.id}>
                    <div className="request-main">
                      <div className="request-title-line"><h3>{item.targetResource}</h3><StatusPill status={item.status} /></div>
                      <p>{item.requestedAccessLevel.replaceAll("_", " ")} access <span className="dot-separator">·</span> {view !== "my-requests" && <><strong>{item.requesterId}</strong><span className="dot-separator">·</span></>}{formatDate(item.createdAt)}</p>
                      <p className="request-justification">{item.businessJustification}</p>
                      {item.rejectionReason && <p className="rejection-note">Reason: {item.rejectionReason}</p>}
                    </div>
                    <div className="request-actions">
                      {view === "approvals" && <>
                        <button className="button button-primary button-small" onClick={() => performAction(() => requestApi.approve(item.id), "Request approved.")}>Approve</button>
                        <div className="reject-control"><input aria-label={`Rejection reason for ${item.targetResource}`} placeholder="Reason to reject…" maxLength={500} value={rejectReasons[item.id] ?? ""} onChange={e => setRejectReasons({ ...rejectReasons, [item.id]: e.target.value })} /><button className="button button-danger-outline button-small" disabled={!(rejectReasons[item.id] ?? "").trim()} onClick={() => performAction(() => requestApi.reject(item.id, rejectReasons[item.id].trim()), "Request rejected.")}>Reject</button></div>
                      </>}
                      {view === "fulfillment" && <button className="button button-primary button-small" onClick={() => performAction(() => requestApi.fulfill(item.id), "Request marked as fulfilled.")}>Mark fulfilled</button>}
                      {view === "my-requests" && item.status === "PENDING_APPROVAL" && <button className="button button-danger-outline button-small" onClick={() => performAction(() => requestApi.cancel(item.id), "Request cancelled.")}>Cancel</button>}
                      {view === "my-requests" && <button className="button button-quiet button-small" onClick={() => openAudit(item)}>History</button>}
                    </div>
                  </article>
                ))}
              </div>
            )}
          </section>
        )}

        {selected && view === "my-requests" && (
          <section className="panel audit-panel">
            <div className="list-heading"><div><p className="eyebrow">REQUEST HISTORY</p><h2>{selected.targetResource}</h2></div><button className="button button-quiet" onClick={() => setSelected(null)}>Close ×</button></div>
            {auditLoading ? <p className="muted" role="status" aria-live="polite" aria-busy="true">Loading audit history…</p> : audit.length === 0 ? <p className="muted">No history is available.</p> : <div className="timeline">{audit.map(event => <div className="timeline-event" key={event.id}><span className="timeline-dot" /><div><strong>{event.action.replaceAll("_", " ")}</strong><p>{event.actorId} · {event.actorRole.replaceAll("_", " ")}</p><span>{formatDate(event.occurredAt)}</span>{event.reason && <p className="muted">{event.reason}</p>}</div><StatusPill status={event.newStatus} /></div>)}</div>}
          </section>
        )}
        <footer className="page-footer">AccessFlow <span>·</span> Internal access management <span>·</span> Development environment</footer>
      </main>
    </div>
  );
}

export default App;
