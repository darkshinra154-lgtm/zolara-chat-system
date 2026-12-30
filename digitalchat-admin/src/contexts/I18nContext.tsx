import React, { createContext, useContext, useEffect, useState } from "react";

export type AdminLanguage = "en" | "ar";

interface I18nStrings {
  brandName: string;
  adminTitle: string;
  loginWelcomePrefix: string;
  loginSubtitle: string;
  emailLabel: string;
  emailPlaceholder: string;
  passwordLabel: string;
  passwordPlaceholder: string;
  rememberMe: string;
  forgotPassword: string;
  signIn: string;
  signingIn: string;
  copyright: string;
  overviewTitle: string;
  analyticsTitle: string;
  userStatsTitle: string;
  userManagementTitle: string;
  overviewDesc: string;
  analyticsDesc: string;
  userStatsDesc: string;
  userManagementDesc: string;
  dashboard: string;
  sections: string;
  quickInfo: string;
  welcomeBack: string;
  logout: string;
  languageSwitch: string;
}

const TRANSLATIONS: Record<AdminLanguage, I18nStrings> = {
  en: {
    brandName: "Digital Chat",
    adminTitle: "Digital Chat Admin",
    loginWelcomePrefix: "Welcome to",
    loginSubtitle: "Sign in to access your admin dashboard",
    emailLabel: "Email Address",
    emailPlaceholder: "Enter your email address",
    passwordLabel: "Password",
    passwordPlaceholder: "Enter your password",
    rememberMe: "Remember me for 30 days",
    forgotPassword: "Forgot password?",
    signIn: "Sign in",
    signingIn: "Signing in...",
    copyright: "© 2026 Digital Chat Admin. All rights reserved.",
    overviewTitle: "Overview",
    analyticsTitle: "Analytics",
    userStatsTitle: "User Statistics",
    userManagementTitle: "User Management",
    overviewDesc: "User stats and metrics",
    analyticsDesc: "Charts and trends",
    userStatsDesc: "User rankings and detailed stats",
    userManagementDesc: "Search users and manage blocks",
    dashboard: "Dashboard",
    sections: "Sections",
    quickInfo: "Quick Info",
    welcomeBack: "Welcome back",
    logout: "Logout",
    languageSwitch: "العربية",
  },
  ar: {
    brandName: "Digital Chat",
    adminTitle: "لوحة إدارة Digital Chat",
    loginWelcomePrefix: "مرحباً بك في",
    loginSubtitle: "سجّل الدخول للوصول إلى لوحة الإدارة",
    emailLabel: "البريد الإلكتروني",
    emailPlaceholder: "أدخل بريدك الإلكتروني",
    passwordLabel: "كلمة المرور",
    passwordPlaceholder: "أدخل كلمة المرور",
    rememberMe: "تذكرني لمدة 30 يوماً",
    forgotPassword: "نسيت كلمة المرور؟",
    signIn: "تسجيل الدخول",
    signingIn: "جارٍ تسجيل الدخول...",
    copyright: "© 2026 لوحة إدارة Digital Chat. جميع الحقوق محفوظة.",
    overviewTitle: "نظرة عامة",
    analyticsTitle: "التحليلات",
    userStatsTitle: "إحصائيات المستخدمين",
    userManagementTitle: "إدارة المستخدمين",
    overviewDesc: "إحصائيات ومؤشرات النظام",
    analyticsDesc: "الرسوم البيانية والاتجاهات",
    userStatsDesc: "تصنيفات وإحصائيات تفصيلية",
    userManagementDesc: "البحث عن المستخدمين وإدارة الحظر",
    dashboard: "لوحة التحكم",
    sections: "الأقسام",
    quickInfo: "معلومات سريعة",
    welcomeBack: "أهلاً بعودتك",
    logout: "تسجيل الخروج",
    languageSwitch: "English",
  },
};

interface I18nContextValue {
  language: AdminLanguage;
  dir: "ltr" | "rtl";
  t: I18nStrings;
  toggleLanguage: () => void;
}

const I18nContext = createContext<I18nContextValue | undefined>(undefined);

function detectInitialLanguage(): AdminLanguage {
  try {
    const saved = localStorage.getItem("digitalchat_admin_lang");
    if (saved === "ar" || saved === "en") return saved;
  } catch {
    // ignore storage errors
  }
  return navigator.language?.toLowerCase().startsWith("ar") ? "ar" : "en";
}

export const I18nProvider: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => {
  const [language, setLanguage] = useState<AdminLanguage>(detectInitialLanguage);
  const dir = language === "ar" ? "rtl" : "ltr";

  useEffect(() => {
    document.documentElement.lang = language;
    document.documentElement.dir = dir;
    try {
      localStorage.setItem("digitalchat_admin_lang", language);
    } catch {
      // ignore storage errors
    }
  }, [language, dir]);

  const toggleLanguage = () =>
    setLanguage((prev) => (prev === "en" ? "ar" : "en"));

  return (
    <I18nContext.Provider
      value={{ language, dir, t: TRANSLATIONS[language], toggleLanguage }}
    >
      {children}
    </I18nContext.Provider>
  );
};

export function useI18n(): I18nContextValue {
  const ctx = useContext(I18nContext);
  if (!ctx) {
    throw new Error("useI18n must be used within I18nProvider");
  }
  return ctx;
}
