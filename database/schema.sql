-- MediExplain: create all 19 application tables in your selected database.
-- In SQLTools, select the connection whose Database field is mediexplain.
-- Run this entire file once against an empty application schema.
-- Existing objects are not dropped or overwritten. Any error aborts the transaction.
-- No sample users, reports or other data are inserted.
-- This standalone script does not create Flyway schema history.

BEGIN;
SET LOCAL search_path = public;

-- Initial tables and relationships.
-- UUIDs are generated in Java. All timestamps are UTC-aware.
-- Application authorization must check ownership for every access.
-- This migration creates objects only. It does not create roles or a database.


CREATE TABLE app_users (
 id uuid PRIMARY KEY, identity_issuer text NOT NULL, identity_subject text NOT NULL,
 preferred_language varchar(16) NOT NULL DEFAULT 'en',
 status text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','SUSPENDED','DELETION_PENDING')),
 created_at timestamptz NOT NULL DEFAULT now(), updated_at timestamptz NOT NULL DEFAULT now(),
 UNIQUE(identity_issuer, identity_subject)
);

CREATE TABLE consent_events (
 id uuid PRIMARY KEY, user_id uuid NOT NULL REFERENCES app_users(id),
 purpose text NOT NULL, notice_version text NOT NULL,
 action text NOT NULL CHECK (action IN ('GRANTED','WITHDRAWN')),
 occurred_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE reports (
 id uuid PRIMARY KEY, owner_id uuid NOT NULL REFERENCES app_users(id),
 report_type text NOT NULL DEFAULT 'CBC', report_date date,
 status text NOT NULL DEFAULT 'UPLOADED' CHECK (status IN
 ('UPLOADED','EXTRACTING','REVIEW_REQUIRED','CONFIRMED','EXPLAINING','READY','FAILED','DELETING')),
 current_revision integer NOT NULL DEFAULT 1 CHECK (current_revision > 0),
 lock_version bigint NOT NULL DEFAULT 0,
 created_at timestamptz NOT NULL DEFAULT now(), updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE report_files (
 id uuid PRIMARY KEY, report_id uuid NOT NULL REFERENCES reports(id) ON DELETE CASCADE,
 kind text NOT NULL CHECK (kind IN ('ORIGINAL','PAGE_IMAGE','SUMMARY')),
 revision_number integer, explanation_id uuid,
 storage_key text NOT NULL UNIQUE, mime_type text NOT NULL,
 byte_size bigint NOT NULL CHECK (byte_size > 0), sha256 char(64) NOT NULL,
 created_at timestamptz NOT NULL DEFAULT now(),
 CHECK ((explanation_id IS NULL) = (revision_number IS NULL)),
 CHECK (kind <> 'SUMMARY' OR (explanation_id IS NOT NULL AND revision_number IS NOT NULL))
);
CREATE UNIQUE INDEX one_original_per_report ON report_files(report_id) WHERE kind = 'ORIGINAL';

CREATE TABLE report_pages (
 id uuid PRIMARY KEY, report_id uuid NOT NULL REFERENCES reports(id) ON DELETE CASCADE,
 page_number integer NOT NULL CHECK (page_number > 0),
 extraction_method text CHECK (extraction_method IN ('PDF_TEXT','OCR','MIXED')),
 extractor_version text, extracted_text text, warnings jsonb NOT NULL DEFAULT '[]',
 UNIQUE(report_id, page_number), UNIQUE(id, report_id)
);

CREATE TABLE report_revisions (
 report_id uuid NOT NULL REFERENCES reports(id) ON DELETE CASCADE,
 revision_number integer NOT NULL CHECK (revision_number > 0),
 created_at timestamptz NOT NULL DEFAULT now(), confirmed_at timestamptz,
 confirmed_by uuid REFERENCES app_users(id),
 PRIMARY KEY(report_id, revision_number),
 CHECK ((confirmed_at IS NULL) = (confirmed_by IS NULL))
);
ALTER TABLE reports ADD CONSTRAINT reports_current_revision_fk
 FOREIGN KEY(id, current_revision) REFERENCES report_revisions(report_id, revision_number)
 DEFERRABLE INITIALLY DEFERRED;

CREATE TABLE test_catalog (
 id uuid PRIMARY KEY, code text NOT NULL UNIQUE, display_name text NOT NULL,
 aliases jsonb NOT NULL DEFAULT '[]', active boolean NOT NULL DEFAULT true
);

CREATE TABLE observations (
 id uuid PRIMARY KEY, report_id uuid NOT NULL, revision_number integer NOT NULL,
 test_id uuid REFERENCES test_catalog(id), source_page_id uuid,
 original_test_name text NOT NULL, raw_value text NOT NULL,
 numeric_value numeric, value_qualifier text CHECK (value_qualifier IN ('EQ','LT','LE','GT','GE')),
 qualitative_value text, raw_unit text, normalized_unit text,
 raw_reference_range text, range_low numeric, range_high numeric,
 low_inclusive boolean, high_inclusive boolean,
 reference_context text, lab_flag text,
 comparison_status text NOT NULL DEFAULT 'UNDETERMINED'
 CHECK (comparison_status IN ('BELOW','WITHIN','ABOVE','UNDETERMINED','NOT_APPLICABLE')),
 source_excerpt text, source_bbox jsonb,
 extraction_confidence numeric CHECK (extraction_confidence BETWEEN 0 AND 1),
 requires_review boolean NOT NULL DEFAULT true,
 reviewed_at timestamptz, reviewed_by uuid REFERENCES app_users(id),
 warnings jsonb NOT NULL DEFAULT '[]',
 FOREIGN KEY(report_id, revision_number) REFERENCES report_revisions(report_id, revision_number) ON DELETE CASCADE,
 FOREIGN KEY(source_page_id, report_id) REFERENCES report_pages(id, report_id),
 UNIQUE(id, report_id, revision_number),
 CHECK (range_low IS NULL OR range_high IS NULL OR range_low <= range_high),
 CHECK ((reviewed_at IS NULL) = (reviewed_by IS NULL))
);

CREATE TABLE knowledge_documents (
 id uuid PRIMARY KEY, source_url text NOT NULL, title text NOT NULL,
 publisher text, version text NOT NULL, content_sha256 char(64) NOT NULL,
 reuse_permission text NOT NULL,
 status text NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','APPROVED','RETIRED')),
 reviewed_by_reference text, reviewed_at timestamptz,
 created_at timestamptz NOT NULL DEFAULT now(),
 UNIQUE(source_url, version),
 CHECK (status <> 'APPROVED' OR (reviewed_at IS NOT NULL AND reviewed_by_reference IS NOT NULL))
);

CREATE TABLE knowledge_passages (
 id uuid PRIMARY KEY, document_id uuid NOT NULL REFERENCES knowledge_documents(id),
 passage_number integer NOT NULL, language varchar(16) NOT NULL,
 content text NOT NULL, UNIQUE(document_id, passage_number, language)
);
CREATE TABLE passage_tests (
 passage_id uuid NOT NULL REFERENCES knowledge_passages(id),
 test_id uuid NOT NULL REFERENCES test_catalog(id), PRIMARY KEY(passage_id, test_id)
);

CREATE TABLE explanations (
 id uuid PRIMARY KEY, report_id uuid NOT NULL, revision_number integer NOT NULL,
 language varchar(16) NOT NULL, model_identifier text NOT NULL,
 model_digest text NOT NULL, prompt_version text NOT NULL,
 generation_config jsonb NOT NULL DEFAULT '{}',
 status text NOT NULL CHECK (status IN ('PENDING','GENERATING','VALIDATED','REJECTED','FAILED')),
 structured_output jsonb, validation_results jsonb, input_sha256 char(64),
 created_at timestamptz NOT NULL DEFAULT now(), completed_at timestamptz,
 FOREIGN KEY(report_id, revision_number) REFERENCES report_revisions(report_id, revision_number) ON DELETE CASCADE,
 UNIQUE(id, report_id, revision_number), UNIQUE(id, report_id),
 CHECK (status <> 'VALIDATED' OR (structured_output IS NOT NULL AND validation_results IS NOT NULL AND completed_at IS NOT NULL))
);

CREATE TABLE explanation_sources (
 explanation_id uuid NOT NULL REFERENCES explanations(id) ON DELETE CASCADE,
 passage_id uuid NOT NULL REFERENCES knowledge_passages(id),
 citation_key text NOT NULL, PRIMARY KEY(explanation_id, citation_key),
 UNIQUE(explanation_id, passage_id)
);

ALTER TABLE report_files ADD CONSTRAINT report_files_explanation_fk
 FOREIGN KEY(explanation_id, report_id, revision_number)
 REFERENCES explanations(id, report_id, revision_number) ON DELETE CASCADE;

CREATE TABLE processing_jobs (
 id uuid PRIMARY KEY, report_id uuid NOT NULL REFERENCES reports(id) ON DELETE CASCADE,
 revision_number integer, explanation_id uuid,
 job_type text NOT NULL CHECK (job_type IN ('EXTRACT','EXPLAIN','EXPORT')),
 deduplication_key text NOT NULL UNIQUE,
 status text NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED','RUNNING','SUCCEEDED','FAILED','CANCELLED')),
 attempts integer NOT NULL DEFAULT 0 CHECK (attempts >= 0),
 max_attempts integer NOT NULL DEFAULT 3 CHECK (max_attempts > 0),
 available_at timestamptz NOT NULL DEFAULT now(), lease_expires_at timestamptz,
 locked_by text, last_error_code text,
 created_at timestamptz NOT NULL DEFAULT now(), completed_at timestamptz,
 FOREIGN KEY(report_id, revision_number) REFERENCES report_revisions(report_id, revision_number),
 FOREIGN KEY(explanation_id, report_id, revision_number) REFERENCES explanations(id, report_id, revision_number),
 CHECK ((explanation_id IS NULL) OR (revision_number IS NOT NULL)),
 CHECK (job_type NOT IN ('EXPLAIN','EXPORT') OR (explanation_id IS NOT NULL AND revision_number IS NOT NULL))
);

CREATE TABLE feedback (
 id uuid PRIMARY KEY, user_id uuid NOT NULL REFERENCES app_users(id),
 report_id uuid NOT NULL REFERENCES reports(id) ON DELETE CASCADE,
 explanation_id uuid, category text NOT NULL, comment text,
 status text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','REVIEWED','RESOLVED')),
 created_at timestamptz NOT NULL DEFAULT now(),
 FOREIGN KEY(explanation_id, report_id) REFERENCES explanations(id, report_id) ON DELETE CASCADE
);

-- Retained events contain pseudonymous references, never report contents.
CREATE TABLE audit_events (
 id uuid PRIMARY KEY, actor_reference uuid, action text NOT NULL,
 resource_type text NOT NULL, resource_reference uuid, request_id uuid,
 occurred_at timestamptz NOT NULL DEFAULT now(), outcome text NOT NULL
);

-- Independent of reports so deletion can finish after the report row is gone.
CREATE TABLE deletion_requests (
 id uuid PRIMARY KEY, requester_reference uuid NOT NULL,
 scope text NOT NULL CHECK (scope IN ('REPORT','ACCOUNT')),
 target_reference uuid NOT NULL,
 status text NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','RUNNING','COMPLETED','FAILED')),
 requested_at timestamptz NOT NULL DEFAULT now(), completed_at timestamptz,
 attempts integer NOT NULL DEFAULT 0, last_error_code text
);
CREATE TABLE deletion_objects (
 deletion_request_id uuid NOT NULL REFERENCES deletion_requests(id) ON DELETE CASCADE,
 storage_key text NOT NULL, deleted_at timestamptz,
 PRIMARY KEY(deletion_request_id, storage_key)
);

CREATE TABLE idempotency_requests (
 user_id uuid NOT NULL REFERENCES app_users(id), request_key text NOT NULL,
 operation text NOT NULL, request_sha256 char(64) NOT NULL,
 resource_reference uuid, response_code integer,
 created_at timestamptz NOT NULL DEFAULT now(), expires_at timestamptz NOT NULL,
 PRIMARY KEY(user_id, operation, request_key)
);

CREATE INDEX reports_owner_created ON reports(owner_id, created_at DESC);
CREATE INDEX consents_user_purpose ON consent_events(user_id, purpose, occurred_at DESC);
CREATE INDEX observations_revision ON observations(report_id, revision_number);
CREATE INDEX explanations_report_created ON explanations(report_id, created_at DESC);
CREATE INDEX passages_document ON knowledge_passages(document_id);
CREATE INDEX passage_tests_test ON passage_tests(test_id);
CREATE INDEX jobs_ready ON processing_jobs(available_at, created_at) WHERE status = 'QUEUED';
CREATE INDEX jobs_expired_lease ON processing_jobs(lease_expires_at) WHERE status = 'RUNNING';
CREATE INDEX jobs_report ON processing_jobs(report_id);
CREATE INDEX feedback_report ON feedback(report_id);
CREATE INDEX audit_resource_time ON audit_events(resource_reference, occurred_at DESC);
CREATE INDEX deletion_pending ON deletion_requests(requested_at) WHERE status IN ('PENDING','FAILED');
CREATE INDEX idempotency_expiry ON idempotency_requests(expires_at);





-- Additional integrity constraints and indexes.
-- These references connect rows removed along separate cascade paths.
-- Check them at commit so a whole-report deletion is independent of trigger order.
ALTER TABLE observations ALTER CONSTRAINT observations_source_page_id_report_id_fkey
 DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE processing_jobs ALTER CONSTRAINT processing_jobs_report_id_revision_number_fkey
 DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE processing_jobs ALTER CONSTRAINT processing_jobs_explanation_id_report_id_revision_number_fkey
 DEFERRABLE INITIALLY DEFERRED;

ALTER TABLE reports ADD CONSTRAINT reports_id_owner_unique UNIQUE(id, owner_id);
ALTER TABLE report_revisions ADD CONSTRAINT revision_confirmation_owner_fk
 FOREIGN KEY(report_id, confirmed_by) REFERENCES reports(id, owner_id);
ALTER TABLE observations ADD CONSTRAINT observation_reviewer_owner_fk
 FOREIGN KEY(report_id, reviewed_by) REFERENCES reports(id, owner_id);
ALTER TABLE feedback ADD CONSTRAINT feedback_owner_fk
 FOREIGN KEY(report_id, user_id) REFERENCES reports(id, owner_id);

ALTER TABLE report_pages ADD CONSTRAINT page_warnings_array CHECK(jsonb_typeof(warnings) = 'array');
ALTER TABLE test_catalog ADD CONSTRAINT aliases_array CHECK(jsonb_typeof(aliases) = 'array');
ALTER TABLE observations ADD CONSTRAINT observation_warnings_array CHECK(jsonb_typeof(warnings) = 'array');
ALTER TABLE observations ADD CONSTRAINT observation_bbox_object
 CHECK(source_bbox IS NULL OR jsonb_typeof(source_bbox) = 'object');
ALTER TABLE observations ADD CONSTRAINT observation_numeric_qualifier
 CHECK((numeric_value IS NULL) = (value_qualifier IS NULL));
ALTER TABLE observations ADD CONSTRAINT observation_numeric_finite
 CHECK(numeric_value IS NULL OR numeric_value::text NOT IN ('NaN','Infinity','-Infinity'));
ALTER TABLE observations ADD CONSTRAINT observation_bounds_finite
 CHECK((range_low IS NULL OR range_low::text NOT IN ('NaN','Infinity','-Infinity'))
 AND (range_high IS NULL OR range_high::text NOT IN ('NaN','Infinity','-Infinity')));
ALTER TABLE observations ADD CONSTRAINT observation_review_completed
 CHECK(requires_review OR (reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL));

ALTER TABLE knowledge_passages ADD CONSTRAINT positive_passage_number CHECK(passage_number > 0);
ALTER TABLE explanations ADD CONSTRAINT generation_config_object CHECK(jsonb_typeof(generation_config) = 'object');
ALTER TABLE explanations ADD CONSTRAINT explanation_output_object
 CHECK(structured_output IS NULL OR jsonb_typeof(structured_output) = 'object');
ALTER TABLE explanations ADD CONSTRAINT validation_results_object
 CHECK(validation_results IS NULL OR jsonb_typeof(validation_results) = 'object');
ALTER TABLE processing_jobs ADD CONSTRAINT running_job_lease
 CHECK(status <> 'RUNNING' OR (locked_by IS NOT NULL AND lease_expires_at IS NOT NULL));
ALTER TABLE processing_jobs ADD CONSTRAINT job_attempt_limit CHECK(attempts <= max_attempts);
ALTER TABLE deletion_requests ADD CONSTRAINT nonnegative_deletion_attempts CHECK(attempts >= 0);
ALTER TABLE idempotency_requests ADD CONSTRAINT idempotency_expiry_order CHECK(expires_at > created_at);
ALTER TABLE idempotency_requests ADD CONSTRAINT valid_response_code CHECK(response_code BETWEEN 100 AND 599);

CREATE INDEX files_report ON report_files(report_id);
CREATE INDEX files_explanation ON report_files(explanation_id) WHERE explanation_id IS NOT NULL;
CREATE INDEX observation_source_page ON observations(source_page_id) WHERE source_page_id IS NOT NULL;
CREATE INDEX explanation_sources_passage ON explanation_sources(passage_id);


COMMIT;

-- Verify the created tables.
SELECT table_name
FROM information_schema.tables
WHERE table_schema = 'public'
  AND table_type = 'BASE TABLE'
ORDER BY table_name;
