import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import apiClient from '../api/apiClient';
import { useAuth } from '../context/AuthContext';

export default function StudentDashboard() {
  const { user } = useAuth();
  const [cases, setCases] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiClient.get('/student/cases').then((res) => setCases(res.data)).finally(() => setLoading(false));
  }, []);

  const submittedCount = cases.filter((c) => c.status === 'SUBMITTED' || c.status === 'ASSIGNED').length;
  const inProgressCount = cases.filter((c) => c.status === 'IN_PROGRESS' || c.status === 'AWAITING_STUDENT').length;
  const resolvedCount = cases.filter((c) => c.status === 'RESOLVED' || c.status === 'CLOSED').length;

  return (
    <div className="container">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.5rem' }}>
        <div>
          <h1>Welcome, {user?.fullName}</h1>
          <p style={{ color: '#64748b' }}>Student ID: {user?.studentId || 'N/A'}</p>
        </div>
        <Link to="/student/submit" className="btn btn-primary">+ Submit New Concern</Link>
      </div>
      <div className="grid-4">
        <div className="stat-card"><div className="stat-label">Total Requests</div><div className="stat-value">{cases.length}</div></div>
        <div className="stat-card"><div className="stat-label">Submitted / Assigned</div><div className="stat-value">{submittedCount}</div></div>
        <div className="stat-card"><div className="stat-label">In Progress</div><div className="stat-value">{inProgressCount}</div></div>
        <div className="stat-card"><div className="stat-label">Resolved</div><div className="stat-value">{resolvedCount}</div></div>
      </div>
      <div className="card">
        <div className="card-header"><h3>My Support Requests</h3></div>
        {loading ? <p>Loading...</p> : (
          <div className="table-wrapper">
            <table>
              <thead><tr><th>Case #</th><th>Subject</th><th>Department</th><th>Priority</th><th>Status</th><th>Action</th></tr></thead>
              <tbody>
                {cases.map((c) => (
                  <tr key={c.id}>
                    <td><strong>{c.caseNumber}</strong></td>
                    <td>{c.subject}</td>
                    <td>{c.department?.name}</td>
                    <td><span className={`badge badge-${c.priority.toLowerCase()}`}>{c.priority}</span></td>
                    <td><span className={`badge badge-${c.status.toLowerCase()}`}>{c.status.replace('_', ' ')}</span></td>
                    <td><Link to={`/student/cases/${c.id}`} className="btn btn-secondary btn-sm">Track & Details</Link></td>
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
