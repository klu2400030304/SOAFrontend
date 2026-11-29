import { Route, Routes } from 'react-router-dom';
import { ConsoleLayout, ProtectedRoute, PublicLayout, RoleRoute } from './components/Layouts';
import Home from './pages/Home';
import About from './pages/About';
import Verify from './pages/Verify';
import { Login, Register } from './pages/Auth';
import NotFound, { Forbidden } from './pages/NotFound';
import Dashboard from './pages/console/Dashboard';
import NewApplication from './pages/console/NewApplication';
import Applications from './pages/console/Applications';
import ApplicationDetail from './pages/console/ApplicationDetail';
import Certificates from './pages/console/Certificates';
import CertificateView from './pages/console/CertificateView';
import VerificationLog from './pages/console/VerificationLog';
import Users from './pages/console/Users';
import Profile from './pages/console/Profile';

const INSTITUTION = ['INSTITUTION'];
const ADMIN = ['ADMIN'];

export default function App() {
  return (
    <Routes>
      {/* Public website */}
      <Route element={<PublicLayout />}>
        <Route index element={<Home />} />
        <Route path="about" element={<About />} />
        <Route path="verify" element={<Verify />} />
        <Route path="verify/:certificateId" element={<Verify />} />
        <Route path="forbidden" element={<Forbidden />} />
        <Route path="*" element={<NotFound />} />
      </Route>

      <Route path="login" element={<Login />} />
      <Route path="register" element={<Register />} />

      {/* Logged-in area. The menu and pages depend on the role (the backend checks roles again). */}
      <Route
        path="app"
        element={
          <ProtectedRoute>
            <ConsoleLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<Dashboard />} />
        <Route path="applications" element={<Applications />} />
        <Route
          path="applications/new"
          element={
            <RoleRoute roles={INSTITUTION}>
              <NewApplication />
            </RoleRoute>
          }
        />
        <Route path="applications/:id" element={<ApplicationDetail />} />
        <Route path="certificates" element={<Certificates />} />
        <Route path="certificates/:certificateId" element={<CertificateView />} />
        <Route
          path="verification-log"
          element={
            <RoleRoute roles={ADMIN}>
              <VerificationLog />
            </RoleRoute>
          }
        />
        <Route
          path="users"
          element={
            <RoleRoute roles={ADMIN}>
              <Users />
            </RoleRoute>
          }
        />
        <Route path="profile" element={<Profile />} />
        <Route path="*" element={<NotFound />} />
      </Route>
    </Routes>
  );
}
