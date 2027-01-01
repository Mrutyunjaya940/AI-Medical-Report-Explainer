import axios, { type AxiosRequestConfig } from "axios";
import { baseURL, paths } from "./endpoints";
import { Failure } from "./errorHandler";
const client = axios.create({
  baseURL,
  withCredentials: true,
  timeout: Number(import.meta.env.VITE_TIMEOUT) || 30000,
});
client.interceptors.request.use(async (c) => {
  if (new URL(baseURL, location.origin).origin === location.origin)
    c.headers.set("X-Request-ID", crypto.randomUUID());
  if (c.method !== "get") {
    const { data } = await client.get(paths.csrf);
    c.headers.set(data.headerName || "X-CSRF-TOKEN", data.token);
    c.headers.set("Idempotency-Key", crypto.randomUUID());
  }
  return c;
});
client.interceptors.response.use(
  (r) => r,
  async (e) => {
    if (e instanceof Failure) throw e;
    const r = e.response;
    let d = r?.data;
    if (d instanceof Blob)
      try {
        d = JSON.parse(await d.text());
      } catch {
        d = null;
      }
    if (r?.status === 401) window.dispatchEvent(new Event("expired"));
    throw new Failure(
      r?.status,
      d?.code,
      d?.requestId || r?.headers?.["x-request-id"],
      d?.fieldErrors?.map((x: { field: string }) => x.field),
    );
  },
);
export async function request<T>(
  url: string,
  method = "get",
  data?: unknown,
  options?: AxiosRequestConfig,
) {
  return (await client.request<T>({ url, method, data, ...options })).data;
}
