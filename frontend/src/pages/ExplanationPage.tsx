import { useState, useEffect } from "react";
import { Link, useLocation, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { useTranslation } from "react-i18next";
import { Info } from "lucide-react";
import { toast } from "sonner";
import { useReport, destination } from "./ProcessingPage";
import { latest, generate, validated } from "../services/explanationService";
import { observations } from "../services/observationService";
import { feedback } from "../services/feedbackService";
import { download } from "../services/exportService";
import { useUI } from "../store";
import { mock } from "../api/endpoints";
import {
  Load,
  Problem,
  Button,
  Education,
  useAction,
  Modal,
} from "../components/common";
import type { Language, ExplanationSourceResponse } from "../types";
function Sources({ items }: { items: ExplanationSourceResponse[] }) {
  const { t } = useTranslation();
  return items.length ? (
    <>
      {items.map((s) => (
        <article
          key={s.citationKey}
          id={"ref-" + s.citationKey}
          className="card stack"
        >
          <b>
            {s.citationKey} · {s.title}
          </b>
          {s.publisher} · {s.version} · {s.reviewedAt?.slice(0, 10)}
          {/^https?:\/\//i.test(s.sourceUrl) && (
            <a rel="noopener noreferrer" target="_blank" href={s.sourceUrl}>
              {s.sourceUrl}
            </a>
          )}
        </article>
      ))}
    </>
  ) : (
    <p>{t("missing")}</p>
  );
}
export default function Explanation() {
  const id = useParams().id!,
    { t, i18n } = useTranslation(),
    lang = i18n.language as Language,
    loc = useLocation(),
    mode = loc.pathname.split("/").pop()!,
    base = "/app/reports/" + id + "/",
    { run, busy } = useAction();
  const r = useReport(id),
    [search, set] = useState(""),
    [filter, f] = useState(""),
    [open, toggle] = useState(true),
    [comment, write] = useState(""),
    size = useUI((s) => s.size);
  const q = useQuery({
    queryKey: ["latest", id, lang, r.data?.currentRevision, r.data?.status],
    enabled: r.data?.status === "READY" || r.data?.status === "CONFIRMED",
    queryFn: () => latest(id, lang),
    refetchInterval: (q) =>
      ["PENDING", "GENERATING"].includes(q.state.data?.status || "")
        ? 3000
        : false,
    gcTime: 0,
  });
  const obs = useQuery({
    queryKey: ["confirmed", id, r.data?.currentRevision],
    enabled: r.data?.status === "READY",
    queryFn: () => observations(id),
    gcTime: 0,
  });
  useEffect(() => {
    if (loc.hash)
      document
        .getElementById(decodeURIComponent(loc.hash.slice(1)))
        ?.scrollIntoView();
  }, [loc.hash, q.data, obs.data]);
  if (r.error) return <Problem error={r.error} retry={r.refetch} />;
  if (!r.data || (r.isFetching && r.data.status === "READY")) return <Load />;
  const report = r.data,
    e = q.data,
    c = validated(e, report, lang);
  if (!["READY", "CONFIRMED", "EXPLAINING"].includes(report.status))
    return <Link to={destination(report)}>{t(report.status)}</Link>;
  if (
    report.status === "EXPLAINING" ||
    q.isPending ||
    ["PENDING", "GENERATING"].includes(e?.status || "")
  )
    return <Load />;
  if (q.error || !c || !e)
    return (
      <div className="card stack">
        <p>{t("aiError")}</p>
        {q.error && <Problem error={q.error} retry={q.refetch} />}
        <Button
          disabled={busy}
          onClick={() =>
            run(async () => {
              await generate(report, lang);
              await r.refetch();
              await q.refetch();
            })
          }
        >
          {t("explanation")} · {t("retry")}
        </Button>
      </div>
    );
  if (obs.error) return <Problem error={obs.error} retry={obs.refetch} />;
  if (!obs.data) return <Load />;
  if (obs.data.revisionNumber !== e.revisionNumber || obs.data.reportId !== id)
    return <Link to={base + "processing"}>{t("conflict")}</Link>;
  const rows = obs.data.observations,
    copy = (s: string) =>
      run(async () => {
        await navigator.clipboard.writeText(s);
        toast.success(t("copy"));
      });
  const questions = (
    <div className="card stack">
      <h3>{t("questions")}</h3>
      {c.doctorQuestions.map((s, i) => (
        <div className="bar" key={i}>
          <label>
            <input type="checkbox" /> {s}
          </label>
          <button onClick={() => copy(s)}>{t("copy")}</button>
        </div>
      ))}
      <button onClick={() => copy(c.doctorQuestions.join("\n"))}>
        {t("copy")} · {t("all")}
      </button>
      {mode === "questions" && <textarea placeholder={t("notes")} />}
    </div>
  );
  return (
    <>
      <div className="bar">
        <h2>{t(mode)}</h2>
        <button onClick={() => window.print()}>{t("print")}</button>
      </div>
      <p>
        {report.reportType} · {report.reportDate || "—"} · {t("revision")}{" "}
        {e.revisionNumber} · {lang}
      </p>
      {mock && (
        <div className="inset">
          {t("synthetic")} · {t("local")}
        </div>
      )}
      <div className="row controls">
        {["explanation", "questions", "sources", "export"]
          .filter((k) => k !== mode)
          .map((k) => (
            <Link key={k} to={base + k}>
              {t(k)}
            </Link>
          ))}
      </div>
      {mode === "questions" ? (
        questions
      ) : mode === "sources" ? (
        <Sources items={c.sources} />
      ) : (
        <>
          {mode === "export" && (
            <Button disabled={busy} onClick={() => run(() => download(e))}>
              {t(mock ? "print" : "export")}
            </Button>
          )}
          <div className="card stack">
            <h3>{t("explanation")}</h3>
            <p>{c.overview}</p>
          </div>
          <div className="row controls">
            <input
              placeholder={t("search")}
              value={search}
              onChange={(a) => set(a.target.value)}
            />
            <select
              aria-label={t("status")}
              value={filter}
              onChange={(a) => f(a.target.value)}
            >
              <option value="">{t("all")}</option>
              {[...new Set(rows.map((o) => o.comparisonStatus))].map((k) => (
                <option key={k} value={k}>
                  {t(k)}
                </option>
              ))}
            </select>
            <button onClick={() => toggle(!open)}>
              {t(open ? "collapse" : "expand")}
            </button>
            <input
              aria-label={t("size")}
              type="range"
              min="90"
              max="130"
              value={size}
              onChange={(a) => useUI.setState({ size: +a.target.value })}
            />
          </div>
          {rows.map((o) => {
            const x = c.testExplanations.find((x) => x.observationId === o.id);
            if (
              (filter && filter !== o.comparisonStatus) ||
              !(o.originalTestName + " " + x?.explanation)
                .toLowerCase()
                .includes(search.toLowerCase())
            )
              return null;
            return (
              <details key={o.id + open} open={open} className="card">
                <summary>
                  {o.originalTestName} · {o.rawValue} {o.rawUnit}{" "}
                  <span className="pill">
                    <Info size={15} />
                    {t(o.comparisonStatus)}
                  </span>
                </summary>
                <p>
                  {t("range")} · {o.rawReferenceRange || "—"}
                </p>
                <p>{x?.explanation}</p>
                {x?.citationKeys.map((k) => (
                  <Link
                    key={k}
                    to={base + "sources#ref-" + encodeURIComponent(k)}
                  >
                    [{k}]{" "}
                  </Link>
                ))}
              </details>
            );
          })}
          {questions}
          <h3>{t("limits")}</h3>
          {c.limitations.map((s, i) => (
            <p key={i}>{s}</p>
          ))}
          <div className="row controls">
            <Modal label={t("sources")}>
              <Sources items={c.sources} />
            </Modal>
            <Modal label={t("feedback")}>
              <textarea
                maxLength={2000}
                value={comment}
                onChange={(a) => write(a.target.value)}
              />
              <Button
                disabled={busy || !comment.trim()}
                onClick={() =>
                  run(async () => {
                    await feedback(id, e.id, comment);
                    write("");
                    toast.success(t("saved"));
                  })
                }
              >
                {t("save")}
              </Button>
            </Modal>
          </div>
        </>
      )}
      <Education />
    </>
  );
}
