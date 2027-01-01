import { Navigate, useLocation } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { useUI } from "../store";
import { me } from "../services/authService";
import { Load, Problem } from "../components/common";
import Layout from "../components/layout/Layout";
import { useTranslation } from "react-i18next";
import { useEffect } from "react";
export default function ProtectedRoute({ callback = false }) {
  const { i18n } = useTranslation(),
    loc = useLocation();
  const q = useQuery({
    queryKey: ["me"],
    queryFn: me,
    staleTime: callback ? 0 : Infinity,
  });
  useEffect(() => {
    if (q.data && (callback || !useUI.getState().initialized)) {
      useUI.setState({ initialized: true });
      i18n.changeLanguage(q.data.preferredLanguage);
    }
  }, [q.data]);
  if (callback && loc.search.includes("error"))
    return <Navigate replace to="/login?error" />;
  if (q.isPending || (callback && q.isFetching)) return <Load />;
  if (q.error) return <Problem error={q.error} retry={q.refetch} />;
  if (!q.data)
    return (
      <Navigate
        replace
        to={loc.pathname.endsWith("/new") ? "/login?next=upload" : "/login"}
      />
    );
  if (q.data.status !== "ACTIVE" && !loc.pathname.includes("deletions/"))
    return <Navigate replace to="/forbidden" />;
  return callback ? <Navigate replace to="/app" /> : <Layout user={q.data} />;
}
