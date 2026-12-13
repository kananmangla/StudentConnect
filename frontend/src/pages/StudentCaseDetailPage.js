import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import apiClient from '../api/apiClient';

export default function StudentCaseDetailPage() {
  const { id } = useParams();
  const [detail, setDetail] = useState(null);
  const [message, setMessage] = useState('');
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [error, setError] = useState('');

  const loadDetail = () => {
    apiClient.get(`/cases/${id}`).then((res) => setDetail(res.data)).catch((err) => setError(err.response?.data?.message || 'Error'));
  };

  useEffect(() => { loadDetail(); }, [id]);

  if (error) return <div className="container"><div className="alert alert-error">{error}</div></div>;
  if (!detail) return <div className="container">Loading...</div>;

  const { supportCase, notes, history, feedback } = detail;
  const isResolved = supportCase.status === 'RESOLVED' || supportCase.status === 'CLOSED';

  return (
    <div className="container">
      <Link to="/student/dashboard" className="btn btn-secondary btn-sm" style={{ marginBottom: '1rem' }}>← Back</Link>
      <div className="card">
        <h2>{supportCase.subject} ({supportCase.caseNumber})</h2>
        <p><strong>Department:</strong> {supportCase.department?.name} | <strong>Status:</strong> {supportCase.status} | <strong>Priority:</strong> {supportCase.priority}</p>
        <p style={{ marginTop: '0.75rem' }}>{supportCase.description}</p>
      </div>
      <div className="grid-2">
        <div className="card">
          <h3>Messages</h3>
          {notes.map((n) => (
            <div key={n.id} className="note-bubble"><strong>{n.author?.fullName}:</strong> <p>{n.content}</p></div>
          ))}
          {!isResolved && (
            <form onSubmit={async (e) => {
              e.preventDefault();
              await apiClient.post(`/cases/${id}/notes`, { content: message, internalOnly: false });
              setMessage('');
              loadDetail();
            }}>
              <textarea className="form-control" rows={2} value={message} onChange={(e) => setMessage(e.target.value)} required />
              <button className="btn btn-primary btn-sm" style={{ marginTop: '0.5rem' }}>Send Reply</button>
            </form>
          )}
          {isResolved && !feedback && (
            <form onSubmit={async (e) => {
              e.preventDefault();
              await apiClient.post(`/student/cases/${id}/feedback`, { rating: Number(rating), comment });
              loadDetail();
            }} style={{ marginTop: '1rem' }}>
              <h4>Rate Resolution</h4>
              <select className="form-control" value={rating} onChange={(e) => setRating(e.target.value)}>
                <option value={5}>5 - Excellent</option><option value={4}>4 - Good</option><option value={3}>3 - Average</option><option value={2}>2 - Poor</option><option value={1}>1 - Very Poor</option>
              </select>
              <input className="form-control" style={{ marginTop: '0.5rem' }} placeholder="Comment..." value={comment} onChange={(e) => setComment(e.target.value)} />
              <button className="btn btn-success btn-sm" style={{ marginTop: '0.5rem' }}>Submit Feedback</button>
            </form>
          )}
          {feedback && <div className="alert alert-success" style={{ marginTop: '1rem' }}>Feedback: {feedback.rating}/5 — {feedback.comment}</div>}
        </div>
        <div className="card">
          <h3>Timeline</h3>
          {history.map((h) => <div key={h.id} style={{ padding: '0.4rem 0', borderBottom: '1px solid #f1f5f9', fontSize: '0.88rem' }}><strong>{h.action}:</strong> {h.details}</div>)}
        </div>
      </div>
    </div>
  );
}
