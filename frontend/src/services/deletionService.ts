import { mock, paths } from "../api/endpoints";
import { request } from "../api/axiosClient";
import { remove, demo } from "../mock";
import type { DeletionRequestResponse } from "../types";
export async function erase(id?: string) {
  return mock
    ? remove(id)
    : request<DeletionRequestResponse>(
        id ? paths.report(id) : paths.me,
        "delete",
      );
}
export async function deletion(id: string) {
  return mock
    ? structuredClone(demo.deletions.get(id) ?? null)
    : request<DeletionRequestResponse>(paths.deletion(id));
}
