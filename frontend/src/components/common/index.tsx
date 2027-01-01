import { useTranslation } from "react-i18next";
import { useState, type ReactNode } from "react";
import { Link } from "react-router-dom";
import { Moon, Sun, Languages, ShieldCheck } from "lucide-react";
import { toast } from "sonner";
import { message } from "../../api/errorHandler";
import { useUI } from "../../store";
import { mock } from "../../api/endpoints";
import { Button } from "../ui/button";
import { useQueryClient } from "@tanstack/react-query";
import * as Dialog from "@radix-ui/react-dialog";
export { Button };
export const langs = { en: "English", hi: "हिन्दी", or: "ଓଡ଼ିଆ" };
export function Logo() {
  return (
    <Link className="logo" to="/">
      <svg width="40" height="42" viewBox="0 0 40 42" fill="none">
        <path
          fill="#0d9488"
          d="M4 9Q4 1 12 1H25L37 13V33Q37 41 29 41H12Q4 41 4 33Z"
        />
        <path fill="#87e9da" d="M25 1V9Q25 13 29 13H37Z" />
        <path
          stroke="white"
          strokeWidth="2.6"
          strokeLinejoin="round"
          d="M0 25H10L14 15L20 29L25 19L28 25H40"
        />
      </svg>
      <span>
        Medi<b>Explain</b>
      </span>
    </Link>
  );
}
export function Language() {
  const { t, i18n } = useTranslation();
  return (
    <label className="row lang">
      <Languages size={18} />
      <select
        aria-label={t("language")}
        value={i18n.language}
        onChange={(e) => i18n.changeLanguage(e.target.value)}
      >
        {Object.entries(langs).map(([v, s]) => (
          <option key={v} value={v}>
            {s}
          </option>
        ))}
      </select>
    </label>
  );
}
export function Theme() {
  const { t } = useTranslation();
  const theme = useUI((s) => s.theme);
  const dark =
    theme === "dark" ||
    (theme === "system" && matchMedia("(prefers-color-scheme: dark)").matches);
  return (
    <button
      aria-label={t("theme")}
      onClick={() => useUI.setState({ theme: dark ? "light" : "dark" })}
    >
      {dark ? <Sun /> : <Moon />}
    </button>
  );
}
export function Education() {
  const { t } = useTranslation();
  return (
    <small className="row">
      <ShieldCheck size={17} />
      {t("education")}
    </small>
  );
}
export function Badge() {
  const { t } = useTranslation();
  return mock ? <span className="pill">{t("demo")}</span> : null;
}
export function Load() {
  const { t } = useTranslation();
  return (
    <div role="status" className="skeleton">
      {t("loading")}…
    </div>
  );
}
export function Problem({
  error,
  retry,
}: {
  error: unknown;
  retry?: () => void;
}) {
  const { t } = useTranslation();
  return (
    <div className="card" role="alert">
      {message(error)} {retry && <Button onClick={retry}>{t("retry")}</Button>}{" "}
      <Link to="/app/consent">{t("consent")}</Link>
    </div>
  );
}
export function useAction() {
  const [busy, set] = useState(false),
    qc = useQueryClient();
  async function run(action: () => Promise<unknown>) {
    if (busy) return;
    set(true);
    try {
      await action();
    } catch (e) {
      toast.error(message(e));
    } finally {
      set(false);
    }
  }
  return { busy, run, qc };
}
export function Modal({
  label,
  children,
}: {
  label: string;
  children: ReactNode;
}) {
  const { t } = useTranslation();
  return (
    <Dialog.Root>
      <Dialog.Trigger className="btn outlineBtn">{label}</Dialog.Trigger>
      <Dialog.Portal>
        <Dialog.Overlay className="veil" />
        <Dialog.Content
          aria-describedby={undefined}
          className="card modal stack"
        >
          <Dialog.Title>{label}</Dialog.Title>
          {children}
          <Dialog.Close>{t("cancel")}</Dialog.Close>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  );
}
