import { useCallback, useEffect, useState } from 'react';
import { ticketApi } from '../../api/ticketApi.js';
import { authApi } from '../../api/authApi.js';
import { aiApi } from '../../api/aiApi.js';
import { useAuth } from '../../hooks/useAuth.js';
import { extractErrorMessage } from '../../utils/errorUtils.js';
import StatusBadge from '../../components/StatusBadge.jsx';
import TicketDetailModal from './TicketDetailModal.jsx';

const CATEGORIES = ['PAYMENT', 'REFUND', 'DELIVERY', 'ACCOUNT', 'TECHNICAL', 'GENERAL'];
const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'URGENT'];

export default function TicketsView() {
  const { isAdmin } = useAuth();
  const [tickets, setTickets] = useState([]);
  const [agents, setAgents] = useState([]);
  const [selected, setSelected] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');

  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState('GENERAL');
  const [priority, setPriority] = useState('MEDIUM');
  const [classifying, setClassifying] = useState(false);

  const loadTickets = useCallback(async () => {
    setLoading(true);
    try {
      const data = await ticketApi.list({ page: 0, size: 50 });
      setTickets(data.content || []);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadTickets();
    if (isAdmin) {
      authApi.listAgents().then(setAgents).catch(() => {});
    }
  }, [loadTickets, isAdmin]);

  const handleClassify = async () => {
    if (!title.trim() || !description.trim()) return;
    setClassifying(true);
    setError('');
    try {
      const result = await aiApi.classifyTicket(title, description);
      setCategory(result.category);
      setPriority(result.priority);
      setInfo(`AI recommended ${result.category} / ${result.priority}: ${result.summary}`);
    } catch (err) {
      setError(extractErrorMessage(err, 'AI classification unavailable'));
    } finally {
      setClassifying(false);
    }
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    setError('');
    setInfo('');
    try {
      const created = await ticketApi.create({ title, description, category, priority });
      setTickets((prev) => [created, ...prev]);
      setTitle('');
      setDescription('');
      setCategory('GENERAL');
      setPriority('MEDIUM');
      setInfo('Ticket created and event published to Kafka.');
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleTicketUpdated = (updated) => {
    setTickets((prev) => prev.map((t) => (t.id === updated.id ? updated : t)));
    setSelected(updated);
  };

  return (
    <div>
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Create Support Ticket</h2>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            disabled={classifying || !title.trim() || !description.trim()}
            onClick={handleClassify}
          >
            {classifying ? 'Classifying...' : 'AI Suggest Category & Priority'}
          </button>
        </div>
        {error && <div className="alert alert-error">{error}</div>}
        {info && <div className="alert alert-success">{info}</div>}
        <form onSubmit={handleCreate}>
          <div className="form-group">
            <label className="form-label" htmlFor="ticket-title">Title</label>
            <input
              id="ticket-title"
              className="input"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Briefly describe your issue"
              minLength={3}
              required
            />
          </div>
          <div className="form-group">
            <label className="form-label" htmlFor="ticket-desc">Description</label>
            <textarea
              id="ticket-desc"
              className="textarea"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Include your order number (e.g., ORD-1001) and details..."
              minLength={10}
              required
            />
          </div>
          <div className="form-row">
            <div className="form-group">
              <label className="form-label" htmlFor="ticket-cat">Category</label>
              <select id="ticket-cat" className="select" value={category} onChange={(e) => setCategory(e.target.value)}>
                {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
              </select>
            </div>
            <div className="form-group">
              <label className="form-label" htmlFor="ticket-prio">Priority</label>
              <select id="ticket-prio" className="select" value={priority} onChange={(e) => setPriority(e.target.value)}>
                {PRIORITIES.map((p) => <option key={p} value={p}>{p}</option>)}
              </select>
            </div>
          </div>
          <button type="submit" className="btn btn-primary">Submit Ticket</button>
        </form>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Tickets ({tickets.length})</h2>
          <button type="button" className="btn btn-secondary btn-sm" onClick={loadTickets}>Refresh</button>
        </div>
        {loading ? (
          <p className="muted">Loading tickets...</p>
        ) : tickets.length === 0 ? (
          <p className="muted">No tickets found.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Title</th>
                  <th>Category</th>
                  <th>Priority</th>
                  <th>Status</th>
                  <th>Updated</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {tickets.map((t) => (
                  <tr key={t.id}>
                    <td><strong>{t.title}</strong></td>
                    <td>{t.category}</td>
                    <td><StatusBadge value={t.priority} /></td>
                    <td><StatusBadge value={t.status} /></td>
                    <td className="muted">{new Date(t.updatedAt).toLocaleString()}</td>
                    <td>
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => setSelected(t)}>
                        View
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {selected && (
        <TicketDetailModal
          ticket={selected}
          agents={agents}
          onClose={() => setSelected(null)}
          onTicketUpdated={handleTicketUpdated}
        />
      )}
    </div>
  );
}
