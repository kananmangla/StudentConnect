import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import apiClient from '../api/apiClient';

export default function AdminDashboard() {
  const [analytics, setAnalytics] = useState(null);
  const [cases, setCases] = useState([]);

  const load = () => {
    Promise.all([apiClient.get('/admin/analytics'), apiClient.get('/staff/cases')]).then(([a, c]) => {
      setAnalytics(a.data);
      setCases(c.data);
    });
  };

  useEffect(() => { load(); }, []);
  if (!analytics) return <div className="container">Loading...</div>;

  return (
    <div className="container">
      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '1.5rem' }}>
        <h1>Admin Analytics</h1>
        <div style={{ display: 'flex', gap: '0.5rem' }}>
          <button className="btn btn-secondary" onClick={async () => { await apiClient.post('/admin/escalations/run'); load(); }}>Run Escalation Scan</button>
          <Link to="/admin/manage" className="btn btn-primary">Manage Users & Departments</Link>
        </div>
      </div>
      <div className="grid-4">
        <div className="stat-card"><div className="stat-label">Total Cases</div><div className="stat-value">{analytics.totalCases}</div></div>
        <div className="stat-card"><div className="stat-label">Resolved</div><div className="stat-value">{analytics.resolvedCases}</div></div>
        <div className="stat-card"><div className="stat-label">Overdue</div><div className="stat-value">{analytics.overdueCases}</div></div>
        <div className="stat-card"><div className="stat-label">Avg Rating</div><div className="stat-value">{analytics.averageFeedbackRating}★</div></div>
      </div>
      <div className="card">
        <h3>Department Workload</h3>
        <table>
          <thead><tr><th>Department</th><th>Total</th><th>Active</th><th>Resolved</th><th>Escalated</th></tr></thead>
          <tbody>
            {analytics.departmentStats.map((d) => (
              <tr key={d.departmentId}><td>{d.departmentName}</td><td>{d.totalCases}</td><td>{d.activeCases}</td><td>{d.resolvedCases}</td><td>{d.escalatedCases}</td></tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="card">
        <h3>All Cases ({cases.length})</h3>
        <table>
          <thead><tr><th>Case #</th><th>Subject</th><th>Department</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>
            {cases.map((c) => (
              <tr key={c.id}><td>{c.caseNumber}</td><td>{c.subject}</td><td>{c.department?.name}</td><td>{c.status}</td><td><Link to={`/staff/cases/${c.id}`} className="btn btn-secondary btn-sm">Manage</Link></td></tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
