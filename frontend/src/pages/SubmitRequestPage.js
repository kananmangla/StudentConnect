import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import apiClient from '../api/apiClient';

export default function SubmitRequestPage() {
  const navigate = useNavigate();
  const [subject, setSubject] = useState('');
  const [description, setDescription] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [createdCases, setCreatedCases] = useState(null);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const { data } = await apiClient.post('/student/cases', { subject, description });
      setCreatedCases(data);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to submit request.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="container" style={{ maxWidth: '760px' }}>
      <div className="card">
        <h2>Submit a Support Request</h2>
        <p style={{ color: '#64748b', marginBottom: '1.25rem' }}>Describe your issue and AI will classify, prioritize, and route it.</p>
        {error && <div className="alert alert-error">{error}</div>}
        {!createdCases ? (
          <form onSubmit={handleSubmit}>
            <div className="form-group"><label>Subject</label><input type="text" className="form-control" value={subject} onChange={(e) => setSubject(e.target.value)} required /></div>
            <div className="form-group"><label>Description</label><textarea className="form-control" rows={5} value={description} onChange={(e) => setDescription(e.target.value)} required /></div>
            <button type="submit" className="btn btn-primary" disabled={submitting}>{submitting ? 'Analyzing with AI...' : 'Submit Request'}</button>
          </form>
        ) : (
          <div>
            <div className="alert alert-success">Request triaged and routed ({createdCases.length} case(s) created).</div>
            {createdCases.map((sc) => (
              <div key={sc.id} className="card" style={{ background: '#f8fafc' }}>
                <strong>{sc.caseNumber}</strong> — {sc.department?.name} ({sc.priority})
                <p style={{ marginTop: '0.4rem' }}>{sc.aiSummary}</p>
                <button className="btn btn-primary btn-sm" style={{ marginTop: '0.5rem' }} onClick={() => navigate(`/student/cases/${sc.id}`)}>Track Case</button>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
