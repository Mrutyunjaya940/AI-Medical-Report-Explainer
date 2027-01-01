import { mock, paths } from "../api/endpoints";
import { request } from "../api/axiosClient";
import { demo, save, get } from "../mock";
import { Failure } from "../api/errorHandler";
import type {
  ObservationListResponse,
  ObservationUpdateRequest,
  ConfirmRevisionRequest,
  ReportResponse,
} from "../types";
export async function observations(id: string) {
  if (mock) {
    get(id);
    return structuredClone(demo.lists.get(id)!);
  }
  return request<ObservationListResponse>(paths.observations(id));
}
export async function correct(id: string, b: ObservationUpdateRequest) {
  return mock
    ? save(id, b)
    : request<ObservationListResponse>(paths.observations(id), "patch", b);
}
export async function confirmReport(id: string, b: ConfirmRevisionRequest) {
  if (!mock) return request<ReportResponse>(paths.confirm(id), "post", b);
  const r = demo.reports.find((x) => x.id === id)!;
  if (
    r.currentRevision !== b.revisionNumber ||
    r.lockVersion !== b.lockVersion ||
    r.status !== "REVIEW_REQUIRED" ||
    demo.lists.get(id)!.observations.some((o) => !o.reviewedAt)
  )
    throw new Failure(409);
  r.status = "CONFIRMED";
  r.lockVersion++;
  return { ...r };
}
