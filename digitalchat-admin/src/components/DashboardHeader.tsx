import React from "react";
import { ExitIcon, PersonIcon } from "@radix-ui/react-icons";
import { Button } from "./ui/Button";
import type { DashboardSection } from "./DashboardSidebar";
import type { User } from "../contexts/AuthContext.types";
import { useI18n } from "../contexts/I18nContext";

interface DashboardHeaderProps {
  activeSection: DashboardSection;
  user: User | null;
  onLogout: () => void;
  isSidebarOpen: boolean;
}

export const DashboardHeader: React.FC<DashboardHeaderProps> = ({
  activeSection,
  user,
  onLogout,
  isSidebarOpen,
}) => {
  const { t, toggleLanguage } = useI18n();
  const displayName = user?.fullName || user?.name || "Admin";
  const avatarUrl = user?.profilePictureUrl;

  const sectionTitle =
    activeSection === "overview"
      ? t.overviewTitle
      : activeSection === "analytics"
        ? t.analyticsTitle
        : activeSection === "user-statistics"
          ? t.userStatsTitle
          : t.userManagementTitle;

  return (
    <nav
      className={`bg-white/80 backdrop-blur-md shadow-lg border-b border-purple-100 fixed top-0 end-0 z-20 transition-all duration-300 ease-in-out ${
        isSidebarOpen ? "start-64" : "start-16"
      }`}
    >
      <div className="mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex justify-between h-16">
          <div className="flex items-center">
            <div className="flex items-center gap-3">
              <div className="w-1 h-8 bg-primary rounded-full"></div>
              <h1 className="text-2xl font-bold text-primary">
                {sectionTitle}
              </h1>
            </div>
          </div>
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={toggleLanguage}
              className="px-3 py-1.5 rounded-lg border border-purple-200 bg-purple-50 text-purple-700 text-xs font-semibold hover:bg-purple-100 transition-colors cursor-pointer"
            >
              {t.languageSwitch}
            </button>
            <div className="flex items-center gap-3 px-4 py-2 bg-purple-50 rounded-lg border border-purple-200">
              <div className="flex items-center gap-2">
                {avatarUrl ? (
                  <img
                    src={avatarUrl}
                    alt={displayName}
                    className="w-8 h-8 rounded-full object-cover border-2 border-purple-300"
                  />
                ) : (
                  <div className="w-8 h-8 rounded-full bg-purple-100 flex items-center justify-center border-2 border-purple-300">
                    <PersonIcon className="w-5 h-5 text-primary" />
                  </div>
                )}
                <div className="flex flex-col">
                  <span className="text-xs text-gray-500 font-medium">
                    {t.welcomeBack}
                  </span>
                  <span className="text-sm text-purple-600 font-semibold">
                    {displayName}
                  </span>
                </div>
              </div>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={onLogout}
              className="text-red-500 border-2 border-red-200 hover:text-white hover:bg-red-500 hover:border-red-500 transition-all duration-200"
              title={t.logout}
            >
              <ExitIcon className="h-4 w-4 me-1" />
              {t.logout}
            </Button>
          </div>
        </div>
      </div>
    </nav>
  );
};
