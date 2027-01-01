import { lazy, Suspense } from "react";
import {
  createBrowserRouter,
  Outlet,
  Link,
  ScrollRestoration,
  useLocation,
} from "react-router-dom";
import { useTranslation } from "react-i18next";
import { motion } from "motion/react";
import { Load } from "../components/common";
import LandingPage from "../pages/LandingPage";
import LoginPage from "../pages/LoginPage";
import ProtectedRoute from "./ProtectedRoute";
import Account from "../pages/Account";
import Processing from "../pages/ProcessingPage";
const Dashboard = lazy(() => import("../pages/DashboardPage")),
  Upload = lazy(() => import("../pages/UploadReportPage")),
  Review = lazy(() => import("../pages/ReviewReportPage")),
  Explanation = lazy(() => import("../pages/ExplanationPage")),
  History = lazy(() => import("../pages/ReportHistoryPage"));
function Shell() {
  const loc = useLocation();
  return (
    <>
      <ScrollRestoration />
      <motion.div
        key={loc.pathname}
        initial={{ opacity: 0.8 }}
        animate={{ opacity: 1 }}
        transition={{ duration: 0.15 }}
      >
        <Suspense fallback={<Load />}>
          <Outlet />
        </Suspense>
      </motion.div>
    </>
  );
}
function ErrorPage() {
  const { t } = useTranslation(),
    p = useLocation().pathname;
  return (
    <main className="wrap narrow stack">
      <h2>
        {t(
          p === "/unauthorized"
            ? "expired"
            : p === "/forbidden"
              ? "denied"
              : p === "/500"
                ? "failed"
                : "missing",
        )}
      </h2>
      <Link to="/">{t("home")}</Link>
      <Link to="/login">{t("login")}</Link>
    </main>
  );
}
export const router = createBrowserRouter([
  {
    element: <Shell />,
    errorElement: <ErrorPage />,
    children: [
      ...[
        "/",
        "/about",
        "/features",
        "/how-it-works",
        "/help",
        "/privacy",
        "/terms",
      ].map((path) => ({ path, element: <LandingPage /> })),
      { path: "/login", element: <LoginPage /> },
      { path: "/auth/callback", element: <ProtectedRoute callback /> },
      {
        path: "/app",
        element: <ProtectedRoute />,
        children: [
          { index: true, element: <Dashboard /> },
          ...["profile", "settings", "consent", "deletions/:requestId"].map(
            (path) => ({ path, element: <Account /> }),
          ),
          { path: "reports", element: <History /> },
          { path: "reports/new", element: <Upload /> },
          { path: "reports/:id/processing", element: <Processing /> },
          { path: "reports/:id/review", element: <Review /> },
          ...["explanation", "questions", "sources", "export"].map((k) => ({
            path: "reports/:id/" + k,
            element: <Explanation />,
          })),
        ],
      },
      ...["/unauthorized", "/forbidden", "/404", "/500", "*"].map((path) => ({
        path,
        element: <ErrorPage />,
      })),
    ],
  },
]);
