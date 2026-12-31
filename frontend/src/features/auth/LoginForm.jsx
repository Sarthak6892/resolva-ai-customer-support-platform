import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authApi } from '../../api/authApi.js';
import { useAuth } from '../../hooks/useAuth.js';
import { extractErrorMessage } from '../../utils/errorUtils.js';

export default function LoginForm() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const { loginSuccess } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const data = await authApi.login({ email, password });
      loginSuccess(data);
      navigate('/');
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid email or password'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <form onSubmit={handleSubmit}>
      {error && <div className="alert alert-error">{error}</div>}
      <div className="form-group">
        <label className="form-label" htmlFor="login-email">Email</label>
        <input
          id="login-email"
          type="email"
          className="input"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          placeholder="you@resolva.io"
          required
        />
      </div>
      <div className="form-group">
        <label className="form-label" htmlFor="login-password">Password</label>
        <input
          id="login-password"
          type="password"
          className="input"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          placeholder="Enter your password"
          required
        />
      </div>
      <button type="submit" className="btn btn-primary btn-block" disabled={loading}>
        {loading ? 'Signing in...' : 'Sign In'}
      </button>
      <p className="muted mt-2" style={{ textAlign: 'center' }}>
        New customer? <Link to="/register">Create an account</Link>
      </p>
      <div className="demo-accounts">
        <div><strong>Demo Accounts (when APP_SEED_ENABLED=true):</strong></div>
        <div>Admin: <code>admin@resolva.io</code> / <code>Admin@123</code></div>
        <div>Agent: <code>agent@resolva.io</code> / <code>Agent@123</code></div>
        <div>Customer: <code>customer@resolva.io</code> / <code>Customer@123</code></div>
      </div>
    </form>
  );
}
