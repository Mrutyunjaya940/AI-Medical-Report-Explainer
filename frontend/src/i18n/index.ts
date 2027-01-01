import i18n from "i18next";
import { initReactI18next } from "react-i18next";
import en from "./locales/en.json";
import hi from "./locales/hi.json";
import or from "./locales/or.json";
i18n
  .use(initReactI18next)
  .init({
    lng: "en",
    fallbackLng: "en",
    resources: {
      en: { translation: en },
      hi: { translation: hi },
      or: { translation: or },
    },
    interpolation: { escapeValue: false },
  });
i18n.on("languageChanged", (l) => (document.documentElement.lang = l));
export default i18n;
