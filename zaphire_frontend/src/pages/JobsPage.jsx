import { useEffect, useMemo, useState } from "react";
import SectionCard from "../components/SectionCard";
import StatusBadge from "../components/StatusBadge";
import { apiFetch } from "../lib/api";
import { useAuth } from "../context/AuthContext";

const initialApplyForm = {
  applicantName: "",
  mobileNumber: "",
  address: "",
  city: "",
  linkedinUrl: "",
  totalExperience: 0,
  skills: "",
  currentCompany: "",
  currentDesignation: "",
  currentCTC: "",
  expectedCTC: "",
  noticePeriod: "",
  coverLetter: "",
  resume: null,
};

export default function JobsPage() {
  const { session } = useAuth();
  const [jobs, setJobs] = useState([]);
  const [filters, setFilters] = useState({
    keyword: "",
    location: "",
    department: "",
    employmentType: "",
    workMode: "",
  });
  const [selectedJob, setSelectedJob] = useState(null);
  const [applyForm, setApplyForm] = useState(initialApplyForm);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const canApply = session?.role === "JOB_SEEKER";

  const queryString = useMemo(() => {
    const params = new URLSearchParams();
    Object.entries(filters).forEach(([key, value]) => {
      if (value) params.set(key, value);
    });
    return params.toString();
  }, [filters]);

  useEffect(() => {
    setLoading(true);
    apiFetch(`/api/jobs/filter${queryString ? `?${queryString}` : ""}`)
      .then((response) => setJobs(response.data?.content || []))
      .catch((loadError) => setError(loadError.message))
      .finally(() => setLoading(false));
  }, [queryString]);

  async function handleSave(jobId) {
    try {
      const response = await apiFetch(`/api/applications/saved/${jobId}`, {
        method: "POST",
      });
      setMessage(response.message);
    } catch (saveError) {
      setError(saveError.message);
    }
  }

  async function handleApply(event) {
    event.preventDefault();
    if (!selectedJob) return;

    const formData = new FormData();
    Object.entries(applyForm).forEach(([key, value]) => {
      if (value !== null && value !== "") {
        formData.append(key, value);
      }
    });
    formData.set("jobId", String(selectedJob.id));

    try {
      const response = await apiFetch("/api/applications/apply", {
        method: "POST",
        body: formData,
      });
      setMessage(response.message);
      setApplyForm(initialApplyForm);
      setSelectedJob(null);
    } catch (applyError) {
      setError(applyError.message);
    }
  }

  return (
    <div className="page-grid">
      <SectionCard
        title="Opportunity board"
        subtitle="Filter live roles and jump into the pipeline in a few clicks."
      >
        <div className="filter-grid">
          <input
            placeholder="Keyword or company"
            value={filters.keyword}
            onChange={(event) =>
              setFilters((current) => ({ ...current, keyword: event.target.value }))
            }
          />
          <input
            placeholder="Location"
            value={filters.location}
            onChange={(event) =>
              setFilters((current) => ({ ...current, location: event.target.value }))
            }
          />
          <input
            placeholder="Department"
            value={filters.department}
            onChange={(event) =>
              setFilters((current) => ({
                ...current,
                department: event.target.value,
              }))
            }
          />
          <select
            value={filters.employmentType}
            onChange={(event) =>
              setFilters((current) => ({
                ...current,
                employmentType: event.target.value,
              }))
            }
          >
            <option value="">Employment type</option>
            <option value="FULL_TIME">Full time</option>
            <option value="PART_TIME">Part time</option>
            <option value="CONTRACT">Contract</option>
            <option value="INTERN">Intern</option>
            <option value="FREELANCE">Freelance</option>
          </select>
          <select
            value={filters.workMode}
            onChange={(event) =>
              setFilters((current) => ({ ...current, workMode: event.target.value }))
            }
          >
            <option value="">Work mode</option>
            <option value="REMOTE">Remote</option>
            <option value="HYBRID">Hybrid</option>
            <option value="ONSITE">On-site</option>
          </select>
        </div>

        {message && <p className="success-text">{message}</p>}
        {error && <p className="error-text">{error}</p>}
        {loading ? (
          <p className="muted-text">Loading jobs...</p>
        ) : (
          <div className="card-grid">
            {jobs.map((job) => (
              <article key={job.id} className="job-card">
                <div className="job-card-header">
                  <div>
                    <h3>{job.title}</h3>
                    <p>{job.companyName}</p>
                  </div>
                  <StatusBadge value={job.status} />
                </div>
                <p className="job-summary">{job.summary}</p>
                <div className="job-meta">
                  <span>{job.location}</span>
                  <span>{job.department}</span>
                  <span>{job.workMode}</span>
                  <span>{job.employmentType}</span>
                </div>
                <p className="tiny-text">
                  Required skills: {job.requiredSkills}
                </p>
                <div className="inline-actions">
                  {canApply && (
                    <>
                      <button
                        className="primary-button"
                        onClick={() => setSelectedJob(job)}
                      >
                        Apply
                      </button>
                      <button
                        className="secondary-button"
                        onClick={() => handleSave(job.id)}
                      >
                        Save
                      </button>
                    </>
                  )}
                </div>
              </article>
            ))}
          </div>
        )}
      </SectionCard>

      {selectedJob && (
        <SectionCard
          title={`Apply for ${selectedJob.title}`}
          subtitle={`${selectedJob.companyName} · ${selectedJob.location}`}
          actions={
            <button
              className="ghost-button"
              onClick={() => setSelectedJob(null)}
            >
              Close
            </button>
          }
        >
          <form className="form-grid" onSubmit={handleApply}>
            <input
              placeholder="Full name"
              value={applyForm.applicantName}
              onChange={(event) =>
                setApplyForm((current) => ({
                  ...current,
                  applicantName: event.target.value,
                }))
              }
              required
            />
            <input
              placeholder="Mobile number"
              value={applyForm.mobileNumber}
              onChange={(event) =>
                setApplyForm((current) => ({
                  ...current,
                  mobileNumber: event.target.value,
                }))
              }
              required
            />
            <input
              placeholder="City"
              value={applyForm.city}
              onChange={(event) =>
                setApplyForm((current) => ({ ...current, city: event.target.value }))
              }
            />
            <input
              type="number"
              min="0"
              placeholder="Years of experience"
              value={applyForm.totalExperience}
              onChange={(event) =>
                setApplyForm((current) => ({
                  ...current,
                  totalExperience: event.target.value,
                }))
              }
              required
            />
            <input
              placeholder="Current company"
              value={applyForm.currentCompany}
              onChange={(event) =>
                setApplyForm((current) => ({
                  ...current,
                  currentCompany: event.target.value,
                }))
              }
            />
            <input
              placeholder="Current designation"
              value={applyForm.currentDesignation}
              onChange={(event) =>
                setApplyForm((current) => ({
                  ...current,
                  currentDesignation: event.target.value,
                }))
              }
            />
            <textarea
              className="full-span"
              placeholder="Skills"
              value={applyForm.skills}
              onChange={(event) =>
                setApplyForm((current) => ({ ...current, skills: event.target.value }))
              }
              required
            />
            <textarea
              className="full-span"
              placeholder="Cover letter"
              value={applyForm.coverLetter}
              onChange={(event) =>
                setApplyForm((current) => ({
                  ...current,
                  coverLetter: event.target.value,
                }))
              }
            />
            <label className="upload-field full-span">
              Resume
              <input
                type="file"
                accept=".pdf,.doc,.docx"
                onChange={(event) =>
                  setApplyForm((current) => ({
                    ...current,
                    resume: event.target.files?.[0] || null,
                  }))
                }
              />
            </label>
            <button className="primary-button full-span">Submit application</button>
          </form>
        </SectionCard>
      )}
    </div>
  );
}
