import {
  Link,
  useNavigate,
  useLocation,
  useOutletContext,
  useParams,
} from "react-router-dom";
import { useTranslation } from "react-i18next";
import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { useQuery } from "@tanstack/react-query";
import { UserRound } from "lucide-react";
import { toast } from "sonner";
import { mock, notice } from "../api/endpoints";
import { useUI } from "../store";
import {
  Button,
  Education,
  Load,
  Problem,
  useAction,
  langs,
} from "../components/common";
import type { UserResponse, Language } from "../types";
import { consent } from "../services/consentService";
import { preference } from "../services/userService";
import { erase, deletion } from "../services/deletionService";
import { reset } from "../mock";
export default function Account() {
  const { t, i18n } = useTranslation(),
    { run, busy, qc } = useAction(),
    go = useNavigate(),
    p = useLocation().pathname,
    { requestId } = useParams(),
    { theme, size } = useUI();
  const u = useOutletContext<UserResponse>(),
    [ok, set] = useState(false);
  const { register, handleSubmit } = useForm<{ language: Language }>({
    defaultValues: { language: u.preferredLanguage },
  });
  const q = useQuery({
    queryKey: ["deletion", requestId],
    enabled: !!requestId,
    queryFn: () => deletion(requestId!),
    refetchInterval: (q) =>
      ["PENDING", "RUNNING"].includes(q.state.data?.status || "")
        ? mock
          ? 500
          : 3000
        : false,
  });
  useEffect(() => {
    if (q.data?.status === "COMPLETED") {
      qc.removeQueries({
        predicate: (q) => !["me", "deletion"].includes(String(q.queryKey[0])),
      });
      if (q.data.scope === "ACCOUNT") {
        reset();
        qc.clear();
        go("/login", { replace: true });
      }
    }
  }, [q.data?.status]);
  if (requestId)
    return q.error ? (
      <Problem error={q.error} retry={q.refetch} />
    ) : q.isPending ? (
      <Load />
    ) : (
      <div className="card stack">
        <h2>{t("DELETING")}</h2>
        {q.data
          ? [
              "PENDING",
              "RUNNING",
              q.data.status === "FAILED" ? "FAILED" : "COMPLETED",
            ].map((k) => (
              <span key={k} className={q.data?.status === k ? "pill" : ""}>
                {t(k)}
              </span>
            ))
          : t("missing")}
        <Link to="/app/reports">{t("reports")}</Link>
      </div>
    );
  function change(grant: boolean) {
    run(async () => {
      await consent(grant ? "GRANTED" : "WITHDRAWN");
      useUI.setState({ consented: grant });
      go(grant ? "/app/reports/new" : "/app");
    });
  }
  if (p.endsWith("consent"))
    return (
      <div className="card narrow stack">
        <h2>
          {t("consent")} · {notice}
        </h2>
        <p>{t("notice")}</p>
        {mock && <p>{t("local")}</p>}
        <Education />
        <Link to="/privacy">{t("privacy")}</Link>
        <label>
          <input
            type="checkbox"
            checked={ok}
            onChange={(e) => set(e.target.checked)}
          />{" "}
          {t("agree")}
        </label>
        <Button disabled={!ok || busy} onClick={() => change(true)}>
          {t("continue")}
        </Button>
        <Link to="/app">{t("cancel")}</Link>
        <button disabled={busy} onClick={() => change(false)}>
          {t("withdraw")}
        </button>
      </div>
    );
  const profile = p.endsWith("profile");
  return (
    <>
      <h2>{t(profile ? "profile" : "settings")}</h2>
      {profile ? (
        <div className="card row">
          <UserRound />
          {u.id} · {u.status}
        </div>
      ) : (
        <div className="card stack">
          <h3>{t("theme")}</h3>
          <div className="row">
            {["light", "dark", "system"].map((k) => (
              <Button
                key={k}
                variant={theme === k ? "default" : "outline"}
                onClick={() => useUI.setState({ theme: k })}
              >
                {t(k)}
              </Button>
            ))}
          </div>
          <label>
            {t("size")} {size}%{" "}
            <input
              type="range"
              min="90"
              max="130"
              value={size}
              onChange={(e) => useUI.setState({ size: +e.target.value })}
            />
          </label>
        </div>
      )}
      <form
        className="card stack"
        onSubmit={handleSubmit(({ language }) =>
          run(async () => {
            await preference(language);
            await i18n.changeLanguage(language);
            await qc.invalidateQueries({ queryKey: ["me"] });
            toast.success(t("saved"));
          }),
        )}
      >
        <h3>{t("language")}</h3>
        <select aria-label={t("language")} {...register("language")}>
          {Object.entries(langs).map(([k, v]) => (
            <option key={k} value={k}>
              {v}
            </option>
          ))}
        </select>
        <Button disabled={busy}>{t("save")}</Button>
      </form>
      {!profile && (
        <div className="card stack">
          <h3>{t("controls")}</h3>
          <Link to="/app/consent">{t("consent")}</Link>
          <Link to="/privacy">{t("privacy")}</Link>
          <Link to="/app/reports">{t("delete")}</Link>
          <button
            className="danger"
            disabled={busy}
            onClick={() =>
              confirm(t("sure")) &&
              run(async () => {
                const d = await erase();
                if (!mock) {
                  qc.clear();
                  useUI.setState({ consented: false, initialized: false });
                  toast.success(t("PENDING"));
                  go("/login", { replace: true });
                  return;
                }
                go("/app/deletions/" + d.requestId);
              })
            }
          >
            {t("deleteAccount")}
          </button>
          {mock && (
            <div className="row">
              {["normal", "empty", "error", "loading"].map((k) => (
                <Button
                  key={k}
                  variant="outline"
                  onClick={() => {
                    if (confirm(t("sure"))) {
                      reset(true, k);
                      useUI.setState({ consented: false });
                      qc.clear();
                      go("/app");
                    }
                  }}
                >
                  {t("demo")} · {k}
                </Button>
              ))}
            </div>
          )}
        </div>
      )}
    </>
  );
}
