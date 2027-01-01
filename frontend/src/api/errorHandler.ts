import i18n from "i18next";
export class Failure extends Error {
  constructor(
    public status: number,
    public code = "",
    public requestId = "",
    public fields: string[] = [],
  ) {
    super(code);
  }
}
export function message(e: unknown) {
  const f = e as Failure;
  const keys: Record<number, string> = {
    400: "invalid",
    401: "expired",
    403: "denied",
    404: "missing",
    409: "conflict",
    413: "large",
    415: "format",
    422: "failed",
    429: "slow",
    500: "failed",
    502: "aiError",
    503: "offline",
  };
  const codes: Record<string, string> = {
    REPORT_NOT_FOUND: "missing",
    RESOURCE_NOT_FOUND: "missing",
    CONSENT_REQUIRED: "consent",
    REVISION_CONFLICT: "conflict",
    INVALID_FILE: "invalid",
    UNSUPPORTED_FILE_TYPE: "format",
    FILE_TOO_LARGE: "large",
    REPORT_PROCESSING_FAILED: "failed",
    AI_GENERATION_FAILED: "aiError",
    STORAGE_UNAVAILABLE: "offline",
    AUTHENTICATION_REQUIRED: "expired",
    ACCESS_DENIED: "denied",
    VALIDATION_FAILED: "invalid",
    INVALID_REQUEST_BODY: "invalid",
    INTERNAL_ERROR: "failed",
  };
  return [
    i18n.t(codes[f.code] || keys[f.status] || "offline"),
    f.fields?.join(", "),
    f.requestId,
  ]
    .filter(Boolean)
    .join(" · ");
}
