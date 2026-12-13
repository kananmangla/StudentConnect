import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const userData = await login(email, password);
      if (userData.role === 'STUDENT') navigate('/student/dashboard');
      else if (userData.role === 'STAFF') navigate('/staff/dashboard');
      else navigate('/admin/dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid email or password.');
    } finally {
      setLoading(false);
    }
  };

  const quickFill = (demoEmail) => {
    setEmail(demoEmail);
    setPassword('password123');
  };

  return (
    <div className="container" style={{ maxWidth: '520px' }}>
      <div className="card">
        <h2 style={{ marginBottom: '0.5rem' }}>Sign In to StudentConnect</h2>
        <p style={{ color: '#64748b', marginBottom: '1.25rem', fontSize: '0.9rem' }}>Access your student, departmental staff, or admin portal.</p>
        {error && <div className="alert alert-error">{error}</div>}
        <form onSubmit={handleSubmit}>
          <div className="form-group"><label>University Email</label><input type="email" className="form-control" value={email} onChange={(e) => setEmail(e.target.value)} required /></div>
          <div className="form-group"><label>Password</label><input type="password" className="form-control" value={password} onChange={(e) => setPassword(e.target.value)} required /></div>
          <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>{loading ? 'Signing in...' : 'Sign In'}</button>
        </form>
        <p style={{ marginTop: '1rem', textAlign: 'center', fontSize: '0.9rem' }}>New student? <Link to="/register">Create an account</Link></p>
        <div style={{ marginTop: '1.5rem', paddingTop: '1rem', borderTop: '1px solid #e2e8f0' }}>
          <div style={{ fontSize: '0.8rem', fontWeight: 600, color: '#64748b', marginBottom: '0.5rem' }}>DEMO ACCOUNTS (password: password123)</div>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.4rem' }}>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => quickFill('aarav.sharma@university.edu')}>Student (Aarav)</button>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => quickFill('finance.staff@university.edu')}>Staff (Financial Aid)</button>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => quickFill('wellbeing.staff@university.edu')}>Staff (Wellbeing)</button>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => quickFill('academic.staff@university.edu')}>Staff (Academic)</button>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => quickFill('admin@university.edu')}>Admin</button>
          </div>
        </div>
      </div>
    </div>
  );
}
