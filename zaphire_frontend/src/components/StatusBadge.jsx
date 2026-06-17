const statusClasses = {
  APPLIED: "slate",
  UNDER_REVIEW: "amber",
  SCREENING_COMPLETED: "cyan",
  SHORTLISTED: "green",
  INTERVIEW_SCHEDULED: "violet",
  INTERVIEW_COMPLETED: "blue",
  OFFERED: "indigo",
  HIRED: "mint",
  REJECTED: "rose",
  WITHDRAWN: "stone",
  OPEN: "green",
  CLOSED: "rose",
  DRAFT: "amber",
};

export default function StatusBadge({ value }) {
  const tone = statusClasses[value] || "slate";
  return <span className={`status-badge ${tone}`}>{format(value)}</span>;
}

function format(value) {
  return String(value || "")
    .toLowerCase()
    .split("_")
    .map((chunk) => chunk.charAt(0).toUpperCase() + chunk.slice(1))
    .join(" ");
}
