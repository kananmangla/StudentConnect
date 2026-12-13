import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import Navbar from './components/Navbar';
import LandingPage from './pages/LandingPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import StudentDashboard from './pages/StudentDashboard';
import SubmitRequestPage from './pages/SubmitRequestPage';
import StudentCaseDetailPage from './pages/StudentCaseDetailPage';
import StaffDashboard from './pages/StaffDashboard';
import StaffCaseManagePage from './pages/StaffCaseManagePage';
import AdminDashboard from './pages/AdminDashboard';
import AdminManagePage from './pages/AdminManagePage';

function ProtectedRoute({ children, allowedRoles }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (allowedRoles && !allowedRoles.includes(user.role)) return <Navigate to="/" replace />;
  return children;
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Navbar />
        <Routes>
          <Route path="/" element={<LandingPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/student/dashboard" element={<ProtectedRoute allowedRoles={['STUDENT']}><StudentDashboard /></ProtectedRoute>} />
          <Route path="/student/submit" element={<ProtectedRoute allowedRoles={['STUDENT']}><SubmitRequestPage /></ProtectedRoute>} />
          <Route path="/student/cases/:id" element={<ProtectedRoute allowedRoles={['STUDENT']}><StudentCaseDetailPage /></ProtectedRoute>} />
          <Route path="/staff/dashboard" element={<ProtectedRoute allowedRoles={['STAFF', 'ADMIN']}><StaffDashboard /></ProtectedRoute>} />
          <Route path="/staff/cases/:id" element={<ProtectedRoute allowedRoles={['STAFF', 'ADMIN']}><StaffCaseManagePage /></ProtectedRoute>} />
          <Route path="/admin/dashboard" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminDashboard /></ProtectedRoute>} />
          <Route path="/admin/manage" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminManagePage /></ProtectedRoute>} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
