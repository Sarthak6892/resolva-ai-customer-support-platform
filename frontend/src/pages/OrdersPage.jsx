import { useEffect, useState } from 'react';
import { orderApi } from '../api/orderApi.js';
import { extractErrorMessage } from '../utils/errorUtils.js';
import StatusBadge from '../components/StatusBadge.jsx';

export default function OrdersPage() {
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    orderApi.list()
      .then(setOrders)
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="card">
      <div className="card-header">
        <h2 className="card-title">Orders ({orders.length})</h2>
      </div>
      {error && <div className="alert alert-error">{error}</div>}
      {loading ? (
        <p className="muted">Loading orders...</p>
      ) : orders.length === 0 ? (
        <p className="muted">No orders found.</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Order Number</th>
                <th>Amount</th>
                <th>Status</th>
                <th>Estimated Delivery</th>
                <th>Created</th>
              </tr>
            </thead>
            <tbody>
              {orders.map((o) => (
                <tr key={o.id}>
                  <td><strong>{o.orderNumber}</strong></td>
                  <td>${Number(o.totalAmount).toFixed(2)}</td>
                  <td><StatusBadge value={o.status} /></td>
                  <td className="muted">
                    {o.estimatedDelivery ? new Date(o.estimatedDelivery).toLocaleDateString() : '—'}
                  </td>
                  <td className="muted">{new Date(o.createdAt).toLocaleDateString()}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
