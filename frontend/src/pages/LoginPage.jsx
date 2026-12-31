import LoginForm from '../features/auth/LoginForm.jsx';

export default function LoginPage() {
  return (
    <div className="auth-page">
      <div className="auth-card">
        <div className="auth-brand">
          <span className="brand-mark">R</span>
          <h1 className="auth-title">Resolva</h1>
        </div>
        <p className="auth-subtitle">AI-Powered Customer Support &amp; Business Operations</p>
        <LoginForm />
      </div>
    </div>
  );
}
