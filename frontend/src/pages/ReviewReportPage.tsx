import { useState, useEffect } from "react";
import { useParams, useNavigate, useBlocker, Navigate } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { useTranslation } from "react-i18next";
import { z } from "zod";
import { toast } from "sonner";
import { Button, Load, Problem, useAction } from "../components/common";
import DocumentView from "../components/reports/DocumentView";
import { original } from "../services/reportService";
import {
  observations,
  correct,
  confirmReport,
} from "../services/observationService";
import { generate } from "../services/explanationService";
import { mock } from "../api/endpoints";
import { Failure, message } from "../api/errorHandler";
import { useReport, destination } from "./ProcessingPage";
import type {
  ObservationListResponse,
  ObservationResponse,
  SourceBoxResponse,
  Language,
} from "../types";
export default function Review() {
  const { id } = useParams(),
    r = useReport(id!),
    q = useQuery({
      queryKey: ["observations", id],
      queryFn: () => observations(id!),
      gcTime: 0,
    });
  if (r.error || q.error)
    return (
      <Problem
        error={r.error || q.error}
        retry={() => {
          q.refetch();
          r.refetch();
        }}
      />
    );
  if (!r.data || !q.data || r.isFetching) return <Load />;
  if (r.data.status !== "REVIEW_REQUIRED")
    return <Navigate replace to={destination(r.data)} />;
  return <Editor initial={q.data} />;
}
const fields = [
  "originalTestName",
  "rawValue",
  "rawUnit",
  "rawReferenceRange",
] as const;
const labels = ["test", "result", "unit", "range"];
function Editor({ initial }: { initial: ObservationListResponse }) {
  const { t, i18n } = useTranslation(),
    go = useNavigate(),
    { busy, run, qc } = useAction(),
    id = initial.reportId;
  const doc = useQuery({
    queryKey: ["doc", id],
    queryFn: () => original(id),
    gcTime: 0,
  });
  const [base, setBase] = useState(initial),
    [rows, set] = useState(initial.observations),
    [filter, f] = useState(""),
    [pending, only] = useState(false),
    [split, resize] = useState(38),
    [tab, show] = useState(false),
    [focus, select] = useState<{
      page: number;
      box: SourceBoxResponse | null;
    }>(),
    [conflict, stale] = useState(false),
    [done, finish] = useState(false);
  const dirty = rows !== base.observations,
    n = rows.filter((o) => o.reviewedAt).length;
  const blocker = useBlocker(
    ({ nextLocation }) => dirty && !done && nextLocation.pathname !== "/login",
  );
  useEffect(() => {
    if (blocker.state === "blocked") {
      if (confirm(t("leave"))) blocker.proceed();
      else blocker.reset();
    }
  }, [blocker]);
  useEffect(() => {
    if (done) go("/app/reports/" + id + "/explanation", { replace: true });
  }, [done]);
  useEffect(() => {
    if (!dirty) return;
    const warn = (e: BeforeUnloadEvent) => {
      e.preventDefault();
      e.returnValue = true;
    };
    window.addEventListener("beforeunload", warn);
    return () => window.removeEventListener("beforeunload", warn);
  }, [dirty]);
  function update(o: ObservationResponse, b: Partial<ObservationResponse>) {
    set(rows.map((x) => (x === o ? { ...o, reviewedAt: null, ...b } : x)));
  }
  function locate(o: ObservationResponse) {
    select({
      page: base.pages.find((p) => p.id === o.sourcePageId)?.pageNumber || 1,
      box: o.sourceBox,
    });
  }
  const valid = (s: string) =>
    z.string().trim().min(1).max(128).safeParse(s).success;
  const invalid = rows.some(
    (o) => !valid(o.originalTestName) || !valid(o.rawValue),
  );
  function commit(lock: boolean) {
    if (lock && !confirm(t("verify"))) return;
    run(async () => {
      try {
        let b = base;
        if (dirty) {
          const corrections = rows
            .filter((o, i) => o !== base.observations[i])
            .map(
              ({
                id,
                originalTestName,
                rawValue,
                rawUnit,
                rawReferenceRange,
                reviewedAt,
              }) => ({
                observationId: id,
                originalTestName,
                rawValue,
                rawUnit,
                rawReferenceRange,
                reviewed: !!reviewedAt,
              }),
            );
          b = await correct(id, {
            revisionNumber: base.revisionNumber,
            lockVersion: base.lockVersion,
            corrections,
          });
          setBase(b);
          set(b.observations);
          toast.success(t("saved"));
        }
        if (lock) {
          const r = await confirmReport(id, {
            revisionNumber: b.revisionNumber,
            lockVersion: b.lockVersion,
          });
          qc.removeQueries({ queryKey: ["latest", id] });
          try {
            await generate(r, i18n.language as Language);
          } catch (e) {
            toast.error(message(e));
          }
          finish(true);
        }
      } catch (e) {
        if (e instanceof Failure && e.status === 409) stale(true);
        else throw e;
      }
    });
  }
  return (
    <>
      <div className="bar">
        <h2>{t("review")}</h2>
        <span className="pill">
          {n}/{rows.length} {t("reviewed")}
        </span>
      </div>
      {mock && <div className="inset">{t("local")}</div>}
      {conflict && (
        <div role="alert">
          {t("conflict")}{" "}
          <Button
            onClick={() =>
              run(async () => {
                const b = await observations(id);
                setBase(b);
                set(b.observations);
                stale(false);
              })
            }
          >
            {t("reload")}
          </Button>
        </div>
      )}
      <div className="mobile tabs">
        <button aria-pressed={tab} onClick={() => show(true)}>
          {t("original")}
        </button>
        <button aria-pressed={!tab} onClick={() => show(false)}>
          {t("review")}
        </button>
      </div>
      <div
        className="split"
        style={{ gridTemplateColumns: split + "% 18px minmax(0,1fr)" }}
      >
        <div className={"card " + (!tab ? "hideMobile" : "")}>
          <h3>{t("original")}</h3>
          {doc.error ? (
            <Problem error={doc.error} retry={doc.refetch} />
          ) : doc.isPending ? (
            <Load />
          ) : (
            <DocumentView file={doc.data ?? null} focus={focus} />
          )}
        </div>
        <input
          className="divider"
          aria-label={t("fit")}
          type="range"
          min="24"
          max="60"
          value={split}
          onChange={(e) => resize(+e.target.value)}
          onPointerDown={(e) => e.currentTarget.setPointerCapture(e.pointerId)}
          onPointerMove={(e) => {
            if (e.buttons) {
              const b = e.currentTarget.parentElement!.getBoundingClientRect();
              resize(
                Math.max(
                  24,
                  Math.min(60, (100 * (e.clientX - b.left)) / b.width),
                ),
              );
            }
          }}
        />
        <div className={"card stack " + (tab ? "hideMobile" : "")}>
          <progress max={rows.length || 1} value={n} />
          <div className="row">
            <input
              placeholder={t("search")}
              value={filter}
              onChange={(e) => f(e.target.value)}
            />
            <label>
              <input
                type="checkbox"
                checked={pending}
                onChange={() => only(!pending)}
              />{" "}
              {t("pending")}
            </label>
          </div>
          <fieldset disabled={busy || conflict} className="stack">
            {rows
              .filter(
                (o) =>
                  (!pending || !o.reviewedAt) &&
                  o.originalTestName
                    .toLowerCase()
                    .includes(filter.toLowerCase()),
              )
              .map((o) => (
                <div className="obs" key={o.id}>
                  {fields.map((k, i) => (
                    <label key={k}>
                      {t(labels[i])}
                      <input
                        maxLength={128}
                        aria-invalid={i < 2 && !valid(o[k] || "")}
                        onFocus={() => locate(o)}
                        value={o[k] ?? ""}
                        onChange={(e) => update(o, { [k]: e.target.value })}
                      />
                    </label>
                  ))}
                  <span>
                    {t("flag")} · {o.labFlag || "—"}
                  </span>
                  <label>
                    <input
                      type="checkbox"
                      checked={!!o.reviewedAt}
                      onChange={(e) =>
                        update(o, {
                          reviewedAt: e.target.checked
                            ? new Date().toISOString()
                            : null,
                        })
                      }
                    />{" "}
                    {t("reviewed")}
                  </label>
                  {o.warnings.map((w) => (
                    <small key={w}>{w}</small>
                  ))}
                </div>
              ))}
          </fieldset>
          {invalid && <span role="alert">{t("invalid")}</span>}
          <div className="row">
            <button
              disabled={busy || !dirty}
              onClick={() => set(base.observations)}
            >
              {t("undo")}
            </button>
            <Button
              variant="outline"
              disabled={busy || !dirty || invalid || conflict}
              onClick={() => commit(false)}
            >
              {t("save")}
            </Button>
            <Button
              disabled={busy || invalid || conflict || !n || n !== rows.length}
              onClick={() => commit(true)}
            >
              {t("confirm")}
            </Button>
          </div>
        </div>
      </div>
    </>
  );
}
