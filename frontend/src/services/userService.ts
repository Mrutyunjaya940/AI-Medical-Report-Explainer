import { demo } from "../mock";
import { mock, paths } from "../api/endpoints";
import { request } from "../api/axiosClient";
import type { Language, UserResponse } from "../types";
export async function preference(preferredLanguage: Language) {
  if (mock) demo.language = preferredLanguage;
  else
    await request<UserResponse>(paths.preferences, "patch", {
      preferredLanguage,
    });
}
