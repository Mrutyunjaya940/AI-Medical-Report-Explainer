import { useQuery } from "@tanstack/react-query";
import { Link, useParams } from "react-router-dom";
import { useTranslation } from "react-i18next";
import { FileScan } from "lucide-react";
import { report } from "../services/reportService";
import { mock } from "../api/endpoints";
import { Load, Problem } from "../components/common";
import type { ReportResponse } from "../types";
export function destination(r: ReportResponse) {
  return (
    "/app/reports/" +
    r.id +
    "/" +
    (r.status === "REVIEW_REQUIRED"
      ? "review"
      : ["READY", "CONFIRMED", "EXPLAINING"].includes(r.status)
        ? "explanation"
        : "processing")
  );
}
export function useReport(id: string) {
  return useQuery({
    queryKey: ["report", id],
    queryFn: () => report(id),
    refetchInterval: (q) =>
      q.state.error
        ? Math.min(30000, 3000 * 2 ** q.state.errorUpdateCount)
        : ["UPLOADED", "EXTRACTING", "EXPLAINING"].includes(
              q.state.data?.status || "",
            )
          ? mock
            ? 600
            : 3000
          : false,
  });
}
export default function Processing() {
  const { t } = useTranslation(),
    { id } = useParams(),
    q = useReport(id!);
  if (q.error) return <Problem error={q.error} retry={q.refetch} />;
  if (!q.data) return <Load />;
  const r = q.data,
    active = ["UPLOADED", "EXTRACTING"].includes(r.status);
  return (
    <div className="card stack narrow">
      <div className={active ? "scanner" : ""}>
        <FileScan size={70} />
      </div>
      <h2 aria-live="polite">{t(r.status)}</h2>
      {active && <progress />}
      {(active || r.status === "REVIEW_REQUIRED") &&
        [
          "UPLOADED",
          "reading",
          "EXTRACTING",
          "checking",
          "REVIEW_REQUIRED",
        ].map((k, i) => (
          <span key={k} className={r.status === k ? "pill" : ""}>
            {i + 1} · {t(k)}
          </span>
        ))}
      {r.status === "FAILED" ? (
        <Link to="/app/reports/new">{t("retry")}</Link>
      ) : (
        !active &&
        r.status !== "DELETING" && (
          <Link className="btn primary" to={destination(r)}>
            {t(r.status === "REVIEW_REQUIRED" ? "review" : "explanation")}
          </Link>
        )
      )}
      <Link to="/app/reports">{t("reports")}</Link>
    </div>
  );
}
