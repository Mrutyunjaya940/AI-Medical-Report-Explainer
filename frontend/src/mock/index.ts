import type {
  ReportResponse,
  ObservationListResponse,
  ObservationResponse,
  ExplanationResponse,
  Language,
  ObservationUpdateRequest,
  DeletionRequestResponse,
  ReportStatus,
} from "../types";
import { Failure } from "../api/errorHandler";
import i18n from "i18next";
const now = () => new Date().toISOString();
export const sample = [
  ["Haemoglobin", "13.50", "g/dL"],
  ["White blood cells", "6800", "/µL"],
  ["Platelets", "245000", "/µL"],
];
export const demo = {
  active: false,
  language: "en" as Language,
  reports: [] as ReportResponse[],
  docs: new Map<string, File>(),
  lists: new Map<string, ObservationListResponse>(),
  deletions: new Map<string, DeletionRequestResponse>(),
  scenario: "normal",
};
export function reset(active = false, scenario = "normal") {
  demo.active = active;
  demo.scenario = scenario;
  demo.docs.clear();
  demo.lists.clear();
  demo.deletions.clear();
  demo.reports = [];
  if (active && scenario !== "empty")
    for (const days of [26, 16, 8, 7, 4, 2, 1])
      add(days === 2 ? "REVIEW_REQUIRED" : "READY", days);
}
export function add(status: ReportStatus, days = 0, file?: File) {
  const id = crypto.randomUUID(),
    createdAt = new Date(Date.now() - days * 86400000).toISOString();
  demo.reports.unshift({
    id,
    createdAt,
    updatedAt: createdAt,
    reportDate: days ? createdAt.slice(0, 10) : null,
    reportType: "CBC",
    status,
    currentRevision: 1,
    lockVersion: 0,
    errorCode: null,
  });
  if (file) demo.docs.set(id, file);
  demo.lists.set(id, {
    reportId: id,
    revisionNumber: 1,
    lockVersion: 0,
    pages: [],
    observations: sample.map(
      ([originalTestName, rawValue, rawUnit], i): ObservationResponse => ({
        id: String(i),
        originalTestName,
        rawValue,
        rawUnit,
        numericValue: null,
        valueQualifier: null,
        qualitativeValue: null,
        normalizedUnit: null,
        rawReferenceRange: null,
        rangeLow: null,
        rangeHigh: null,
        lowInclusive: null,
        highInclusive: null,
        referenceContext: null,
        labFlag: null,
        comparisonStatus: "UNDETERMINED",
        sourcePageId: null,
        sourceBox: null,
        requiresReview: status !== "READY",
        reviewedAt: status === "READY" ? createdAt : null,
        warnings: [],
      }),
    ),
  });
  return { reportId: id, status, createdAt };
}
export function get(id: string) {
  const r = demo.reports.find((x) => x.id === id);
  if (!r) throw new Failure(404);
  const elapsed = Date.now() - Date.parse(r.updatedAt);
  if (r.status === "UPLOADED" && elapsed > 500) r.status = "EXTRACTING";
  if (
    r.status === "EXTRACTING" &&
    elapsed > 1800 &&
    demo.scenario !== "loading"
  )
    r.status = demo.scenario === "error" ? "FAILED" : "REVIEW_REQUIRED";
  if (r.status === "EXPLAINING" && elapsed > 1000) r.status = "READY";
  return { ...r };
}
export function save(id: string, b: ObservationUpdateRequest) {
  const l = demo.lists.get(id)!,
    r = demo.reports.find((x) => x.id === id)!;
  if (
    r.currentRevision !== b.revisionNumber ||
    r.lockVersion !== b.lockVersion ||
    r.status !== "REVIEW_REQUIRED"
  )
    throw new Failure(409);
  l.observations = l.observations.map((o) => {
    const c = b.corrections.find((a) => a.observationId === o.id);
    return c
      ? {
          ...o,
          ...c,
          reviewedAt: c.reviewed ? now() : null,
          requiresReview: !c.reviewed,
        }
      : o;
  });
  l.lockVersion = ++r.lockVersion;
  l.revisionNumber = ++r.currentRevision;
  return structuredClone(l);
}
export function explain(id: string, language: Language): ExplanationResponse {
  const r = get(id),
    t = i18n.getFixedT(language);
  return {
    id,
    reportId: id,
    language,
    revisionNumber: r.currentRevision,
    status: r.status === "READY" ? "VALIDATED" : "GENERATING",
    createdAt: now(),
    completedAt: null,
    errorCode: null,
    content:
      r.status === "READY"
        ? {
            overview: t("overview"),
            limitations: [t("education")],
            doctorQuestions: [t("question1"), t("question2")],
            sources: [],
            testExplanations: sample.map((_, i) => ({
              observationId: String(i),
              explanation: t("example" + i),
              citationKeys: [],
            })),
          }
        : null,
  };
}
export function remove(id?: string) {
  const requestId = crypto.randomUUID();
  if (id) {
    get(id);
    demo.reports.find((x) => x.id === id)!.status = "DELETING";
  }
  const d: DeletionRequestResponse = {
    requestId,
    requestedAt: now(),
    scope: id ? "REPORT" : "ACCOUNT",
    status: "PENDING",
    errorCode: null,
    completedAt: null,
  };
  demo.deletions.set(requestId, d);
  setTimeout(() => {
    if (!demo.deletions.has(requestId)) return;
    d.status = "RUNNING";
  }, 400);
  setTimeout(() => {
    if (!demo.deletions.has(requestId)) return;
    demo.reports = demo.reports.filter((r) => id && id !== r.id);
    if (id) {
      demo.docs.delete(id);
      demo.lists.delete(id);
    } else {
      demo.docs.clear();
      demo.lists.clear();
    }
    d.status = "COMPLETED";
    d.completedAt = now();
  }, 1400);
  return { ...d };
}
