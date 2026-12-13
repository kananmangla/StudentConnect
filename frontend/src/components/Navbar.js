import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import apiClient from '../api/apiClient';

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [showNotifs, setShowNotifs] = useState(false);

  const loadNotifications = async () => {
    if (!user) return;
    try {
      const [listRes, countRes] = await Promise.all([
        apiClient.get('/notifications'),
        apiClient.get('/notifications/unread-count'),
      ]);
      setNotifications(listRes.data);
      setUnreadCount(countRes.data.count || 0);
    } catch (err) {}
  };

  useEffect(() => {
    loadNotifications();
    const timer = setInterval(loadNotifications, 20000);
    return () => clearInterval(timer);
  }, [user]);

  const handleMarkRead = async (notif) => {
    try {
      await apiClient.put(`/notifications/${notif.id}/read`);
      loadNotifications();
      setShowNotifs(false);
      if (notif.caseId) {
        navigate(user.role === 'STUDENT' ? `/student/cases/${notif.caseId}` : `/staff/cases/${notif.caseId}`);
      }
    } catch (err) {}
  };

  return (
    <nav className="navbar">
      <Link to="/" className="navbar-brand">
        StudentConnect <span>AI Triage</span>
      </Link>

      <div className="navbar-links">
        {!user && (
          <>
            <Link to="/">Home</Link>
            <Link to="/login">Login</Link>
            <Link to="/register" className="btn btn-primary btn-sm">Student Register</Link>
          </>
        )}
        {user && user.role === 'STUDENT' && (
          <>
            <Link to="/student/dashboard">My Cases</Link>
            <Link to="/student/submit">New Support Request</Link>
          </>
        )}
        {user && user.role === 'STAFF' && (
          <Link to="/staff/dashboard">Department Queue ({user.departmentName})</Link>
        )}
        {user && user.role === 'ADMIN' && (
          <>
            <Link to="/admin/dashboard">Analytics & All Cases</Link>
            <Link to="/admin/manage">Users & Departments</Link>
          </>
        )}
        {user && (
          <>
            <div className="notif-dropdown">
              <button className="btn btn-secondary btn-sm" onClick={() => setShowNotifs(!showNotifs)}>
                Notifications {unreadCount > 0 ? `(${unreadCount})` : ''}
              </button>
              {showNotifs && (
                <div className="notif-panel">
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '0.5rem' }}>
                    <strong>Notifications</strong>
                    <button className="btn btn-sm btn-secondary" onClick={async () => {
                      await apiClient.put('/notifications/read-all');
                      loadNotifications();
                    }}>Mark all read</button>
                  </div>
                  {notifications.length === 0 ? (
                    <p style={{ color: '#64748b', fontSize: '0.85rem' }}>No notifications yet.</p>
                  ) : (
                    notifications.slice(0, 10).map((n) => (
                      <div key={n.id} className={`notif-item ${!n.read ? 'unread' : ''}`} onClick={() => handleMarkRead(n)}>
                        <div style={{ fontWeight: 600 }}>{n.title}</div>
                        <div style={{ color: '#475569' }}>{n.message}</div>
                      </div>
                    ))
                  )}
                </div>
              )}
            </div>
            <span style={{ fontSize: '0.85rem', color: '#94a3b8' }}>{user.fullName} ({user.role})</span>
            <button onClick={() => { logout(); navigate('/login'); }} className="btn btn-danger btn-sm">Logout</button>
          </>
        )}
      </div>
    </nav>
  );
}
