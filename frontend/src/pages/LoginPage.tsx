import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { Logo, Language, Button, Education, Badge } from "../components/common";
import { useTranslation } from "react-i18next";

import { login } from "../services/authService";
import { mock } from "../api/endpoints";
import { reset, demo } from "../mock";
import { useState } from "react";
import { useQueryClient } from "@tanstack/react-query";
export default function LoginPage() {
  const { t, i18n } = useTranslation(),
    go = useNavigate(),
    [p] = useSearchParams(),
    [loading, set] = useState(false),
    qc = useQueryClient();
  return (
    <main className="wrap duo login">
      <div className="loginPortrait">
        <img src="/reader.png" alt="" />
        <strong>
          {t("headline")} {t("simple")}
        </strong>
      </div>
      <div className="card stack">
        <Logo />
        <Language />
        <h2>{t("welcome")}</h2>
        <p>{t("subtitle")}</p>
        {(p.has("expired") || p.has("error")) && (
          <p role="alert">{t("expired")}</p>
        )}
        <Button
          variant="outline"
          disabled={loading}
          onClick={() => {
            set(true);
            login();
          }}
        >
          {loading ? t("loading") : t("google")}
        </Button>
        {mock && (
          <>
            <Badge />
            <Button
              onClick={() => {
                qc.clear();
                reset(true);
                demo.language = i18n.language as typeof demo.language;
                go(p.get("next") === "upload" ? "/app/reports/new" : "/app");
              }}
            >
              {t("demoLogin")}
            </Button>
          </>
        )}
        <div className="row">
          <Link to="/privacy">{t("privacy")}</Link>
          <Link to="/terms">{t("terms")}</Link>
        </div>
        <Education />
      </div>
    </main>
  );
}
