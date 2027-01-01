import { mock, notice, paths } from "../api/endpoints";
import { request } from "../api/axiosClient";
import type { ConsentAction, ConsentResponse } from "../types";
export async function consent(action: ConsentAction) {
  if (!mock)
    await request<ConsentResponse>(paths.consent, "post", {
      action,
      purpose: "REPORT_PROCESSING",
      noticeVersion: notice,
    });
}
