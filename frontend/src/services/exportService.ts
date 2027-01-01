import { Failure } from "../api/errorHandler";
import { mock, paths } from "../api/endpoints";
import { request } from "../api/axiosClient";
import type { ExplanationResponse, ExportStatusResponse } from "../types";
export async function download(e: ExplanationResponse) {
  if (mock) return window.print();
  const data = { explanationId: e.id, revisionNumber: e.revisionNumber };
  for (let attempt = 0; attempt < 10; attempt++) {
    const job = await request<ExportStatusResponse>(
      paths.exports(e.reportId),
      "post",
      data,
    );
    if (job.status === "SUCCEEDED") break;
    if (["FAILED", "CANCELLED"].includes(job.status) || attempt === 9)
      throw new Failure(422);
    await new Promise((resolve) => setTimeout(resolve, 2000));
  }
  const blob = await request<Blob>(paths.summary(e.reportId), "get", null, {
    params: { explanationId: e.id },
    responseType: "blob",
  });
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = "MediExplain.txt";
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 5000);
}
