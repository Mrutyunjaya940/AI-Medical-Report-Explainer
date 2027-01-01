import { mock, paths } from "../api/endpoints";
import { request } from "../api/axiosClient";
import { demo, explain } from "../mock";
import type {
  ExplanationResponse,
  Language,
  ReportResponse,
  ExplanationJobResponse,
} from "../types";
export async function generate(r: ReportResponse, language: Language) {
  if (mock) {
    const item = demo.reports.find((x) => x.id === r.id)!;
    item.status = "EXPLAINING";
    item.updatedAt = new Date().toISOString();
    return;
  }
  await request<ExplanationJobResponse>(paths.explanations(r.id), "post", {
    language,
    revisionNumber: r.currentRevision,
    lockVersion: r.lockVersion,
  });
}
export async function latest(id: string, language: Language) {
  return mock
    ? explain(id, language)
    : request<ExplanationResponse>(paths.latest(id), "get", null, {
        params: { language },
      });
}
export function validated(
  e: ExplanationResponse | undefined,
  r: ReportResponse,
  lang: string,
) {
  return e?.status === "VALIDATED" &&
    e.reportId === r.id &&
    e.language === lang &&
    e.revisionNumber === r.currentRevision &&
    r.status === "READY"
    ? e.content
    : null;
}
