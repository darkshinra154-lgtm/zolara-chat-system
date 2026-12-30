import { useState, useEffect, useCallback } from "react";
import type { ReactNode } from "react";
import {
  onAuthStateChanged,
  signInWithEmailAndPassword,
  signInWithPopup,
  signOut,
} from "firebase/auth";
import { AxiosError } from "axios";
import { apiService } from "../services/api";
import { firebaseAuth, googleProvider, isFirebaseConfigured } from "../lib/firebase";
import { AuthContext } from "./AuthContext.context";
import type {
  User,
  LoginCredentials,
  AuthContextType,
} from "./AuthContext.types";

export const AuthProvider = ({ children }: { children: ReactNode }) => {
  const [user, setUser] = useState<User | null>(null);
  const [isAuthenticated, setIsAuthenticated] = useState(false);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isFirebaseConfigured) {
      setIsLoading(false);
      return;
    }

    const unsubscribe = onAuthStateChanged(firebaseAuth, async (fbUser) => {
      if (!fbUser) {
        setUser(null);
        setIsAuthenticated(false);
        setIsLoading(false);
        return;
      }

      try {
        await apiService.syncSession();
        const adminRes = await apiService.verifyAdmin();
        const adminData = adminRes.data;
        if (!adminData?.isAdmin) {
          throw new Error("Admin access required");
        }
        setUser({
          id: adminData.userId,
          userId: adminData.userId,
          email: adminData.email ?? fbUser.email ?? "",
          name: adminData.fullName ?? fbUser.displayName ?? "Admin",
          role: "ADMIN",
          avatar: adminData.profilePictureUrl ?? fbUser.photoURL ?? undefined,
          isAdmin: true,
        } as User);
        setIsAuthenticated(true);
        setError(null);
      } catch (err) {
        const axiosError = err as AxiosError<{ message?: string }>;
        setError(
          axiosError.response?.data?.message ||
            "Admin access required. This account does not have administrative privileges."
        );
        await signOut(firebaseAuth).catch(() => undefined);
        setUser(null);
        setIsAuthenticated(false);
      } finally {
        setIsLoading(false);
      }
    });

    return () => unsubscribe();
  }, []);

  const login = async (credentials: LoginCredentials) => {
    setIsLoading(true);
    setError(null);
    if (!isFirebaseConfigured) {
      setError("Firebase Web configuration is missing in .env.");
      setIsLoading(false);
      return false;
    }
    try {
      if (credentials.email && credentials.password) {
        await signInWithEmailAndPassword(
          firebaseAuth,
          credentials.email,
          credentials.password
        );
      } else {
        await signInWithPopup(firebaseAuth, googleProvider);
      }
      return true;
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : "Login failed. Please verify your Firebase credentials."
      );
      setIsLoading(false);
      return false;
    }
  };

  const logout = async () => {
    try {
      await apiService.logout().catch(() => undefined);
    } finally {
      await signOut(firebaseAuth).catch(() => undefined);
      setUser(null);
      setIsAuthenticated(false);
      setError(null);
    }
  };

  const clearError = () => setError(null);

  const fetchUserProfile = useCallback(
    async (userId?: string) => {
      const targetUserId = userId || user?.id || user?.userId;
      if (!targetUserId) return null;
      try {
        const response = await apiService.getUserBasicInfo(targetUserId);
        setUser((prev) =>
          prev ? ({ ...prev, ...response.data, id: prev.id } as User) : null
        );
        return response.data;
      } catch {
        return null;
      }
    },
    [user]
  );

  const value: AuthContextType = {
    user,
    isAuthenticated,
    isLoading,
    login,
    logout,
    error,
    clearError,
    fetchUserProfile,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};
