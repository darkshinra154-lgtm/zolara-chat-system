import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import {
  PersonIcon,
  LockClosedIcon,
  EyeOpenIcon,
  EyeNoneIcon,
} from "@radix-ui/react-icons";
import { useAuth } from "../hooks/useAuth";
import { useI18n } from "../contexts/I18nContext";

interface LoginFormData {
  email: string;
  password: string;
  rememberMe: boolean;
}

const Login = () => {
  const navigate = useNavigate();
  const { login, isAuthenticated, error: authError, clearError } = useAuth();
  const { t, toggleLanguage } = useI18n();
  const [formData, setFormData] = useState<LoginFormData>({
    email: "",
    password: "",
    rememberMe: false,
  });
  const [showPassword, setShowPassword] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [errors, setErrors] = useState<{
    email?: string;
    password?: string;
    general?: string;
  }>({});

  // Redirect if already authenticated (only on mount or when actually authenticated)
  useEffect(() => {
    if (isAuthenticated) {
      navigate("/dashboard", { replace: true });
    }
  }, [isAuthenticated, navigate]);

  // Check for URL error parameters
  useEffect(() => {
    const urlParams = new URLSearchParams(window.location.search);
    const errorParam = urlParams.get("error");

    if (errorParam === "admin-required") {
      setErrors((prev) => ({
        ...prev,
        general:
          "Admin access required. This account does not have administrative privileges.",
      }));
      // Clean URL
      window.history.replaceState({}, "", window.location.pathname);
    }
  }, []);

  // Update errors when authError changes
  useEffect(() => {
    if (authError) {
      setErrors((prev) => ({ ...prev, general: authError }));
      setIsLoading(false); // Ensure loading is stopped when there's an auth error
    }
  }, [authError]);

  const handleInputChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const { name, value, type, checked } = e.target;
    setFormData((prev) => ({
      ...prev,
      [name]: type === "checkbox" ? checked : value,
    }));

    // Clear field-specific errors
    if (errors[name as keyof typeof errors]) {
      setErrors((prev) => ({ ...prev, [name]: undefined }));
    }

    // Clear general errors when user starts typing
    if (errors.general) {
      setErrors((prev) => ({ ...prev, general: undefined }));
    }

    // Clear auth context errors
    if (authError) {
      clearError();
    }
  };

  const validateForm = (): boolean => {
    const newErrors: { email?: string; password?: string } = {};

    if (!formData.email) {
      newErrors.email = "Email is required";
    } else if (!/\S+@\S+\.\S+/.test(formData.email)) {
      newErrors.email = "Please enter a valid email address";
    }

    if (!formData.password) {
      newErrors.password = "Password is required";
    } else if (formData.password.length < 6) {
      newErrors.password = "Password must be at least 6 characters";
    }

    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    e.stopPropagation(); // Prevent any form submission behavior

    if (!validateForm()) {
      return;
    }

    setIsLoading(true);
    setErrors((prev) => ({
      ...prev,
      email: undefined,
      password: undefined,
      general: undefined,
    }));
    clearError();

    try {
      const success = await login({
        email: formData.email,
        password: formData.password,
        deviceType: "WEB",
        deviceName: "Digital Chat Admin Dashboard",
      });

      setIsLoading(false);

      if (success) {
        // Navigation will be handled by the useEffect when isAuthenticated becomes true
        return;
      }
      // If login failed, error will be set in AuthContext and displayed via useEffect
    } catch {
      setIsLoading(false);
      setErrors((prev) => ({
        ...prev,
        general: "An unexpected error occurred. Please try again.",
      }));
    }
  };

  return (
    <div className="min-h-screen bg-white/80 backdrop-blur-md shadow-lg border-b border-purple-100 flex items-center justify-center py-12 px-4 sm:px-6 lg:px-8 relative">
      <button
        type="button"
        onClick={toggleLanguage}
        className="absolute top-5 end-5 px-4 py-2 rounded-xl border border-purple-200 bg-purple-50 text-purple-700 text-sm font-semibold hover:bg-purple-100 transition-colors cursor-pointer"
      >
        {t.languageSwitch}
      </button>
      <div className="max-w-md w-full space-y-8">
        {/* Header */}
        <div className="text-center">
          <div className="flex justify-center">
            <div className="bg-linear-to-br from-purple-500 to-purple-700 p-4 rounded-2xl shadow-lg ring-4 ring-purple-200 ring-opacity-50">
              <img src="/logo.svg" alt="Digital Chat Logo" className="h-10 w-10" />
            </div>
          </div>
          <h1 className="mt-8 text-4xl font-extrabold text-gray-900 tracking-tight">
            {t.loginWelcomePrefix} <span className="text-purple-600">{t.brandName}</span>
          </h1>
          <p className="mt-3 text-base text-gray-600 font-medium">
            {t.loginSubtitle}
          </p>
        </div>

        {/* Login Form */}
        <div className="bg-white rounded-2xl shadow-2xl border border-purple-100 p-10 backdrop-blur-sm">
          <form className="space-y-6" onSubmit={handleSubmit} noValidate>
            {/* General Error */}
            {errors.general && (
              <div className="bg-red-50 border-2 border-red-200 rounded-xl p-4 shadow-sm">
                <div className="flex items-start">
                  <div className="h-3 w-3 bg-red-500 rounded-full mr-3 mt-0.5 shrink-0"></div>
                  <div>
                    <p className="text-sm font-semibold text-red-700 mb-1">
                      {errors.general.includes("Admin access required")
                        ? "Access Denied"
                        : "Login Failed"}
                    </p>
                    <p className="text-xs text-red-600">{errors.general}</p>
                    {errors.general.includes("Admin access required") && (
                      <p className="text-xs text-red-500 mt-2 font-medium">
                        Only administrators can access this dashboard. Please
                        contact your system administrator if you believe this is
                        an error.
                      </p>
                    )}
                  </div>
                </div>
              </div>
            )}

            {/* Email Field */}
            <div>
              <label
                htmlFor="email"
                className="block text-sm font-semibold text-gray-800 mb-3"
              >
                {t.emailLabel}
              </label>
              <div className="relative">
                <PersonIcon className="absolute start-4 top-1/2 transform -translate-y-1/2 h-5 w-5 text-purple-400" />
                <input
                  id="email"
                  name="email"
                  type="email"
                  autoComplete="email"
                  value={formData.email}
                  onChange={handleInputChange}
                  className={`block w-full ps-12 pe-4 py-2 border-2 rounded-xl outline-0 focus:ring-2 focus:ring-purple-200 focus:border-purple-500 transition-all duration-200 text-gray-900 placeholder-gray-400 font-medium ${
                    errors.email
                      ? "border-red-300 bg-red-50 focus:ring-red-200"
                      : "border-gray-200 bg-white hover:border-purple-300"
                  }`}
                  placeholder={t.emailPlaceholder}
                />
              </div>
              {errors.email && (
                <p className="mt-2 text-sm text-red-600 font-medium">
                  {errors.email}
                </p>
              )}
            </div>

            {/* Password Field */}
            <div>
              <label
                htmlFor="password"
                className="block text-sm font-semibold text-gray-800 mb-3"
              >
                {t.passwordLabel}
              </label>
              <div className="relative">
                <LockClosedIcon className="absolute start-4 top-1/2 transform -translate-y-1/2 h-5 w-5 text-purple-400" />
                <input
                  id="password"
                  name="password"
                  type={showPassword ? "text" : "password"}
                  autoComplete="current-password"
                  value={formData.password}
                  onChange={handleInputChange}
                  className={`block w-full ps-12 pe-14 py-2 border-2 rounded-xl outline-0 focus:ring-4 focus:ring-purple-200 focus:border-purple-500 transition-all duration-200 text-gray-900 placeholder-gray-400 font-medium ${
                    errors.password
                      ? "border-red-300 bg-red-50 focus:ring-red-200"
                      : "border-gray-200 bg-white hover:border-purple-300"
                  }`}
                  placeholder={t.passwordPlaceholder}
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute right-4 top-1/2 transform -translate-y-1/2 text-purple-400 hover:text-purple-600 transition-colors p-1 rounded-md hover:bg-purple-50 cursor-pointer"
                >
                  {showPassword ? (
                    <EyeNoneIcon className="h-5 w-5" />
                  ) : (
                    <EyeOpenIcon className="h-5 w-5" />
                  )}
                </button>
              </div>
              {errors.password && (
                <p className="mt-2 text-sm text-red-600 font-medium">
                  {errors.password}
                </p>
              )}
            </div>

            {/* Remember Me & Forgot Password */}
            <div className="flex items-center justify-between">
              <div className="flex items-center">
                <input
                  id="remember-me"
                  name="rememberMe"
                  type="checkbox"
                  checked={formData.rememberMe}
                  onChange={handleInputChange}
                  className="h-4 w-4 text-purple-600 focus:ring-purple-500 border-2 border-gray-300 rounded bg-white"
                />
                <label
                  htmlFor="remember-me"
                  className="ms-2 block text-sm font-medium text-gray-700"
                >
                  {t.rememberMe}
                </label>
              </div>
              <button
                type="button"
                className="text-sm text-purple-600 hover:text-purple-700 font-semibold hover:underline transition-all duration-200"
                onClick={() =>
                  alert("Forgot password functionality not implemented")
                }
              >
                {t.forgotPassword}
              </button>
            </div>

            {/* Submit Button */}
            <button
              type="submit"
              disabled={isLoading}
              className={`w-full flex justify-center py-3 px-6 border border-transparent rounded-xl shadow-lg text-base font-semibold text-white transition-all duration-200 transform ${
                isLoading
                  ? "bg-gray-400 cursor-not-allowed"
                  : "bg-linear-to-r from-purple-600 to-purple-700 hover:from-purple-700 hover:to-purple-800 focus:ring-4 focus:ring-purple-200 hover:shadow-xl hover:-translate-y-0.5"
              }`}
            >
              {isLoading ? (
                <div className="flex items-center">
                  <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-white me-2"></div>
                  {t.signingIn}
                </div>
              ) : (
                t.signIn
              )}
            </button>

            <button
              type="button"
              disabled={isLoading}
              onClick={() => login({ password: "" })}
              className="w-full flex justify-center items-center py-3 px-6 border-2 border-purple-200 rounded-xl text-sm font-semibold text-purple-700 bg-purple-50 hover:bg-purple-100 transition-colors cursor-pointer disabled:opacity-50"
            >
              Continue with Google (Firebase)
            </button>
          </form>

          {/* Footer */}
          <div className="mt-4 text-center">
            <div className="flex items-center justify-center gap-2 text-xs text-gray-500">
              <div className="h-px bg-linear-to-r from-transparent via-gray-300 to-transparent flex-1"></div>
              <span className="font-medium">
                {t.copyright}
              </span>
              <div className="h-px bg-linear-to-r from-transparent via-gray-300 to-transparent flex-1"></div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default Login;
