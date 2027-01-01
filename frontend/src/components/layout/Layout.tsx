import {
  NavLink,
  Link,
  Outlet,
  useLocation,
  useNavigate,
} from "react-router-dom";
import {
  LayoutDashboard,
  UploadCloud,
  Files,
  UserRound,
  Settings,
  LifeBuoy,
  LogOut,
  PanelLeft,
  Menu,
  X,
  Plus,
} from "lucide-react";
import { useTranslation } from "react-i18next";
import { Logo, Theme, Language, Badge, useAction } from "../common";
import { logout } from "../../services/authService";
import { useUI } from "../../store";
import type { UserResponse } from "../../types";
import { motion } from "motion/react";
const items = ["dashboard", "upload", "reports", "profile", "settings", "help"],
  urls = [
    "/app",
    "/app/reports/new",
    "/app/reports",
    "/app/profile",
    "/app/settings",
    "/help",
  ],
  icons = [LayoutDashboard, UploadCloud, Files, UserRound, Settings, LifeBuoy];
export default function Layout({ user }: { user: UserResponse }) {
  const { collapsed, drawer } = useUI(),
    { t } = useTranslation(),
    { run, qc } = useAction(),
    go = useNavigate(),
    path = useLocation().pathname;
  const title =
    items[urls.indexOf(path)] ||
    (path.includes("/deletions/") ? "delete" : path.split("/").pop()!);
  function exit() {
    run(async () => {
      await logout();
      qc.clear();
      useUI.setState({ consented: false, initialized: false, drawer: false });
      go("/login", { replace: true });
    });
  }
  function link(i: number) {
    const Icon = icons[i];
    return (
      <NavLink
        end
        key={i}
        title={t(items[i])}
        aria-label={t(items[i])}
        to={urls[i]}
        onClick={() => useUI.setState({ drawer: false })}
      >
        <Icon />
        <span>{t(items[i])}</span>
      </NavLink>
    );
  }
  return (
    <div
      className={
        "shell " + (collapsed ? "small " : "") + (drawer ? "show" : "")
      }
    >
      {drawer && (
        <button
          className="veil"
          aria-label={t("cancel")}
          onClick={() => useUI.setState({ drawer: false })}
        />
      )}
      <motion.aside>
        <Logo />
        <button
          className="mobile"
          aria-label={t("cancel")}
          onClick={() => useUI.setState({ drawer: false })}
        >
          <X />
        </button>
        {items.map((_, i) => link(i))}
        <button title={t("logout")} onClick={exit}>
          <LogOut />
          <span>{t("logout")}</span>
        </button>
      </motion.aside>
      <div className="workspace">
        <header className="bar">
          <div className="row">
            <button
              className="desk"
              aria-label={t("menu")}
              onClick={() => useUI.setState({ collapsed: !collapsed })}
            >
              <PanelLeft />
            </button>
            <button
              className="mobile"
              aria-label={t("menu")}
              onClick={() => useUI.setState({ drawer: true })}
            >
              <Menu />
            </button>
            <span className="desk">
              <Link to="/app">{t("home")}</Link> / {t(title)}
            </span>
            <Badge />
          </div>
          <div className="row">
            <Link
              className="desk"
              to="/app/reports/new"
              aria-label={t("upload")}
            >
              <Plus />
            </Link>
            <Language />
            <Theme />
            <details className="pop">
              <summary aria-label={t("profile")}>
                <UserRound />
              </summary>
              <div className="card stack">
                <Link to="/app/profile">{t("profile")}</Link>
                <button onClick={exit}>{t("logout")}</button>
              </div>
            </details>
          </div>
        </header>
        <main className="work stack">
          <Outlet context={user} />
        </main>
      </div>
      <div className="bottom">{[0, 2, 1, 3, 4].map(link)}</div>
    </div>
  );
}
