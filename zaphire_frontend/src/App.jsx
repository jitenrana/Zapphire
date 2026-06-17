import { Navigate, Route, Routes } from "react-router-dom";
import Layout from "./components/Layout";
import ProtectedRoute from "./components/ProtectedRoute";
import { useAuth } from "./context/AuthContext";
import CandidateDashboard from "./pages/CandidateDashboard";
import JobsPage from "./pages/JobsPage";
import LandingPage from "./pages/LandingPage";
import LoginPage from "./pages/LoginPage";
import RecruiterDashboard from "./pages/RecruiterDashboard";
import RegisterPage from "./pages/RegisterPage";

export default function App() {
  const { session } = useAuth();

  return (
    <Layout>
      <Routes>
        <Route path="/" element={<LandingPage />} />
        <Route path="/jobs" element={<JobsPage />} />
        <Route
          path="/login"
          element={
            session ? (
              <Navigate
                to={session.role === "JOB_SEEKER" ? "/candidate" : "/recruiter"}
                replace
              />
            ) : (
              <LoginPage />
            )
          }
        />
        <Route
          path="/register"
          element={
            session ? (
              <Navigate
                to={session.role === "JOB_SEEKER" ? "/candidate" : "/recruiter"}
                replace
              />
            ) : (
              <RegisterPage />
            )
          }
        />
        <Route
          path="/candidate"
          element={
            <ProtectedRoute allow={["JOB_SEEKER"]}>
              <CandidateDashboard />
            </ProtectedRoute>
          }
        />
        <Route
          path="/recruiter"
          element={
            <ProtectedRoute allow={["RECRUITER", "ADMIN"]}>
              <RecruiterDashboard />
            </ProtectedRoute>
          }
        />
      </Routes>
    </Layout>
  );
}
