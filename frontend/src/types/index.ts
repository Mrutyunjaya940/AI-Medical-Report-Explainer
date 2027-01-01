export type Language = "en" | "hi" | "or";
export interface ApiErrorResponse {
  status: number;
  code: string;
  message: string;
  timestamp: string;
  path: string;
  requestId: string;
  fieldErrors: FieldErrorResponse[];
}
export interface ConfirmRevisionRequest {
  revisionNumber: number;
  lockVersion: number;
}
export interface ConsentRequest {
  purpose: string;
  noticeVersion: string;
  action: ConsentAction;
}
export interface ConsentResponse {
  id: string;
  purpose: string;
  noticeVersion: string;
  action: ConsentAction;
  occurredAt: string;
}
export interface DeletionRequestResponse {
  requestId: string;
  scope: DeletionScope;
  status: DeletionStatus;
  requestedAt: string;
  completedAt: string | null;
  errorCode: string | null;
}
export interface ExplanationContentResponse {
  overview: string;
  testExplanations: TestExplanationResponse[];
  doctorQuestions: string[];
  limitations: string[];
  sources: ExplanationSourceResponse[];
}
export interface ExplanationJobResponse {
  jobId: string;
  explanationId: string;
  reportId: string;
  revisionNumber: number;
  language: Language;
  status: ExplanationStatus;
}
export interface ExplanationRequest {
  revisionNumber: number;
  lockVersion: number;
  language: Language;
}
export interface ExplanationResponse {
  id: string;
  reportId: string;
  revisionNumber: number;
  language: Language;
  status: ExplanationStatus;
  content: ExplanationContentResponse | null;
  createdAt: string;
  completedAt: string | null;
  errorCode: string | null;
}
export interface ExplanationSourceResponse {
  citationKey: string;
  title: string;
  publisher: string;
  sourceUrl: string;
  version: string;
  reviewedAt: string | null;
}
export interface ExportRequest {
  explanationId: string;
  revisionNumber: number;
}
export interface ExportStatusResponse {
  jobId: string;
  reportId: string;
  revisionNumber: number;
  explanationId: string;
  status: JobStatus;
  errorCode: string | null;
}
export interface FeedbackRequest {
  explanationId: string;
  category: string;
  comment: string | null;
}
export interface FeedbackResponse {
  id: string;
  reportId: string;
  explanationId: string;
  status: FeedbackStatus;
  createdAt: string;
}
export interface FieldErrorResponse {
  field: string;
  message: string;
}
export interface ObservationCorrectionRequest {
  observationId: string;
  originalTestName: string;
  rawValue: string;
  rawUnit: string | null;
  rawReferenceRange: string | null;
  reviewed: boolean;
}
export interface ObservationListResponse {
  reportId: string;
  revisionNumber: number;
  lockVersion: number;
  pages: ReportPageResponse[];
  observations: ObservationResponse[];
}
export interface ObservationResponse {
  id: string;
  originalTestName: string;
  rawValue: string;
  numericValue: string | null;
  valueQualifier: ValueQualifier | null;
  qualitativeValue: string | null;
  rawUnit: string | null;
  normalizedUnit: string | null;
  rawReferenceRange: string | null;
  rangeLow: string | null;
  rangeHigh: string | null;
  lowInclusive: boolean | null;
  highInclusive: boolean | null;
  referenceContext: string | null;
  labFlag: string | null;
  comparisonStatus: ComparisonStatus;
  sourcePageId: string | null;
  sourceBox: SourceBoxResponse | null;
  requiresReview: boolean;
  reviewedAt: string | null;
  warnings: string[];
}
export interface ObservationUpdateRequest {
  revisionNumber: number;
  lockVersion: number;
  corrections: ObservationCorrectionRequest[];
}
export interface PaginatedResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
export interface ReportPageResponse {
  id: string;
  pageNumber: number;
  extractionMethod: ExtractionMethod;
  warnings: string[];
}
export interface ReportResponse {
  id: string;
  reportType: string;
  reportDate: string | null;
  status: ReportStatus;
  currentRevision: number;
  lockVersion: number;
  createdAt: string;
  updatedAt: string;
  errorCode: string | null;
}
export interface ReportUploadRequest {
  file: File;
}
export interface ReportUploadResponse {
  reportId: string;
  status: ReportStatus;
  createdAt: string;
}
export interface SourceBoxResponse {
  x: number;
  y: number;
  width: number;
  height: number;
  pageWidth: number;
  pageHeight: number;
}
export interface TestExplanationResponse {
  observationId: string;
  explanation: string;
  citationKeys: string[];
}
export interface UserPreferenceRequest {
  preferredLanguage: Language;
}
export interface UserResponse {
  id: string;
  preferredLanguage: Language;
  status: UserStatus;
}
export type ComparisonStatus =
  "BELOW" | "WITHIN" | "ABOVE" | "UNDETERMINED" | "NOT_APPLICABLE";
export type ConsentAction = "GRANTED" | "WITHDRAWN";
export type DeletionScope = "REPORT" | "ACCOUNT";
export type DeletionStatus = "PENDING" | "RUNNING" | "COMPLETED" | "FAILED";
export type ExplanationStatus =
  "PENDING" | "GENERATING" | "VALIDATED" | "REJECTED" | "FAILED";
export type ExtractionMethod = "PDF_TEXT" | "OCR" | "MIXED";
export type FeedbackStatus = "OPEN" | "REVIEWED" | "RESOLVED";
export type FileKind = "ORIGINAL" | "PAGE_IMAGE" | "SUMMARY";
export type JobStatus =
  "QUEUED" | "RUNNING" | "SUCCEEDED" | "FAILED" | "CANCELLED";
export type JobType = "EXTRACT" | "EXPLAIN" | "EXPORT";
export type KnowledgeDocumentStatus = "DRAFT" | "APPROVED" | "RETIRED";
export type ReportStatus =
  | "UPLOADED"
  | "EXTRACTING"
  | "REVIEW_REQUIRED"
  | "CONFIRMED"
  | "EXPLAINING"
  | "READY"
  | "FAILED"
  | "DELETING";
export type UserStatus = "ACTIVE" | "SUSPENDED" | "DELETION_PENDING";
export type ValueQualifier = "EQ" | "LT" | "LE" | "GT" | "GE";
