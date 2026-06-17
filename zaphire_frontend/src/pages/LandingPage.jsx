import { Link } from "react-router-dom";

const features = [
  {
    title: "Recruiter-first pipeline",
    body: "Create richer jobs, screen candidates, schedule interviews, and move people through a real hiring funnel.",
  },
  {
    title: "Candidate workspace",
    body: "Candidates can save roles, apply with resumes, track progress, and see what changed across each application.",
  },
  {
    title: "Event-driven backbone",
    body: "Notifications, screening, and pipeline updates are designed to work as connected services instead of isolated forms.",
  },
];

export default function LandingPage() {
  return (
    <div className="landing">
      <section className="hero-panel">
        <div className="hero-copy">
          <p className="eyebrow">Microservice ATS platform</p>
          <h1>Hire with less spreadsheet gravity and more signal.</h1>
          <p className="hero-text">
            ZapHire now supports recruiter-owned jobs, screening-driven shortlists,
            interview coordination, saved jobs, and candidate-facing tracking in one
            connected flow.
          </p>
          <div className="hero-actions">
            <Link className="primary-button" to="/jobs">
              Browse Jobs
            </Link>
            <Link className="secondary-button" to="/register">
              Create Account
            </Link>
          </div>
        </div>
        <div className="hero-metric-grid">
          <article>
            <strong>Recruiter Hub</strong>
            <span>Create roles, review pipeline, schedule interviews.</span>
          </article>
          <article>
            <strong>Candidate Hub</strong>
            <span>Save roles, apply quickly, follow every stage.</span>
          </article>
          <article>
            <strong>Screening Engine</strong>
            <span>Weighted skills, experience, keyword fit, and recommendations.</span>
          </article>
        </div>
      </section>

      <section className="feature-grid">
        {features.map((feature) => (
          <article key={feature.title} className="feature-card">
            <h3>{feature.title}</h3>
            <p>{feature.body}</p>
          </article>
        ))}
      </section>
    </div>
  );
}
