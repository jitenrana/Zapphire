import { useEffect, useState } from "react";
import SectionCard from "../components/SectionCard";
import StatusBadge from "../components/StatusBadge";
import { apiFetch } from "../lib/api";
import { useAuth } from "../context/AuthContext";

export default function CandidateDashboard() {
  const { profile, refreshProfile } = useAuth();
  const [applications, setApplications] = useState([]);
  const [savedJobs, setSavedJobs] = useState([]);
  const [activity, setActivity] = useState([]);
  const [interviews, setInterviews] = useState([]);
  const [selectedApplication, setSelectedApplication] = useState(null);
  const [form, setForm] = useState(null);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    if (!profile) return;
    setForm({
      name: profile.name || "",
      companyName: profile.companyName || "",
      phoneNumber: profile.phoneNumber || "",
      title: profile.title || "",
      city: profile.city || "",
      bio: profile.bio || "",
      skills: profile.skills || "",
      yearsOfExperience: profile.yearsOfExperience || 0,
    });
    loadCandidateData();
  }, [profile]);

  async function loadCandidateData() {
    try {
      const [applicationsResponse, savedJobsResponse] = await Promise.all([
        apiFetch("/api/applications/my-applications"),
        apiFetch("/api/applications/saved"),
      ]);
      setApplications(applicationsResponse.data?.content || []);
      setSavedJobs(savedJobsResponse.data?.content || []);
    } catch (loadError) {
      setError(loadError.message);
    }
  }

  async function selectApplication(applicationId) {
    setSelectedApplication(applicationId);
    try {
      const [activityResponse, interviewsResponse] = await Promise.all([
        apiFetch(`/api/applications/${applicationId}/activity`),
        apiFetch(`/api/applications/${applicationId}/interviews`),
      ]);
      setActivity(activityResponse.data?.content || []);
      setInterviews(interviewsResponse.data?.content || []);
    } catch (loadError) {
      setError(loadError.message);
    }
  }

  async function updateProfile(event) {
    event.preventDefault();
    try {
      await apiFetch("/api/users/me", {
        method: "PATCH",
        body: JSON.stringify({
          ...form,
          yearsOfExperience: Number(form.yearsOfExperience || 0),
        }),
      });
      await refreshProfile();
      setMessage("Profile updated.");
    } catch (saveError) {
      setError(saveError.message);
    }
  }

  async function removeSavedJob(jobId) {
    try {
      await apiFetch(`/api/applications/saved/${jobId}`, { method: "DELETE" });
      await loadCandidateData();
    } catch (removeError) {
      setError(removeError.message);
    }
  }

  return (
    <div className="page-grid">
      <SectionCard
        title="Candidate profile"
        subtitle="Keep your profile fresh so applications feel lightweight."
      >
        {form && (
          <form className="form-grid" onSubmit={updateProfile}>
            <input
              value={form.name}
              onChange={(event) =>
                setForm((current) => ({ ...current, name: event.target.value }))
              }
              placeholder="Full name"
            />
            <input
              value={form.phoneNumber}
              onChange={(event) =>
                setForm((current) => ({
                  ...current,
                  phoneNumber: event.target.value,
                }))
              }
              placeholder="Phone number"
            />
            <input
              value={form.city}
              onChange={(event) =>
                setForm((current) => ({ ...current, city: event.target.value }))
              }
              placeholder="City"
            />
            <input
              value={form.title}
              onChange={(event) =>
                setForm((current) => ({ ...current, title: event.target.value }))
              }
              placeholder="Title"
            />
            <input
              type="number"
              min="0"
              value={form.yearsOfExperience}
              onChange={(event) =>
                setForm((current) => ({
                  ...current,
                  yearsOfExperience: event.target.value,
                }))
              }
              placeholder="Years of experience"
            />
            <textarea
              className="full-span"
              value={form.skills}
              onChange={(event) =>
                setForm((current) => ({ ...current, skills: event.target.value }))
              }
              placeholder="Skills"
            />
            <textarea
              className="full-span"
              value={form.bio}
              onChange={(event) =>
                setForm((current) => ({ ...current, bio: event.target.value }))
              }
              placeholder="Short bio"
            />
            <button className="primary-button full-span">Save profile</button>
          </form>
        )}
        {message && <p className="success-text">{message}</p>}
        {error && <p className="error-text">{error}</p>}
      </SectionCard>

      <SectionCard
        title="My applications"
        subtitle="Watch the pipeline move and inspect each activity trail."
      >
        <div className="stack-list">
          {applications.map((application) => (
            <button
              key={application.id}
              className={`list-row ${selectedApplication === application.id ? "active" : ""}`}
              onClick={() => selectApplication(application.id)}
            >
              <div>
                <strong>{application.jobTitle}</strong>
                <span>{application.companyName}</span>
              </div>
              <StatusBadge value={application.status} />
            </button>
          ))}
        </div>
      </SectionCard>

      <SectionCard
        title="Saved jobs"
        subtitle="Roles you want to come back to before applying."
      >
        <div className="stack-list">
          {savedJobs.map((job) => (
            <div key={job.id} className="list-row static">
              <div>
                <strong>{job.jobTitle}</strong>
                <span>
                  {job.companyName} · {job.location}
                </span>
              </div>
              <div className="inline-actions">
                <StatusBadge value={job.jobStatus} />
                <button
                  className="ghost-button"
                  onClick={() => removeSavedJob(job.jobId)}
                >
                  Remove
                </button>
              </div>
            </div>
          ))}
        </div>
      </SectionCard>

      {selectedApplication && (
        <SectionCard
          title="Application timeline"
          subtitle="Status changes and interview checkpoints for the selected application."
        >
          <div className="two-column">
            <div className="stack-list">
              {activity.map((item) => (
                <article key={item.id} className="timeline-card">
                  <strong>{item.title}</strong>
                  <p>{item.description}</p>
                  <small>
                    {item.actorRole} · {item.createdAt}
                  </small>
                </article>
              ))}
            </div>
            <div className="stack-list">
              {interviews.map((interview) => (
                <article key={interview.id} className="timeline-card">
                  <strong>{interview.interviewTitle}</strong>
                  <p>
                    {interview.interviewType} · {interview.scheduledAt}
                  </p>
                  <small>
                    {interview.interviewerName} · {interview.status}
                  </small>
                </article>
              ))}
            </div>
          </div>
        </SectionCard>
      )}
    </div>
  );
}
