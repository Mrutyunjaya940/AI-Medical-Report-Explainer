import { useState, useEffect } from "react";
import { Link } from "react-router-dom";
import { useTranslation } from "react-i18next";
import {
  AreaChart,
  XAxis,
  YAxis,
  Tooltip,
  Area,
  ResponsiveContainer,
  PieChart,
  Pie,
} from "recharts";
import { animate, motion, useReducedMotion } from "motion/react";
import { UploadCloud, Files, CheckCircle, Scan, Clock } from "lucide-react";
import { useHistory, ReportList } from "./ReportHistoryPage";
import { Load, Problem } from "../components/common";
function Counter({ n }: { n: number }) {
  const [v, set] = useState(0),
    reduce = useReducedMotion();
  useEffect(() => {
    const a = animate(0, n, {
      duration: reduce ? 0 : 0.3,
      onUpdate: (x) => set(Math.round(x)),
    });
    return () => a.stop();
  }, [n, reduce]);
  return <strong>{v}</strong>;
}
export default function Dashboard() {
  const { t, i18n } = useTranslation(),
    q = useHistory(),
    [days, set] = useState(30),
    date = new Date(),
    hour = date.getHours();
  if (q.error) return <Problem error={q.error} retry={q.refetch} />;
  if (!q.data) return <Load />;
  const rows = q.data,
    stats = [
      rows.length,
      rows.filter((r) => r.status === "READY").length,
      rows.filter((r) => r.status === "REVIEW_REQUIRED").length,
      rows.filter((r) =>
        ["UPLOADED", "EXTRACTING", "EXPLAINING"].includes(r.status),
      ).length,
    ];
  const data = Array.from({ length: days }, (_, i) => {
    const d = new Date();
    d.setDate(d.getDate() - days + 1 + i);
    return {
      name: d.toLocaleDateString(i18n.language + "-IN", {
        day: "numeric",
        month: "short",
      }),
      value: rows.filter(
        (r) => new Date(r.createdAt).toDateString() === d.toDateString(),
      ).length,
    };
  });
  const subset = rows.filter(
    (r) =>
      Date.parse(r.createdAt) >=
      new Date().setHours(0, 0, 0, 0) - (days - 1) * 86400000,
  );
  const pie = [...new Set(subset.map((r) => r.status))].map((s, i) => ({
    name: t(s),
    value: subset.filter((r) => r.status === s).length,
    fill: ["#0d9488", "#2563eb", "#f59e0b", "#64748b", "#895ac4"][i % 5],
  }));
  return (
    <>
      <div className="bar">
        <div>
          <small>
            {date.toLocaleDateString(i18n.language + "-IN", {
              dateStyle: "full",
            })}
          </small>
          <h2>
            {t(hour < 12 ? "morning" : hour < 17 ? "afternoon" : "evening")}
          </h2>
        </div>
        <Link className="btn primary" to="/app/reports/new">
          <UploadCloud />
          {t("upload")}
        </Link>
      </div>
      <div className="stats">
        {[Files, CheckCircle, Scan, Clock].map((Icon, i) => (
          <motion.div
            initial={{ y: 5 }}
            animate={{ y: 0 }}
            key={i}
            className="card stack"
          >
            <span className="icon">
              <Icon />
            </span>
            {t(["total", "READY", "REVIEW_REQUIRED", "processing"][i])}
            <Counter n={stats[i]} />
          </motion.div>
        ))}
      </div>
      {rows.length > 0 && (
        <>
          <div className="bar">
            <h3>{t("activity")}</h3>
            <select
              aria-label={t("days")}
              value={days}
              onChange={(e) => set(+e.target.value)}
            >
              {[7, 30, 90].map((n) => (
                <option key={n} value={n}>
                  {n} {t("days")}
                </option>
              ))}
            </select>
          </div>
          <div className="charts">
            <div className="card">
              <ResponsiveContainer width="100%" height={205}>
                <AreaChart data={data}>
                  <XAxis dataKey="name" minTickGap={28} />
                  <YAxis allowDecimals={false} width={25} />
                  <Tooltip />
                  <Area
                    isAnimationActive={false}
                    name={t("uploaded")}
                    dataKey="value"
                    stroke="#0d9488"
                    fill="#0d948832"
                    strokeWidth={2}
                  />
                </AreaChart>
              </ResponsiveContainer>
            </div>
            <div className="card">
              <h3>{t("status")}</h3>
              <ResponsiveContainer width="100%" height={140}>
                <PieChart>
                  <Pie
                    data={pie}
                    innerRadius={42}
                    dataKey="value"
                    isAnimationActive={false}
                  />
                  <Tooltip />
                </PieChart>
              </ResponsiveContainer>
              {pie.map((x) => (
                <small
                  key={x.name}
                  style={{
                    borderLeft: "4px solid " + x.fill,
                    paddingLeft: 6,
                    marginRight: 10,
                  }}
                >
                  {x.name} {x.value}
                </small>
              ))}
            </div>
          </div>
        </>
      )}
      <div className="bar">
        <h3>{t("recent")}</h3>
        <div className="row">
          <Link to="/app/reports?status=REVIEW_REQUIRED">{t("review")}</Link>
          <Link to="/app/profile">{t("language")}</Link>
          <Link to="/app/reports">{t("reports")} →</Link>
        </div>
      </div>
      <ReportList rows={rows.slice(0, 4)} />
    </>
  );
}
