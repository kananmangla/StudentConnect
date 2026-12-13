import React, { useEffect, useState } from 'react';
import apiClient from '../api/apiClient';

export default function AdminManagePage() {
  const [users, setUsers] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [uForm, setUForm] = useState({ fullName: '', email: '', password: 'password123', role: 'STAFF', departmentId: '' });
  const [dForm, setDForm] = useState({ name: '', code: '', description: '', slaHours: 48 });
  const [msg, setMsg] = useState('');

  const load = () => {
    Promise.all([apiClient.get('/admin/users'), apiClient.get('/admin/departments')]).then(([u, d]) => {
      setUsers(u.data);
      setDepartments(d.data);
      if (d.data.length > 0 && !uForm.departmentId) setUForm((prev) => ({ ...prev, departmentId: d.data[0].id }));
    });
  };

  useEffect(() => { load(); }, []);

  return (
    <div className="container">
      <h1>Users & Departments</h1>
      {msg && <div className="alert alert-success">{msg}</div>}
      <div className="grid-2" style={{ marginTop: '1rem' }}>
        <div className="card">
          <h3>Create User</h3>
          <form onSubmit={async (e) => { e.preventDefault(); await apiClient.post('/admin/users', { ...uForm, departmentId: uForm.role === 'STAFF' ? Number(uForm.departmentId) : null }); setMsg('User created'); load(); }}>
            <div className="form-group"><label>Name</label><input className="form-control" value={uForm.fullName} onChange={(e) => setUForm({ ...uForm, fullName: e.target.value })} required /></div>
            <div className="form-group"><label>Email</label><input type="email" className="form-control" value={uForm.email} onChange={(e) => setUForm({ ...uForm, email: e.target.value })} required /></div>
            <div className="form-group"><label>Role</label><select className="form-control" value={uForm.role} onChange={(e) => setUForm({ ...uForm, role: e.target.value })}><option value="STAFF">STAFF</option><option value="STUDENT">STUDENT</option><option value="ADMIN">ADMIN</option></select></div>
            {uForm.role === 'STAFF' && (
              <div className="form-group"><label>Department</label><select className="form-control" value={uForm.departmentId} onChange={(e) => setUForm({ ...uForm, departmentId: e.target.value })}>{departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}</select></div>
            )}
            <button className="btn btn-primary btn-sm">Add User</button>
          </form>
        </div>
        <div className="card">
          <h3>Create Department</h3>
          <form onSubmit={async (e) => { e.preventDefault(); await apiClient.post('/admin/departments', { ...dForm, slaHours: Number(dForm.slaHours) }); setMsg('Department created'); load(); }}>
            <div className="form-group"><label>Name</label><input className="form-control" value={dForm.name} onChange={(e) => setDForm({ ...dForm, name: e.target.value })} required /></div>
            <div className="form-group"><label>Code</label><input className="form-control" value={dForm.code} onChange={(e) => setDForm({ ...dForm, code: e.target.value })} required /></div>
            <div className="form-group"><label>SLA Hours</label><input type="number" className="form-control" value={dForm.slaHours} onChange={(e) => setDForm({ ...dForm, slaHours: e.target.value })} required /></div>
            <button className="btn btn-primary btn-sm">Add Department</button>
          </form>
        </div>
      </div>
      <div className="card"><h3>Users ({users.length})</h3>{users.map((u) => <div key={u.id} style={{ padding: '0.35rem 0', borderBottom: '1px solid #f1f5f9' }}>{u.fullName} ({u.email}) — <strong>{u.role}</strong> {u.department ? `- ${u.department.name}` : ''}</div>)}</div>
    </div>
  );
}
