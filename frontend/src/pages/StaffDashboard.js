import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import apiClient from '../api/apiClient';
import { useAuth } from '../context/AuthContext';

export default function StaffDashboard() {
  const { user } = useAuth();
  const [cases, setCases] = useState([]);

  useEffect(() => {
    apiClient.get('/staff/cases').then((res) => setCases(res.data));
  }, []);

  return (
    <div className="container">
      <h1>{user?.departmentName || 'All Departments'} – Staff Workbench</h1>
      <div className="card" style={{ marginTop: '1rem' }}>
        <div className="table-wrapper">
          <table>
            <thead><tr><th>Case #</th><th>Student</th><th>Subject</th><th>Flags</th><th>Priority</th><th>Status</th><th>Manage</th></tr></thead>
            <tbody>
              {cases.map((c) => (
                <tr key={c.id}>
                  <td><strong>{c.caseNumber}</strong></td>
                  <td>{c.student?.fullName}</td>
                  <td>{c.subject}</td>
                  <td>{c.escalated && <span className="badge badge-escalated">ESC</span>} {c.sensitiveFlag && <span className="badge badge-sensitive">SENSITIVE</span>}</td>
                  <td><span className={`badge badge-${c.priority.toLowerCase()}`}>{c.priority}</span></td>
                  <td><span className={`badge badge-${c.status.toLowerCase()}`}>{c.status}</span></td>
                  <td><Link to={`/staff/cases/${c.id}`} className="btn btn-primary btn-sm">Open Case</Link></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
