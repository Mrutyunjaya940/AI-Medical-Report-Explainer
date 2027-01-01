import {
  useEffect,
  useLayoutEffect,
  useRef,
  useState,
  type ReactNode,
} from "react";
import { Link } from "react-router-dom";
import { useTranslation } from "react-i18next";
import { Language, Theme, langs } from "../components/common";
import { mock } from "../api/endpoints";
import "../styles/report-home.css";

let introduced = false;
function Splash() {
  const [step, set] = useState(0);
  useEffect(() => {
    if (introduced || matchMedia("(prefers-reduced-motion: reduce)").matches) {
      set(102);
      return;
    }
    const start = performance.now();
    let frame = 0;
    function draw(now: number) {
      const elapsed = now - start;
      set(
        elapsed >= 2900
          ? 102
          : elapsed >= 2200
            ? 101
            : Math.min(100, Math.floor(elapsed / 20)),
      );
      if (elapsed < 2900) frame = requestAnimationFrame(draw);
      else introduced = true;
    }
    frame = requestAnimationFrame(draw);
    return () => cancelAnimationFrame(frame);
  }, []);
  return step < 102 && !introduced ? (
    <div aria-hidden className={"intro " + (step === 101 ? "out" : "")}>
      {Math.min(100, step)}
    </div>
  ) : null;
}

function Mosaic({
  image,
  children,
  id,
}: {
  image?: string;
  children: ReactNode;
  id: string;
}) {
  const ref = useRef<HTMLElement>(null);
  useLayoutEffect(() => {
    const root = ref.current!;
    const reveal = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          root.classList.add("revealed");
          reveal.disconnect();
        }
      },
      { threshold: 0.15 },
    );
    reveal.observe(root);
    const tiles = Array.from(root.querySelectorAll<HTMLElement>("[data-tile]"));
    const img = new Image();
    function paint() {
      if (!img.naturalWidth) return;
      const w = root.clientWidth,
        h = root.clientHeight;
      const scale = Math.max(w / img.naturalWidth, h / img.naturalHeight);
      const width = img.naturalWidth * scale,
        height = img.naturalHeight * scale;
      const focal = w < 768 ? (id === "home" ? 0.785 : 0.65) : 0.8;
      for (const tile of tiles) {
        tile.style.backgroundImage = "url(" + image + ")";
        tile.style.backgroundSize = width + "px " + height + "px";
        tile.style.backgroundPosition =
          -(tile.offsetLeft + (width - w) * focal) +
          "px " +
          -tile.offsetTop +
          "px";
      }
    }
    const observer = new ResizeObserver(paint);
    if (image) {
      img.onload = paint;
      img.src = image;
      observer.observe(root);
      tiles.forEach((tile) => observer.observe(tile));
    }
    return () => {
      img.onload = null;
      observer.disconnect();
      reveal.disconnect();
    };
  }, [image, id]);
  return (
    <section ref={ref} id={id} className="mosaic">
      {children}
    </section>
  );
}

