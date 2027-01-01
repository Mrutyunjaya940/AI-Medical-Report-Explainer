import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { useTranslation } from "react-i18next";
import { LayoutGrid, List, Ellipsis } from "lucide-react";
import { history } from "../services/reportService";
import { erase } from "../services/deletionService";
import { Load, Problem, useAction } from "../components/common";
import { destination } from "./ProcessingPage";
import type { ReportResponse } from "../types";
export function useHistory() {
  return useQuery({
    queryKey: ["history"],
    queryFn: ({ signal }) => history(signal),
    refetchInterval: (q) =>
      q.state.data?.some((r) =>
        ["UPLOADED", "EXTRACTING", "EXPLAINING"].includes(r.status),
      )
        ? 4000
        : false,
  });
}
export function ReportList({
  rows,
  grid = false,
}: {
  rows: ReportResponse[];
  grid?: boolean;
}) {
  const { t } = useTranslation(),
    go = useNavigate(),
    { busy, run, qc } = useAction();
  if (!rows.length)
    return (
      <div className="card stack">
        {t("empty")}
        <Link to="/app/reports/new">{t("upload")}</Link>
      </div>
    );
  return (
    <div className={grid ? "grid3" : "stack list"}>
      {rows.map((r) => (
        <div className={"card " + (grid ? "stack" : "bar")} key={r.id}>
          <Link to={destination(r)}>
            <strong>{r.reportType}</strong> · {t("revision")}{" "}
            {r.currentRevision}
          </Link>
          <small>
            {t("date")} {r.reportDate || "—"}
          </small>
          <small>
            {t("uploaded")} {r.createdAt.slice(0, 10)}
          </small>
          <span className="pill">{t(r.status)}</span>
          <details className="pop">
            <summary aria-label={t("menu")}>
              <Ellipsis />
            </summary>
            <div className="card stack">
              <Link to={destination(r)}>
                {t(destination(r).split("/").pop()!)}
              </Link>
              <Link to={"/app/reports/" + r.id + "/processing"}>
                {t("status")}
              </Link>
              {r.status === "READY" && (
                <Link to={"/app/reports/" + r.id + "/export"}>
                  {t("export")}
                </Link>
              )}
              <button
                className="danger"
                disabled={busy || r.status === "DELETING"}
                onClick={() =>
                  confirm(t("sure")) &&
                  run(async () => {
                    const d = await erase(r.id);
                    qc.removeQueries({
                      predicate: (q) => q.queryKey.includes(r.id),
                    });
                    go("/app/deletions/" + d.requestId);
                  })
                }
              >
                {t("delete")}
              </button>
            </div>
          </details>
        </div>
      ))}
    </div>
  );
}
export default function History() {
  const q = useHistory(),
    { t } = useTranslation(),
    [p, set] = useSearchParams(),
    [grid, g] = useState(false);
  const v = (k: string) => p.get(k) || "",
    change = (k: string, value: string) => {
      p.set(k, value);
      if (k !== "page") p.delete("page");
      set(p, { replace: true });
    };
  if (q.error) return <Problem error={q.error} retry={q.refetch} />;
  if (!q.data) return <Load />;
  const rows = q.data
    .filter(
      (r) =>
        r.reportType.toLowerCase().includes(v("search").toLowerCase()) &&
        (!v("status") || r.status === v("status")) &&
        r.createdAt.slice(0, 10) >= v("from") &&
        (!v("to") || r.createdAt.slice(0, 10) <= v("to")),
    )
    .sort(
      (a, b) =>
        a.createdAt.localeCompare(b.createdAt) * (v("sort") === "old" ? 1 : -1),
    );
  const pages = Math.max(1, Math.ceil(rows.length / 6)),
    page = Math.max(0, Math.min(pages - 1, Number(v("page")) || 0));
  return (
    <>
      <div className="bar">
        <h2>{t("reports")}</h2>
        <button aria-label={t("reports")} onClick={() => g(!grid)}>
          {grid ? <List /> : <LayoutGrid />}
        </button>
      </div>
      <div className="row">
        <input
          placeholder={t("search")}
          value={v("search")}
          onChange={(e) => change("search", e.target.value)}
        />
        <select
          aria-label={t("status")}
          value={v("status")}
          onChange={(e) => change("status", e.target.value)}
        >
          <option value="">{t("all")}</option>
          {[...new Set(q.data.map((x) => x.status))].map((s) => (
            <option key={s} value={s}>
              {t(s)}
            </option>
          ))}
        </select>
        {["from", "to"].map((k) => (
          <label key={k}>
            {t(k)}{" "}
            <input
              type="date"
              value={v(k)}
              onChange={(e) => change(k, e.target.value)}
            />
          </label>
        ))}
        <select
          aria-label={t("uploaded")}
          value={v("sort")}
          onChange={(e) => change("sort", e.target.value)}
        >
          <option value="">{t("new")}</option>
          <option value="old">{t("old")}</option>
        </select>
        <button onClick={() => set({})}>{t("clear")}</button>
      </div>
      <ReportList grid={grid} rows={rows.slice(page * 6, page * 6 + 6)} />
      <div className="row">
        <button
          disabled={!page}
          onClick={() => change("page", String(page - 1))}
        >
          ←
        </button>
        {page + 1} / {pages}
        <button
          disabled={page + 1 >= pages}
          onClick={() => change("page", String(page + 1))}
        >
          →
        </button>
      </div>
    </>
  );
}
