import { mock } from "../api/endpoints";
import { Link, NavLink, useLocation } from "react-router-dom";
import { useTranslation } from "react-i18next";
import { useState, useEffect } from "react";
import {
  ArrowRight,
  Menu,
  FileText,
  Languages,
  History,
  ShieldCheck,
  MessagesSquare,
  Sparkles,
  ChevronDown,
  Activity,
} from "lucide-react";
import { motion } from "motion/react";
import { Logo, Language, Theme, Education, langs } from "../components/common";
import { sample } from "../mock";
import ReportHome from "./ReportHome";
const nav = [
  ["/", "home"],
  ["/features", "features"],
  ["/how-it-works", "how"],
  ["/about", "about"],
  ["/help", "faq"],
];
export function Preview() {
  const { t, i18n } = useTranslation();
  const [open, set] = useState(0);
  return (
    <div className="art" id="preview">
      <div className="sheet card">
        <div className="row">
          <span className="icon">
            <Activity />
          </span>
          <div>
            <small>{t("synthetic")}</small>
            <h3>{t("cbc")}</h3>
          </div>
        </div>
        <div className="tabs">
          {Object.entries(langs).map(([k, v]) => (
            <button
              key={k}
              aria-pressed={i18n.language === k}
              onClick={() => i18n.changeLanguage(k)}
            >
              {v}
            </button>
          ))}
        </div>
        <div className="scanner">
          {sample.map(([name, n, u], i) => (
            <div key={name}>
              <button
                className="testrow"
                aria-expanded={open === i}
                onClick={() => set(open === i ? -1 : i)}
              >
                <strong>{name}</strong>
                <b>
                  {n} <small>{u}</small>
                </b>
                <ChevronDown size={16} />
              </button>
              {open === i && (
                <motion.div
                  initial={{ opacity: 0 }}
                  animate={{ opacity: 1 }}
                  className="inset"
                >
                  <Sparkles size={16} />
                  {t("example" + i)}
                </motion.div>
              )}
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
export default function LandingPage() {
  const { t, i18n } = useTranslation(),
    path = useLocation().pathname;
  const [menu, set] = useState(false),
    [scroll, s] = useState(false);
  useEffect(() => {
    const f = () => s(scrollY > 16);
    window.addEventListener("scroll", f);
    return () => window.removeEventListener("scroll", f);
  }, []);
  if (path === "/") return <ReportHome preview={<Preview />} />;
  const links = nav.map(([url, key]) => (
    <NavLink key={url} to={url} onClick={() => set(false)}>
      {t(key)}
    </NavLink>
  ));
  return (
    <>
      <header className={scroll ? "shadow-sm" : ""}>
        <div className="wrap bar">
          <Logo />
          <nav className={menu ? "open" : ""}>
            {links}
            <Link className="mobile" to="/login">
              {t("login")}
            </Link>
          </nav>
          <div className="row">
            <Language />
            <Theme />
            <Link className="desk" to="/login">
              {t("login")}
            </Link>
            <Link className="btn primary desk" to="/login">
              {t("start")} <ArrowRight size={16} />
            </Link>
            <button
              className="mobile"
              aria-label={t("menu")}
              onClick={() => set(!menu)}
            >
              <Menu />
            </button>
          </div>
        </div>
      </header>
      <main>
        {path === "/features" && (
          <section className="wrap">
            <h2>{t("features")}</h2>
            <div className="grid3">
              {[
                Sparkles,
                Languages,
                FileText,
                History,
                MessagesSquare,
                ShieldCheck,
              ].map((Icon, i) => (
                <article className="card stack" key={i}>
                  <span className="icon">
                    <Icon />
                  </span>
                  <h3>
                    {
                      [
                        t("explanation"),
                        t("languages"),
                        "PDF · JPG · PNG",
                        t("reports"),
                        t("questions"),
                        t("controls"),
                      ][i]
                    }
                  </h3>
                  <p>
                    {
                      [
                        t("explainText"),
                        Object.values(langs).join(" · "),
                        t("drop"),
                        t("historyText"),
                        t("questionText"),
                        t("notice"),
                      ][i]
                    }
                  </p>
                </article>
              ))}
            </div>
          </section>
        )}
        {path === "/how-it-works" && (
          <section className="wrap">
            <h2>{t("how")}</h2>
            <div className="steps">
              {[
                "upload",
                "EXTRACTING",
                "review",
                "explanation",
                "questions",
              ].map((k, i) => (
                <motion.div
                  key={k}
                  initial={{ opacity: 0.65 }}
                  whileInView={{ opacity: 1 }}
                  viewport={{ amount: 0.8 }}
                >
                  <b className="icon">{i + 1}</b>
                  <strong>{t(k)}</strong>
                </motion.div>
              ))}
            </div>
            <div className="grid3">
              {Object.entries(langs).map(([k, v]) => (
                <button
                  className="card stack"
                  key={k}
                  onClick={() => i18n.changeLanguage(k)}
                  aria-pressed={k === i18n.language}
                >
                  <b>{v}</b>
                  {i18n.getFixedT(k)("upload")}
                </button>
              ))}
            </div>
          </section>
        )}
        {path === "/help" && (
          <section className="wrap narrow">
            <h2>{t("faq")}</h2>
            {[
              t("subtitle"),
              t("cbc") + " · PDF, JPEG, PNG",
              t("explainText"),
              t("notice"),
              t("adult"),
              Object.values(langs).join(" · "),
            ].map((v, i) => (
              <details key={i}>
                <summary>{t("faq" + i)}</summary>
                <p>{v}</p>
              </details>
            ))}
          </section>
        )}
        {["/about", "/terms", "/privacy"].includes(path) && (
          <section className="wrap narrow stack">
            <h2>{t(path.slice(1))}</h2>
            <p>{t("adult")}</p>
            <p>{t("subtitle")}</p>
            <p>{t("notice")}</p>
            {mock && <p>{t("local")}</p>}
            <Education />
          </section>
        )}
      </main>
      <footer>
        <div className="wrap stack">
          <Logo />
          <p>Understand Your Medical Reports, Simply.</p>
          <div className="row">
            {links}
            <Link to="/privacy">{t("privacy")}</Link>
            <Link to="/terms">{t("terms")}</Link>
          </div>
          <Education />© {new Date().getFullYear()} MediExplain
        </div>
      </footer>
    </>
  );
}