function Arrow() {
  return (
    <svg width="18" height="18" viewBox="0 0 14 14" fill="none" aria-hidden>
      <path
        d="M1 7h12m0 0L8 2m5 5L8 12"
        stroke="currentColor"
        strokeWidth="1.5"
        strokeLinecap="round"
        strokeLinejoin="round"
        transform="rotate(-45 7 7)"
      />
    </svg>
  );
}
function Top() {
  const { t } = useTranslation(),
    dialog = useRef<HTMLDialogElement>(null);
  const [open, set] = useState(false);
  useEffect(() => {
    if (!open) return;
    const saved = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => {
      document.body.style.overflow = saved;
    };
  }, [open]);
  return (
    <>
      <header className="paperNav">
        <a className="wordmark" href="#home">
          MEDI
          <br />
          EXPLAIN
        </a>
        <button
          className="menuKey"
          aria-label={t("menu")}
          aria-expanded={open}
          onClick={() => {
            dialog.current?.showModal();
            set(true);
          }}
        >
          <span>{t("menu")}</span>
          <i />
        </button>
        <div className="tools">
          <Language />
          <Theme />
          <Link to="/login">{t("login")}</Link>
        </div>
      </header>
      <dialog
        ref={dialog}
        className="drawer"
        aria-label={t("menu")}
        onClose={() => set(false)}
        onClick={(e) => {
          if (e.target === e.currentTarget) dialog.current?.close();
        }}
      >
        <div>
          <button
            className="dismiss"
            aria-label={t("cancel")}
            onClick={() => dialog.current?.close()}
          >
            ×
          </button>
          {["home", "features", "how", "about", "faq", "privacy", "terms"].map(
            (k, i) => (
              <Link
                key={k}
                style={{ animationDelay: 100 + i * 60 + "ms" }}
                to={
                  [
                    "/",
                    "/features",
                    "/how-it-works",
                    "/about",
                    "/help",
                    "/privacy",
                    "/terms",
                  ][i]
                }
                onClick={() => {
                  dialog.current?.close();
                  if (!i) window.scrollTo(0, 0);
                }}
              >
                {t(k)}
              </Link>
            ),
          )}
          <Link className="paperBtn ink" to="/app/reports/new">
            {t("cta")}
            <Arrow />
          </Link>
        </div>
      </dialog>
    </>
  );
}
export default function ReportHome({ preview }: { preview: ReactNode }) {
  const { t, i18n } = useTranslation();
  const [active, choose] = useState(0);
  const steps = ["upload", "review", "explanation", "questions"];
  const captions = ["drop", "verify", "explainText", "questionText"];
  const english = i18n.language === "en";
  return (
    <div className="paper">
      <Splash />
      <Top />
      <main>
        <Mosaic image="/doctor.png" id="home">
          {["explanation", "languages", "controls"].map((k, i) => (
            <a
              key={k}
              data-tile
              href={["#steps", "#sample", "/privacy"][i]}
              className="strip"
            >
              <span>0{i + 1}</span>
              {t(k)}
              <Arrow />
            </a>
          ))}
          <div className="cover" data-tile>
            <p>{t("subtitle")}</p>
            <div className="coverTitle">
              <div className="langRow">
                {Object.entries(langs).map(([k, v]) => (
                  <button
                    key={k}
                    aria-pressed={k === i18n.language}
                    onClick={() => i18n.changeLanguage(k)}
                  >
                    {v}
                  </button>
                ))}
              </div>
              <h1>
                {english ? (
                  <>
                    Reports,
                    <br /> simplified.
                  </>
                ) : (
                  <>
                    {t("headline")}
                    <br />
                    {t("simple")}
                  </>
                )}
              </h1>
            </div>
            <div className="actions">
              <Link className="paperBtn ink" to="/app/reports/new">
                {t("cta")} <Arrow />
              </Link>
              <a className="paperBtn" href="#sample">
                {t("explore")}
              </a>
            </div>
          </div>
        </Mosaic>
        <Mosaic image="/lab.png" id="steps">
          <div data-tile className="stepHead">
            <h2>{t("how")}</h2>
            <strong>{t("cbc")} · CBC</strong>
          </div>
          <div data-tile className="stepPhoto">
            <Link className="paperBtn" to="/app/reports/new">
              {t("upload")} <Arrow />
            </Link>
          </div>
          <div data-tile className="stepCopy" aria-live="polite">
            <h3>{t(steps[active])}</h3>
            <p>{t(captions[active])}</p>
          </div>
          <div data-tile className="stepChoices">
            {steps.map((k, i) => (
              <button
                key={k}
                aria-pressed={i === active}
                onClick={() => choose(i)}
              >
                {t(k)}
                <span>0{i + 1}</span>
              </button>
            ))}
          </div>
        </Mosaic>
        <Mosaic id="sample">
          <div className="sampleHead">
            <h2>{english ? "A sample CBC" : t("cbc")}</h2>
            <p>{t("education")}</p>
          </div>
          <div className="sampleDoc">{preview}</div>
          <div className="sampleFoot">
            <strong>{t("questions")}</strong>
            <Link to={mock ? "/login?demo" : "/login"} className="paperBtn">
              {t(mock ? "demoLogin" : "start")}
              <Arrow />
            </Link>
          </div>
          <div className="patient">
            <img src="/reader.png" loading="lazy" alt="" />
            <div>
              {[
                ["/how-it-works", "how"],
                ["/help", "help"],
              ].map(([url, k]) => (
                <Link key={url} to={url}>
                  {t(k)}
                  <span>
                    <Arrow />
                  </span>
                </Link>
              ))}
            </div>
          </div>
        </Mosaic>
      </main>
      <footer>
        <strong>MediExplain © {new Date().getFullYear()}</strong>
        <Link to="/privacy">{t("privacy")}</Link>
        <Link to="/terms">{t("terms")}</Link>
      </footer>
    </div>
  );
}
