import RegisterForm from '../features/auth/RegisterForm.jsx';

export default function RegisterPage() {
  return (
    <div className="auth-page">
      <div className="auth-card">
        <div className="auth-brand">
          <span className="brand-mark">R</span>
          <h1 className="auth-title">Create Account</h1>
        </div>
        <p className="auth-subtitle">Register as a Resolva customer</p>
        <RegisterForm />
      </div>
    </div>
  );
}
