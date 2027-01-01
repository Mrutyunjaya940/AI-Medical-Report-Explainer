import { mock, paths } from "../api/endpoints";
import { request } from "../api/axiosClient";
import { demo, get, add } from "../mock";
import type {
  ReportResponse,
  ReportUploadResponse,
  PaginatedResponse,
} from "../types";
export async function history(signal: AbortSignal) {
  if (mock) return demo.reports.map((r) => get(r.id));
  const all: ReportResponse[] = [];
  for (let page = 0; ; page++) {
    const data = await request<PaginatedResponse<ReportResponse>>(
      paths.reports,
      "get",
      null,
      { params: { page, size: 100 }, signal },
    );
    all.push(...data.items);
    if (page + 1 >= data.totalPages) {
      if (
        new Set(all.map((r) => r.id)).size !== data.totalElements ||
        all.length !== data.totalElements
      )
        throw Error();
      return all;
    }
  }
}
export async function upload(
  file: File,
  signal: AbortSignal,
  progress: (n: number) => void,
) {
  if (mock) {
    for (let i = 1; i <= 8; i++) {
      await new Promise((r) => setTimeout(r, 90));
      signal.throwIfAborted();
      progress(i / 8);
    }
    return add("UPLOADED", 0, file);
  }
  const data = new FormData();
  data.append("file", file);
  return request<ReportUploadResponse>(paths.reports, "post", data, {
    signal,
    onUploadProgress: (e) => {
      if (e.progress) progress(e.progress);
    },
  });
}
export async function report(id: string) {
  return mock ? get(id) : request<ReportResponse>(paths.report(id));
}
export async function original(id: string) {
  return mock
    ? demo.docs.get(id) || null
    : request<Blob>(paths.document(id), "get", null, { responseType: "blob" });
}
