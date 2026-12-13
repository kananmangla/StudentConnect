import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import apiClient from '../api/apiClient';

export default function StaffCaseManagePage() {
  const { id } = useParams();
  const [detail, setDetail] = useState(null);
  const [status, setStatus] = useState('');
  const [priority, setPriority] = useState('');
  const [note, setNote] = useState('');
  const [msg, setMsg] = useState('');

  const load = () => {
    apiClient.get(`/cases/${id}`).then((res) => {
      setDetail(res.data);
      setStatus(res.data.supportCase.status);
      setPriority(res.data.supportCase.priority);
    });
  };

  useEffect(() => { load(); }, [id]);

  if (!detail) return <div className="container">Loading...</div>;
  const { supportCase, notes, history } = detail;

  return (
    <div className="container">
      <Link to="/staff/dashboard" className="btn btn-secondary btn-sm" style={{ marginBottom: '1rem' }}>← Back</Link>
      {msg && <div className="alert alert-success">{msg}</div>}
      <div className="card">
        <h2>{supportCase.subject} ({supportCase.caseNumber})</h2>
        <p><strong>Student:</strong> {supportCase.student?.fullName} | <strong>AI Summary:</strong> {supportCase.aiSummary}</p>
        <p style={{ marginTop: '0.5rem' }}>{supportCase.description}</p>
      </div>
      <div className="grid-2">
        <div className="card">
          <h3>Update Case</h3>
          <button className="btn btn-secondary btn-sm" style={{ marginBottom: '1rem' }} onClick={async () => {
            await apiClient.post(`/staff/cases/${id}/assign`, { note: 'Claimed by staff' });
            setMsg('Assigned to you.');
            load();
          }}>Assign to Me</button>
          <form onSubmit={async (e) => {
            e.preventDefault();
            await apiClient.put(`/staff/cases/${id}`, { status, priority, aiReviewedByStaff: true });
            setMsg('Case updated.');
            load();
          }}>
            <div className="form-group"><label>Status</label>
              <select className="form-control" value={status} onChange={(e) => setStatus(e.target.value)}>
                <option value="SUBMITTED">SUBMITTED</option><option value="ASSIGNED">ASSIGNED</option><option value="IN_PROGRESS">IN_PROGRESS</option><option value="AWAITING_STUDENT">AWAITING_STUDENT</option><option value="RESOLVED">RESOLVED</option><option value="CLOSED">CLOSED</option>
              </select>
            </div>
            <div className="form-group"><label>Priority</label>
              <select className="form-control" value={priority} onChange={(e) => setPriority(e.target.value)}>
                <option value="LOW">LOW</option><option value="MEDIUM">MEDIUM</option><option value="HIGH">HIGH</option><option value="URGENT">URGENT</option>
              </select>
            </div>
            <button className="btn btn-primary btn-sm">Save Changes</button>
          </form>
        </div>
        <div className="card">
          <h3>Notes & Replies</h3>
          {notes.map((n) => <div key={n.id} className="note-bubble"><strong>{n.author?.fullName}:</strong> <p>{n.content}</p></div>)}
          <form onSubmit={async (e) => {
            e.preventDefault();
            await apiClient.post(`/cases/${id}/notes`, { content: note, internalOnly: false });
            setNote('');
            load();
          }}>
            <textarea className="form-control" rows={2} value={note} onChange={(e) => setNote(e.target.value)} required />
            <button className="btn btn-success btn-sm" style={{ marginTop: '0.5rem' }}>Send Message</button>
          </form>
        </div>
      </div>
      <div className="card"><h3>History</h3>{history.map((h) => <div key={h.id} style={{ fontSize: '0.88rem' }}>{h.action}: {h.details}</div>)}</div>
    </div>
  );
}
