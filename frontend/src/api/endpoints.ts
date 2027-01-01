const report = (id: string) => "/reports/" + encodeURIComponent(id);
export const paths = {
  report,
  me: "/me",
  preferences: "/me/preferences",
  logout: "/logout",
  csrf: "/csrf",
  consent: "/consents",
  reports: "/reports",
  deletion: (id: string) => "/deletion-requests/" + encodeURIComponent(id),
  ...(Object.fromEntries(
    [
      "observations",
      "confirm",
      "document",
      "explanations",
      "exports",
      "summary",
      "feedback",
    ].map((key) => [key, (id: string) => report(id) + "/" + key]),
  ) as Record<
    | "observations"
    | "confirm"
    | "document"
    | "explanations"
    | "exports"
    | "summary"
    | "feedback",
    (id: string) => string
  >),
  latest: (id: string) => report(id) + "/explanations/latest",
};
const env = import.meta.env;
export const mock = env.MODE !== "real" && (env.VITE_API_MODE ?? "mock") === "mock",
  baseURL = env.VITE_API_BASE_URL || "/api/v1",
  authURL =
    env.VITE_AUTH_URL ||
    new URL(
      baseURL + "/oauth2/authorization/google",
      env.VITE_BACKEND_ORIGIN || "http://localhost:8080",
    ).href,
  limit = Number(env.VITE_MAX_MB) || 10,
  notice = env.VITE_NOTICE_VERSION || "v1";
