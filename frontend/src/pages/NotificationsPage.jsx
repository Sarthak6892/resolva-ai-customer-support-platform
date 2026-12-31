import { useCallback, useEffect, useState } from 'react';
import { notificationApi } from '../api/notificationApi.js';
import { extractErrorMessage } from '../utils/errorUtils.js';
import StatusBadge from '../components/StatusBadge.jsx';

export default function NotificationsPage() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setItems(await notificationApi.list());
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const handleMarkRead = async (id) => {
    setError('');
    try {
      const updated = await notificationApi.markRead(id);
      setItems((prev) => prev.map((n) => (n.id === id ? updated : n)));
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div className="card">
      <div className="card-header">
        <h2 className="card-title">Kafka Event Notifications ({items.length})</h2>
        <button type="button" className="btn btn-secondary btn-sm" onClick={load}>Refresh</button>
      </div>
      {error && <div className="alert alert-error">{error}</div>}
      {loading ? (
        <p className="muted">Loading notifications...</p>
      ) : items.length === 0 ? (
        <p className="muted">No notifications yet. Create or update a ticket to emit a Kafka event.</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Event</th>
                <th>Message</th>
                <th>Status</th>
                <th>Received</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {items.map((n) => (
                <tr key={n.id}>
                  <td><StatusBadge value={n.eventType} /></td>
                  <td>{n.message}</td>
                  <td>{n.read ? <span className="muted">Read</span> : <span className="badge badge-indigo">Unread</span>}</td>
                  <td className="muted">{new Date(n.createdAt).toLocaleString()}</td>
                  <td>
                    {!n.read && (
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => handleMarkRead(n.id)}>
                        Mark Read
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
