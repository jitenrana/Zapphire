import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { apiFetch } from "../lib/api";
import { useAuth } from "../context/AuthContext";

const initialForm = {
  name: "",
  email: "",
  password: "",
  role: "JOB_SEEKER",
  companyName: "",
  phoneNumber: "",
  title: "",
  city: "",
  skills: "",
  yearsOfExperience: 0,
  adminSecretKey: "",
};

export default function RegisterPage() {
  const navigate = useNavigate();
  const { login, refreshProfile } = useAuth();
  const [form, setForm] = useState(initialForm);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setLoading(true);
    setError("");

    try {
      const response = await apiFetch("/api/auth/register", {
        method: "POST",
        body: JSON.stringify({
          ...form,
          yearsOfExperience: Number(form.yearsOfExperience || 0),
        }),
      });
      login(response);
      await refreshProfile();
      navigate(response.role === "JOB_SEEKER" ? "/candidate" : "/recruiter");
    } catch (submitError) {
      setError(submitError.message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="auth-shell">
      <form className="auth-card wide" onSubmit={handleSubmit}>
        <p className="eyebrow">New account</p>
        <h1>Create your ZapHire workspace</h1>
        <div className="grid-two">
          <label>
            Full name
            <input
              value={form.name}
              onChange={(event) =>
                setForm((current) => ({ ...current, name: event.target.value }))
              }
              required
            />
          </label>
          <label>
            Role
            <select
              value={form.role}
              onChange={(event) =>
                setForm((current) => ({ ...current, role: event.target.value }))
              }
            >
              <option value="JOB_SEEKER">Job Seeker</option>
              <option value="RECRUITER">Recruiter</option>
              <option value="ADMIN">Admin</option>
            </select>
          </label>
          <label>
            Email
            <input
              type="email"
              value={form.email}
              onChange={(event) =>
                setForm((current) => ({ ...current, email: event.target.value }))
              }
              required
            />
          </label>
          <label>
            Password
            <input
              type="password"
              value={form.password}
              onChange={(event) =>
                setForm((current) => ({ ...current, password: event.target.value }))
              }
              required
            />
          </label>
          <label>
            Phone number
            <input
              value={form.phoneNumber}
              onChange={(event) =>
                setForm((current) => ({
                  ...current,
                  phoneNumber: event.target.value,
                }))
              }
            />
          </label>
          <label>
            City
            <input
              value={form.city}
              onChange={(event) =>
                setForm((current) => ({ ...current, city: event.target.value }))
              }
            />
          </label>
          <label>
            Title
            <input
              value={form.title}
              onChange={(event) =>
                setForm((current) => ({ ...current, title: event.target.value }))
              }
            />
          </label>
          <label>
            Years of experience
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
            />
          </label>
        </div>

        {form.role !== "JOB_SEEKER" && (
          <label>
            Company name
            <input
              value={form.companyName}
              onChange={(event) =>
                setForm((current) => ({
                  ...current,
                  companyName: event.target.value,
                }))
              }
              required={form.role === "RECRUITER"}
            />
          </label>
        )}

        {form.role === "JOB_SEEKER" && (
          <label>
            Skills
            <textarea
              value={form.skills}
              onChange={(event) =>
                setForm((current) => ({ ...current, skills: event.target.value }))
              }
              placeholder="Java, Spring Boot, React, SQL"
            />
          </label>
        )}

        {form.role === "ADMIN" && (
          <label>
            Admin secret key
            <input
              type="password"
              value={form.adminSecretKey}
              onChange={(event) =>
                setForm((current) => ({
                  ...current,
                  adminSecretKey: event.target.value,
                }))
              }
              required
            />
          </label>
        )}

        {error && <p className="error-text">{error}</p>}
        <button className="primary-button" disabled={loading}>
          {loading ? "Creating account..." : "Register"}
        </button>
      </form>
    </section>
  );
}
