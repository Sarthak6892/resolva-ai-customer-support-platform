import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ticketApi } from '../api/ticketApi.js';
import { orderApi } from '../api/orderApi.js';
import { knowledgeApi } from '../api/knowledgeApi.js';
import { notificationApi } from '../api/notificationApi.js';
import { useAuth } from '../hooks/useAuth.js';
import StatusBadge from '../components/StatusBadge.jsx';

export default function DashboardPage() {
  const { user, role } = useAuth();
  const [stats, setStats] = useState({ tickets: 0, orders: 0, docs: 0, notifications: 0 });
  const [recentTickets, setRecentTickets] = useState([]);

  useEffect(() => {
    Promise.allSettled([
      ticketApi.list({ page: 0, size: 5 }),
      orderApi.list(),
      knowledgeApi.list(),
      notificationApi.list(),
    ]).then(([tRes, oRes, dRes, nRes]) => {
      const tData = tRes.status === 'fulfilled' ? tRes.value : { totalElements: 0, content: [] };
      const oData = oRes.status === 'fulfilled' ? oRes.value : [];
      const dData = dRes.status === 'fulfilled' ? dRes.value : [];
      const nData = nRes.status === 'fulfilled' ? nRes.value : [];

      setStats({
        tickets: tData.totalElements ?? tData.content?.length ?? 0,
        orders: oData.length,
        docs: dData.length,
        notifications: nData.filter((n) => !n.read).length,
      });
      setRecentTickets(tData.content || []);
    });
  }, []);

  return (
    <div>
      <div className="card">
        <h2 className="card-title">Welcome back, {user?.name}</h2>
        <p className="muted" style={{ marginBottom: 0 }}>
          Signed in with role <StatusBadge value={role} />. Use the quick links below or the sidebar to manage tickets, orders, knowledge documents, and AI conversations.
        </p>
      </div>

      <div className="stats-grid mt-3">
        <div className="stat-card">
          <div className="stat-label">Accessible Tickets</div>
          <div className="stat-value">{stats.tickets}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Orders</div>
          <div className="stat-value">{stats.orders}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Knowledge Docs</div>
          <div className="stat-value">{stats.docs}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Unread Alerts</div>
          <div className="stat-value">{stats.notifications}</div>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Recent Tickets</h2>
          <Link to="/tickets" className="btn btn-secondary btn-sm">Open Tickets</Link>
        </div>
        {recentTickets.length === 0 ? (
          <p className="muted">No tickets available yet.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Title</th>
                  <th>Category</th>
                  <th>Priority</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {recentTickets.map((t) => (
                  <tr key={t.id}>
                    <td><strong>{t.title}</strong></td>
                    <td>{t.category}</td>
                    <td><StatusBadge value={t.priority} /></td>
                    <td><StatusBadge value={t.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
