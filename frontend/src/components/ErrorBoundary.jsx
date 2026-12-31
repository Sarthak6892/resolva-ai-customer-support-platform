import React from 'react';

export default class ErrorBoundary extends React.Component {
  constructor(props) {
    super(props);
    this.state = { hasError: false, message: '' };
  }

  static getDerivedStateFromError(error) {
    return { hasError: true, message: error?.message || 'Unexpected UI error' };
  }

  componentDidCatch(error) {
    // Error is displayed via fallback UI without leaking internal stack traces
    this.setState({ hasError: true, message: error?.message || 'Unexpected UI error' });
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="auth-page">
          <div className="auth-card">
            <h2 className="auth-title">Something went wrong</h2>
            <p className="auth-subtitle">{this.state.message}</p>
            <button
              type="button"
              className="btn btn-primary btn-block"
              onClick={() => window.location.assign('/')}
            >
              Reload Application
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}
