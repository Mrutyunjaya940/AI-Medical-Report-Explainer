import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { RouterProvider } from "react-router-dom";
import { Toaster } from "sonner";
import { useEffect } from "react";
import { MotionConfig } from "motion/react";
import { router } from "./routes/AppRoutes";
import { useUI } from "./store";
const qc = new QueryClient({
  defaultOptions: { queries: { retry: false, refetchOnWindowFocus: false } },
});
export default function App() {
  const { size, theme } = useUI();
  useEffect(() => {
    const media = matchMedia("(prefers-color-scheme: dark)");
    function apply() {
      document.documentElement.classList.toggle(
        "dark",
        theme === "dark" || (theme === "system" && media.matches),
      );
      document.documentElement.style.fontSize = size + "%";
    }
    apply();
    media.addEventListener("change", apply);
    return () => media.removeEventListener("change", apply);
  }, [theme, size]);
  useEffect(() => {
    function expire() {
      qc.clear();
      useUI.setState({ consented: false, initialized: false });
      router.navigate("/login?expired", { replace: true });
    }
    window.addEventListener("expired", expire);
    return () => window.removeEventListener("expired", expire);
  }, []);
  return (
    <MotionConfig reducedMotion="user">
      <QueryClientProvider client={qc}>
        <RouterProvider router={router} />
        <Toaster richColors />
      </QueryClientProvider>
    </MotionConfig>
  );
}
