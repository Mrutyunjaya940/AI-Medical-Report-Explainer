import { mock, paths, authURL } from "../api/endpoints";
import { demo, reset } from "../mock";
import { request } from "../api/axiosClient";
import type { UserResponse } from "../types";
export const login = () => location.assign(authURL);
export async function me(): Promise<UserResponse | null> {
  return mock
    ? demo.active
      ? { id: "demo", preferredLanguage: demo.language, status: "ACTIVE" }
      : null
    : request<UserResponse>(paths.me);
}
export async function logout() {
  if (mock) reset();
  else await request(paths.logout, "post");
}
