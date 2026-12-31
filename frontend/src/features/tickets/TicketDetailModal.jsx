import { useEffect, useState } from 'react';
import { ticketApi } from '../../api/ticketApi.js';
import { aiApi } from '../../api/aiApi.js';
import { useAuth } from '../../hooks/useAuth.js';
import { extractErrorMessage } from '../../utils/errorUtils.js';
import StatusBadge from '../../components/StatusBadge.jsx';

const STATUSES = ['OPEN', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'];

export default function TicketDetailModal({ ticket, agents, onClose, onTicketUpdated }) {
  const { isAdmin, isStaff } = useAuth();
  const [messages, setMessages] = useState([]);
  const [reply, setReply] = useState('');
  const [status, setStatus] = useState(ticket.status);
  const [agentId, setAgentId] = useState(ticket.assignedAgentId || '');
  const [assistResult, setAssistResult] = useState(null);
  const [assistLoading, setAssistLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  // Keep modal controls synced when parent passes an updated ticket object
  useEffect(() => {
    setStatus(ticket.status);
    setAgentId(ticket.assignedAgentId || '');
  }, [ticket]);

  useEffect(() => {
    let active = true;
    ticketApi.getMessages(ticket.id)
      .then((data) => {
        if (active) setMessages(data);
      })
      .catch((err) => {
        if (active) setError(extractErrorMessage(err));
      });
    return () => { active = false; };
  }, [ticket.id]);

  const handleStatusSave = async () => {
    setError('');
    setBusy(true);
    try {
      const updated = await ticketApi.updateStatus(ticket.id, status);
      onTicketUpdated(updated);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleAssign = async () => {
    if (!agentId) return;
    setError('');
    setBusy(true);
    try {
      const updated = await ticketApi.assign(ticket.id, agentId);
      onTicketUpdated(updated);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleSendReply = async (e) => {
    e.preventDefault();
    if (!reply.trim()) return;
    setError('');
    setBusy(true);
    try {
      const created = await ticketApi.addMessage(ticket.id, reply.trim());
      setMessages((prev) => [...prev, created]);
      setReply('');
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleAiAssist = async () => {
    setError('');
    setAssistLoading(true);
    try {
      const summary = messages.map((m) => `${m.senderType}: ${m.message}`).join('\n');
      const data = await aiApi.agentAssist({
        ticketTitle: ticket.title,
        ticketDescription: ticket.description,
        conversationSummary: summary.slice(0, 3500),
      });
      setAssistResult(data);
    } catch (err) {
      setError(extractErrorMessage(err, 'AI assist is unavailable right now'));
    } finally {
      setAssistLoading(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-content" onClick={(e) => e.stopPropagation()}>
        <div className="card-header">
          <div>
            <h2 className="card-title">{ticket.title}</h2>
            <div className="flex-gap mt-2">
              <StatusBadge value={ticket.status} />
              <StatusBadge value={ticket.priority} />
              <span className="badge badge-slate">{ticket.category}</span>
            </div>
          </div>
          <button type="button" className="btn btn-secondary btn-sm" onClick={onClose}>Close</button>
        </div>

        <p style={{ marginTop: 0 }}>{ticket.description}</p>
        <p className="muted">Ticket ID: <code>{ticket.id}</code></p>

        {error && <div className="alert alert-error">{error}</div>}

        {isStaff && (
          <div className="card" style={{ background: 'var(--surface-alt)', marginBottom: 16 }}>
            <div className="form-row">
              {isAdmin && (
                <div>
                  <label className="form-label">Assign Support Agent</label>
                  <div className="flex-gap">
                    <select className="select" value={agentId} onChange={(e) => setAgentId(e.target.value)}>
                      <option value="">Select agent...</option>
                      {agents.map((a) => (
                        <option key={a.id} value={a.id}>{a.name} ({a.email})</option>
                      ))}
                    </select>
                    <button type="button" className="btn btn-secondary btn-sm" disabled={busy || !agentId} onClick={handleAssign}>
                      Assign
                    </button>
                  </div>
                </div>
              )}
              <div>
                <label className="form-label">Update Status</label>
                <div className="flex-gap">
                  <select className="select" value={status} onChange={(e) => setStatus(e.target.value)}>
                    {STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
                  </select>
                  <button type="button" className="btn btn-primary btn-sm" disabled={busy} onClick={handleStatusSave}>
                    Save
                  </button>
                </div>
              </div>
            </div>

            <div className="mt-3">
              <button type="button" className="btn btn-secondary btn-sm" disabled={assistLoading} onClick={handleAiAssist}>
                {assistLoading ? 'Generating AI Suggestion...' : 'AI Agent Assist'}
              </button>
              {assistResult && (
                <div className="alert alert-info mt-2">
                  <div><strong>Summary:</strong> {assistResult.ticketSummary}</div>
                  <div><strong>Possible Cause:</strong> {assistResult.possibleCause}</div>
                  <div className="mt-2"><strong>Suggested Reply (AI-generated draft):</strong> {assistResult.suggestedReply}</div>
                  {assistResult.sources?.length > 0 && (
                    <div className="source-chips">
                      {assistResult.sources.map((s) => (
                        <span key={s.documentId} className="source-chip">{s.filename}</span>
                      ))}
                    </div>
                  )}
                  <button
                    type="button"
                    className="btn btn-primary btn-sm mt-2"
                    onClick={() => setReply(assistResult.suggestedReply)}
                  >
                    Copy Suggestion to Reply Box
                  </button>
                </div>
              )}
            </div>
          </div>
        )}

        <h3 className="card-title mb-2">Conversation Thread</h3>
        <div className="message-list">
          {messages.length === 0 && <div className="muted">No replies yet.</div>}
          {messages.map((m) => (
            <div key={m.id} className="message-item">
              <div className="message-meta">
                <strong>{m.senderType}</strong>
                <span>{new Date(m.createdAt).toLocaleString()}</span>
              </div>
              <div>{m.message}</div>
            </div>
          ))}
        </div>

        <form onSubmit={handleSendReply}>
          <div className="form-group">
            <label className="form-label" htmlFor="ticket-reply">Add Message</label>
            <textarea
              id="ticket-reply"
              className="textarea"
              value={reply}
              onChange={(e) => setReply(e.target.value)}
              placeholder="Write your reply..."
              required
            />
          </div>
          <div className="flex-gap">
            <button type="submit" className="btn btn-primary" disabled={busy}>Send Message</button>
          </div>
        </form>
      </div>
    </div>
  );
}
