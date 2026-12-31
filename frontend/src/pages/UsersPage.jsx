import { useCallback, useEffect, useState } from 'react';
import { authApi } from '../api/authApi.js';
import { extractErrorMessage } from '../utils/errorUtils.js';
import StatusBadge from '../components/StatusBadge.jsx';

const ROLES = ['ADMIN', 'SUPPORT_AGENT', 'CUSTOMER'];

export default function UsersPage() {
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadUsers = useCallback(async () => {
    setLoading(true);
    try {
      const data = await authApi.listUsers({ page: 0, size: 50 });
      setUsers(data.content || []);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadUsers();
  }, [loadUsers]);

  const handleRoleChange = async (id, role) => {
    setError('');
    try {
      const updated = await authApi.updateRole(id, role);
      setUsers((prev) => prev.map((u) => (u.id === id ? updated : u)));
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleToggleEnabled = async (user) => {
    setError('');
    try {
      const updated = await authApi.updateStatus(user.id, !user.enabled);
      setUsers((prev) => prev.map((u) => (u.id === user.id ? updated : u)));
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div className="card">
      <div className="card-header">
        <h2 className="card-title">Users ({users.length})</h2>
        <button type="button" className="btn btn-secondary btn-sm" onClick={loadUsers}>Refresh</button>
      </div>
      {error && <div className="alert alert-error">{error}</div>}
      {loading ? (
        <p className="muted">Loading users...</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Name</th>
                <th>Email</th>
                <th>Role</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id}>
                  <td><strong>{u.name}</strong></td>
                  <td>{u.email}</td>
                  <td>
                    <select
                      className="select"
                      style={{ maxWidth: 180 }}
                      value={u.role}
                      onChange={(e) => handleRoleChange(u.id, e.target.value)}
                    >
                      {ROLES.map((r) => <option key={r} value={r}>{r}</option>)}
                    </select>
                  </td>
                  <td>
                    <StatusBadge value={u.enabled ? 'PUBLIC' : 'FAILED'} />{' '}
                    <span className="muted">{u.enabled ? 'Active' : 'Disabled'}</span>
                  </td>
                  <td>
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      onClick={() => handleToggleEnabled(u)}
                    >
                      {u.enabled ? 'Disable' : 'Enable'}
                    </button>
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
