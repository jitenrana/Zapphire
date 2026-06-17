import { useEffect, useMemo, useState } from "react";
import SectionCard from "../components/SectionCard";
import StatusBadge from "../components/StatusBadge";
import { apiFetch } from "../lib/api";
import { useAuth } from "../context/AuthContext";

const initialJobForm = {
  title: "",
  summary: "",
  description: "",
  companyName: "",
  location: "",
  department: "",
  requiredSkills: "",
  preferredSkills: "",
  experienceRequired: 0,
  employmentType: "FULL_TIME",
  workMode: "HYBRID",
  openings: 1,
  minSalary: "",
  maxSalary: "",
  applicationDeadline: "",
  benefits: "",
  interviewProcess: "",
  status: "OPEN",
};

const initialInterviewForm = {
  applicationId: "",
  interviewTitle: "",
  interviewType: "Technical",
  interviewerName: "",
  interviewerEmail: "",
  scheduledAt: "",
  durationMinutes: 45,
  meetingLink: "",
  location: "",
  notes: "",
};

export default function RecruiterDashboard() {
  const { profile } = useAuth();
  const [jobForm, setJobForm] = useState(initialJobForm);
  const [interviewForm, setInterviewForm] = useState(initialInterviewForm);
  const [pipeline, setPipeline] = useState(null);
  const [jobs, setJobs] = useState([]);
  const [applications, setApplications] = useState([]);
  const [screening, setScreening] = useState([]);
  const [selectedJob, setSelectedJob] = useState(null);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    if (!profile) return;
    setJobForm((current) => ({
      ...current,
      companyName: current.companyName || profile.companyName || "",
    }));
    loadRecruiterData();
  }, [profile]);

  const metrics = useMemo(() => {
    if (!pipeline) return [];
    return [
      { label: "Total", value: pipeline.totalApplications },
      { label: "Shortlisted", value: pipeline.shortlisted },
      { label: "Interviews", value: pipeline.interviewsScheduled },
      { label: "Offers", value: pipeline.offered },
      { label: "Hired", value: pipeline.hired },
    ];
  }, [pipeline]);

  async function loadRecruiterData() {
    try {
      const [jobsResponse, pipelineResponse] = await Promise.all([
        apiFetch("/api/jobs/my-jobs"),
        apiFetch("/api/applications/pipeline/summary"),
      ]);
      setJobs(jobsResponse.data?.content || []);
      setPipeline(pipelineResponse.data);
    } catch (loadError) {
      setError(loadError.message);
    }
  }

  async function selectJob(job) {
    setSelectedJob(job);
    try {
      const [applicationsResponse, screeningResponse] = await Promise.all([
        apiFetch(`/api/applications/job/${job.id}`),
        apiFetch(`/api/screening/ranked/${job.id}`),
      ]);
      setApplications(applicationsResponse.data?.content || []);
      setScreening(screeningResponse.data?.content || []);
    } catch (loadError) {
      setApplications([]);
      setScreening([]);
      setError(loadError.message);
    }
  }

  async function createJob(event) {
    event.preventDefault();
    try {
      await apiFetch("/api/jobs", {
        method: "POST",
        body: JSON.stringify({
          ...jobForm,
          experienceRequired: Number(jobForm.experienceRequired),
          openings: Number(jobForm.openings),
          minSalary: jobForm.minSalary ? Number(jobForm.minSalary) : null,
          maxSalary: jobForm.maxSalary ? Number(jobForm.maxSalary) : null,
          applicationDeadline: jobForm.applicationDeadline
            ? new Date(jobForm.applicationDeadline).toISOString().slice(0, 19)
            : null,
        }),
      });
      setMessage("Job created successfully.");
      setJobForm({
        ...initialJobForm,
        companyName: profile?.companyName || "",
      });
      await loadRecruiterData();
    } catch (createError) {
      setError(createError.message);
    }
  }

  async function runScreening(applicationId) {
    try {
      await apiFetch(`/api/screening/screen/${applicationId}`, { method: "POST" });
      if (selectedJob) {
        await selectJob(selectedJob);
      }
    } catch (screenError) {
      setError(screenError.message);
    }
  }

  async function updateStatus(applicationId, status) {
    try {
      await apiFetch(`/api/applications/${applicationId}/status`, {
        method: "PATCH",
        body: JSON.stringify({
          status,
          adminRemarks: `Updated from recruiter hub to ${status}.`,
        }),
      });
      if (selectedJob) {
        await selectJob(selectedJob);
      }
    } catch (statusError) {
      setError(statusError.message);
    }
  }

  async function scheduleInterview(event) {
    event.preventDefault();
    try {
      await apiFetch(
        `/api/applications/${interviewForm.applicationId}/interviews`,
        {
          method: "POST",
          body: JSON.stringify({
            ...interviewForm,
            durationMinutes: Number(interviewForm.durationMinutes),
            scheduledAt: new Date(interviewForm.scheduledAt)
              .toISOString()
              .slice(0, 19),
          }),
        }
      );
      setMessage("Interview scheduled.");
      setInterviewForm(initialInterviewForm);
      if (selectedJob) {
        await selectJob(selectedJob);
      }
    } catch (scheduleError) {
      setError(scheduleError.message);
    }
  }

  return (
    <div className="page-grid">
      <SectionCard
        title="Pipeline snapshot"
        subtitle="A quick read on what your hiring flow looks like right now."
      >
        <div className="metric-strip">
          {metrics.map((metric) => (
            <article key={metric.label} className="metric-card">
              <strong>{metric.value}</strong>
              <span>{metric.label}</span>
            </article>
          ))}
        </div>
      </SectionCard>

      <SectionCard
        title="Create a role"
        subtitle="Publish richer jobs that the screening engine can actually use."
      >
        <form className="form-grid" onSubmit={createJob}>
          <input
            placeholder="Job title"
            value={jobForm.title}
            onChange={(event) =>
              setJobForm((current) => ({ ...current, title: event.target.value }))
            }
            required
          />
          <input
            placeholder="Company name"
            value={jobForm.companyName}
            onChange={(event) =>
              setJobForm((current) => ({
                ...current,
                companyName: event.target.value,
              }))
            }
            required
          />
          <input
            placeholder="Summary"
            value={jobForm.summary}
            onChange={(event) =>
              setJobForm((current) => ({ ...current, summary: event.target.value }))
            }
            required
          />
          <input
            placeholder="Location"
            value={jobForm.location}
            onChange={(event) =>
              setJobForm((current) => ({ ...current, location: event.target.value }))
            }
            required
          />
          <input
            placeholder="Department"
            value={jobForm.department}
            onChange={(event) =>
              setJobForm((current) => ({
                ...current,
                department: event.target.value,
              }))
            }
            required
          />
          <input
            type="number"
            min="0"
            placeholder="Experience required"
            value={jobForm.experienceRequired}
            onChange={(event) =>
              setJobForm((current) => ({
                ...current,
                experienceRequired: event.target.value,
              }))
            }
            required
          />
          <select
            value={jobForm.employmentType}
            onChange={(event) =>
              setJobForm((current) => ({
                ...current,
                employmentType: event.target.value,
              }))
            }
          >
            <option value="FULL_TIME">Full time</option>
            <option value="PART_TIME">Part time</option>
            <option value="CONTRACT">Contract</option>
            <option value="INTERN">Intern</option>
            <option value="FREELANCE">Freelance</option>
          </select>
          <select
            value={jobForm.workMode}
            onChange={(event) =>
              setJobForm((current) => ({ ...current, workMode: event.target.value }))
            }
          >
            <option value="HYBRID">Hybrid</option>
            <option value="REMOTE">Remote</option>
            <option value="ONSITE">On-site</option>
          </select>
          <input
            type="number"
            min="1"
            placeholder="Openings"
            value={jobForm.openings}
            onChange={(event) =>
              setJobForm((current) => ({ ...current, openings: event.target.value }))
            }
          />
          <input
            type="number"
            placeholder="Min salary"
            value={jobForm.minSalary}
            onChange={(event) =>
              setJobForm((current) => ({ ...current, minSalary: event.target.value }))
            }
          />
          <input
            type="number"
            placeholder="Max salary"
            value={jobForm.maxSalary}
            onChange={(event) =>
              setJobForm((current) => ({ ...current, maxSalary: event.target.value }))
            }
          />
          <input
            type="datetime-local"
            value={jobForm.applicationDeadline}
            onChange={(event) =>
              setJobForm((current) => ({
                ...current,
                applicationDeadline: event.target.value,
              }))
            }
          />
          <textarea
            className="full-span"
            placeholder="Description"
            value={jobForm.description}
            onChange={(event) =>
              setJobForm((current) => ({
                ...current,
                description: event.target.value,
              }))
            }
            required
          />
          <textarea
            className="full-span"
            placeholder="Required skills"
            value={jobForm.requiredSkills}
            onChange={(event) =>
              setJobForm((current) => ({
                ...current,
                requiredSkills: event.target.value,
              }))
            }
            required
          />
          <textarea
            className="full-span"
            placeholder="Preferred skills"
            value={jobForm.preferredSkills}
            onChange={(event) =>
              setJobForm((current) => ({
                ...current,
                preferredSkills: event.target.value,
              }))
            }
          />
          <textarea
            className="full-span"
            placeholder="Benefits"
            value={jobForm.benefits}
            onChange={(event) =>
              setJobForm((current) => ({ ...current, benefits: event.target.value }))
            }
          />
          <textarea
            className="full-span"
            placeholder="Interview process"
            value={jobForm.interviewProcess}
            onChange={(event) =>
              setJobForm((current) => ({
                ...current,
                interviewProcess: event.target.value,
              }))
            }
          />
          <button className="primary-button full-span">Publish job</button>
        </form>
        {message && <p className="success-text">{message}</p>}
        {error && <p className="error-text">{error}</p>}
      </SectionCard>

      <SectionCard
        title="My jobs"
        subtitle="Select a role to inspect applications and screening."
      >
        <div className="stack-list">
          {jobs.map((job) => (
            <button
              key={job.id}
              className={`list-row ${selectedJob?.id === job.id ? "active" : ""}`}
              onClick={() => selectJob(job)}
            >
              <div>
                <strong>{job.title}</strong>
                <span>
                  {job.companyName} · {job.location}
                </span>
              </div>
              <StatusBadge value={job.status} />
            </button>
          ))}
        </div>
      </SectionCard>

      {selectedJob && (
        <>
          <SectionCard
            title={`Applications for ${selectedJob.title}`}
            subtitle="Trigger screening, move statuses, and queue interviews."
          >
            <div className="stack-list">
              {applications.map((application) => (
                <article key={application.id} className="application-card">
                  <div className="job-card-header">
                    <div>
                      <h3>{application.applicantName}</h3>
                      <p>{application.applicantEmail}</p>
                    </div>
                    <StatusBadge value={application.status} />
                  </div>
                  <p className="tiny-text">
                    Skills: {application.skills} · Experience:{" "}
                    {application.totalExperience} years
                  </p>
                  {application.screeningScore !== null && (
                    <p className="tiny-text">
                      Screening score: {application.screeningScore}
                    </p>
                  )}
                  <div className="inline-actions">
                    <button
                      className="secondary-button"
                      onClick={() => runScreening(application.id)}
                    >
                      Screen
                    </button>
                    <button
                      className="secondary-button"
                      onClick={() => updateStatus(application.id, "SHORTLISTED")}
                    >
                      Shortlist
                    </button>
                    <button
                      className="ghost-button"
                      onClick={() => updateStatus(application.id, "REJECTED")}
                    >
                      Reject
                    </button>
                    <button
                      className="ghost-button"
                      onClick={() =>
                        setInterviewForm((current) => ({
                          ...current,
                          applicationId: application.id,
                        }))
                      }
                    >
                      Interview
                    </button>
                  </div>
                </article>
              ))}
            </div>
          </SectionCard>

          <SectionCard
            title="Ranked screening results"
            subtitle="Top matches based on required skills, preferred skills, experience, and keyword fit."
          >
            <div className="stack-list">
              {screening.map((result) => (
                <article key={result.id} className="timeline-card">
                  <strong>
                    {result.applicantName} · {result.totalScore}
                  </strong>
                  <p>{result.recommendation}</p>
                  <small>
                    Required match: {result.skillsScore} · Preferred:{" "}
                    {result.preferredSkillsScore}
                  </small>
                </article>
              ))}
            </div>
          </SectionCard>

          <SectionCard
            title="Schedule interview"
            subtitle="Use the selected application id from the actions above."
          >
            <form className="form-grid" onSubmit={scheduleInterview}>
              <input
                placeholder="Application id"
                value={interviewForm.applicationId}
                onChange={(event) =>
                  setInterviewForm((current) => ({
                    ...current,
                    applicationId: event.target.value,
                  }))
                }
                required
              />
              <input
                placeholder="Interview title"
                value={interviewForm.interviewTitle}
                onChange={(event) =>
                  setInterviewForm((current) => ({
                    ...current,
                    interviewTitle: event.target.value,
                  }))
                }
                required
              />
              <input
                placeholder="Interviewer name"
                value={interviewForm.interviewerName}
                onChange={(event) =>
                  setInterviewForm((current) => ({
                    ...current,
                    interviewerName: event.target.value,
                  }))
                }
                required
              />
              <input
                placeholder="Interviewer email"
                type="email"
                value={interviewForm.interviewerEmail}
                onChange={(event) =>
                  setInterviewForm((current) => ({
                    ...current,
                    interviewerEmail: event.target.value,
                  }))
                }
                required
              />
              <input
                placeholder="Interview type"
                value={interviewForm.interviewType}
                onChange={(event) =>
                  setInterviewForm((current) => ({
                    ...current,
                    interviewType: event.target.value,
                  }))
                }
                required
              />
              <input
                type="datetime-local"
                value={interviewForm.scheduledAt}
                onChange={(event) =>
                  setInterviewForm((current) => ({
                    ...current,
                    scheduledAt: event.target.value,
                  }))
                }
                required
              />
              <input
                type="number"
                min="15"
                placeholder="Duration"
                value={interviewForm.durationMinutes}
                onChange={(event) =>
                  setInterviewForm((current) => ({
                    ...current,
                    durationMinutes: event.target.value,
                  }))
                }
                required
              />
              <input
                placeholder="Meeting link"
                value={interviewForm.meetingLink}
                onChange={(event) =>
                  setInterviewForm((current) => ({
                    ...current,
                    meetingLink: event.target.value,
                  }))
                }
              />
              <input
                placeholder="Location"
                value={interviewForm.location}
                onChange={(event) =>
                  setInterviewForm((current) => ({
                    ...current,
                    location: event.target.value,
                  }))
                }
              />
              <textarea
                className="full-span"
                placeholder="Notes"
                value={interviewForm.notes}
                onChange={(event) =>
                  setInterviewForm((current) => ({
                    ...current,
                    notes: event.target.value,
                  }))
                }
              />
              <button className="primary-button full-span">
                Schedule interview
              </button>
            </form>
          </SectionCard>
        </>
      )}
    </div>
  );
}
