import { defineConfig } from "@playwright/test";
export default defineConfig({
  testDir: "tests",
  workers: 1,
  timeout: 45000,
  use: {
    baseURL: "http://127.0.0.1:4198",
    channel: process.env.PW_CHANNEL || undefined,
  },
  webServer: {
    reuseExistingServer: true,
    command:
      "npm run preview -- --host 127.0.0.1 --port 4198 --strictPort --bypass-lock",
    url: "http://127.0.0.1:4198",
  },
});
