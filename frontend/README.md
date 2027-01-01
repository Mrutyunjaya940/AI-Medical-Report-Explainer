# MediExplain

Standalone React, TypeScript and Vite frontend for the MediExplain Spring Boot application. Use Node 24 and npm. Open this folder in VS Code.

```sh
npm install
npm run dev
```

Open http://localhost:5173 and choose **Sign in → Enter demo account**. Try the pending CBC in My reports or select Upload Report. Use a synthetic PDF or image. Check each observation, edit values as text, mark each row reviewed and confirm. Switch languages to view the corresponding sample. Summary printing uses the browser print dialog in demo mode.

Demo documents, corrections, login and notes are temporary. Reloading resets the demo. Results are predefined and unrelated to files. The error and loading scenarios in Settings reset the demo and affect the next upload. The empty scenario clears sample history. Demo feedback does not leave the browser.

## Real mode

Copy .env.example to .env.local and set VITE_API_MODE=real. Restart Vite. Use localhost consistently for both ports. Configure Google OAuth, session cookies and the frontend redirect in Spring Boot. See [API contract](API_CONTRACT.md). Never put secrets in VITE variables. Use an HTTPS reverse proxy with SPA fallback in deployment. Do not cache authenticated responses.

## Checks

```sh
npm run build
npm test
npx playwright install chromium
npm run e2e
```

To use installed Edge instead of downloading Chromium, set $env:PW_CHANNEL='msedge' in PowerShell before npm run e2e. Browser tests serve dist on loopback port 4198. Build in mock mode first. The suite checks all four target widths with a synthetic PNG, including correction, deletion and logout. It does not test live OAuth, OCR, Ollama, clinical content or backend exports.

## Before patient use

Have bilingual reviewers check Hindi and Odia, including status labels and fallback messages. Raw laboratory labels, units and backend warning codes remain unchanged. The brief privacy and terms pages are draft product notices. Replace them with reviewed organizational policies. Confirm retention, user rights and consent text with the service owner. Perform clinical, accessibility and security reviews before using patient data.

## Structure

Pages share layout, dialog and button components. Account.tsx groups profile, settings, consent and deletion. ExplanationPage.tsx shares validation across explanation, source, question and export routes. API calls live in services. src/types/index.ts is checked in. generate.cjs is an optional maintainer utility for the adjacent Java checkout only. Standalone installs do not run it.

## Connecting the redesigned frontend

Run npm run dev:real to force the Spring Boot adapter. Start Spring Boot on localhost port 8080 first and keep Vite on localhost port 5173 for the configured OAuth redirect. Stop any existing development server first. The default npm run dev uses mock mode unless overridden by your environment. The landing page sample always uses synthetic values. The images in public are generated illustrations and do not depict clinic personnel.
