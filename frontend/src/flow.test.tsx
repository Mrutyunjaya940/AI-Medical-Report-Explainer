// @vitest-environment jsdom
import { test, expect } from "vitest";
import { render, screen } from "@testing-library/react";
import "./i18n";
import { Badge } from "./components/common";
import { validate } from "./utils/file";
import { validated } from "./services/explanationService";
import { reset, add, explain, get, save } from "./mock";
import { Failure, message } from "./api/errorHandler";
test("demo marker", () => {
  render(<Badge />);
  expect(screen.getByText("Demo mode")).toBeTruthy();
});
test("rejects mismatches, empty and oversized files", () => {
  expect(validate(new File(["x"], "x.jpg", { type: "application/pdf" }))).toBe(
    "format",
  );
  expect(validate(new File([], "x.pdf"))).toBe("zero");
  expect(validate(new File([new ArrayBuffer(11000000)], "x.png"))).toBe(
    "large",
  );
});
test("only matching validated explanations", () => {
  reset(true);
  const id = add("READY").reportId,
    r = get(id),
    e = explain(id, "en");
  expect(validated(e, r, "en")).toBeTruthy();
  expect(validated({ ...e, status: "REJECTED" }, r, "en")).toBeNull();
  expect(validated(e, r, "hi")).toBeNull();
  expect(validated(e, { ...r, currentRevision: 2 }, "en")).toBeNull();
});
test("revision conflict and friendly failure", () => {
  const id = add("REVIEW_REQUIRED").reportId;
  expect(() =>
    save(id, { revisionNumber: 1, lockVersion: 5, corrections: [] }),
  ).toThrow(Failure);
  expect(message(new Failure(409))).toContain("Reload");
  expect(message(new Failure(500, "internal database error"))).not.toContain(
    "database",
  );
});
