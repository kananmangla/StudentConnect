import React from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function LandingPage() {
  const { user } = useAuth();
  const dashLink = !user ? '/login' : user.role === 'STUDENT' ? '/student/dashboard' : user.role === 'STAFF' ? '/staff/dashboard' : '/admin/dashboard';

  return (
    <div className="container">
      <div className="hero">
        <h1>One Front Door for Every University Concern</h1>
        <p>
          Describe your academic, financial, wellbeing, or career issue in plain words—StudentConnect's AI
          routes it to the right university department automatically.
        </p>
        <div style={{ display: 'flex', gap: '1rem', justifyContent: 'center' }}>
          {user ? (
            <Link to={dashLink} className="btn btn-primary">Go to My Dashboard</Link>
          ) : (
            <>
              <Link to="/register" className="btn btn-primary">Get Started as a Student</Link>
              <Link to="/login" className="btn btn-secondary">Sign In</Link>
            </>
          )}
        </div>
      </div>
      <div className="grid-2">
        <div className="card"><h3>1. Simple Request Submission</h3><p style={{ color: '#64748b', marginTop: '0.5rem' }}>Submit concerns in everyday language without guessing university departments.</p></div>
        <div className="card"><h3>2. AI Triage & Multi-Need Routing</h3><p style={{ color: '#64748b', marginTop: '0.5rem' }}>Classifies category and priority, flags sensitive cases, and creates linked multi-department cases.</p></div>
        <div className="card"><h3>3. Departmental Case Management</h3><p style={{ color: '#64748b', marginTop: '0.5rem' }}>Staff claim cases, communicate with students, verify AI triage, and resolve requests.</p></div>
        <div className="card"><h3>4. Smart SLA Escalation & Analytics</h3><p style={{ color: '#64748b', marginTop: '0.5rem' }}>Overdue cases escalate automatically and admins monitor university-wide workload and ratings.</p></div>
      </div>
    </div>
  );
}
