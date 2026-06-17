import { Link, NavLink } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function Layout({ children }) {
  const { isAuthenticated, session, logout } = useAuth();

  return (
    <div className="shell">
      <header className="topbar">
        <Link to="/" className="brand">
          <span className="brand-mark">Z</span>
          <div>
            <strong>ZapHire</strong>
            <small>Hiring cockpit for modern teams</small>
          </div>
        </Link>

        <nav className="nav">
          <NavLink to="/jobs">Jobs</NavLink>
          {!isAuthenticated && <NavLink to="/login">Login</NavLink>}
          {!isAuthenticated && <NavLink to="/register">Register</NavLink>}
          {session?.role === "JOB_SEEKER" && (
            <NavLink to="/candidate">Candidate Hub</NavLink>
          )}
          {(session?.role === "RECRUITER" || session?.role === "ADMIN") && (
            <NavLink to="/recruiter">Recruiter Hub</NavLink>
          )}
          {isAuthenticated && (
            <button className="ghost-button" onClick={logout}>
              Logout
            </button>
          )}
        </nav>
      </header>
      <main className="content">{children}</main>
    </div>
  );
}
