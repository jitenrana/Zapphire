import { createContext, useContext, useEffect, useMemo, useState } from "react";
import { apiFetch } from "../lib/api";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem("zaphire_token"));
  const [session, setSession] = useState(() => {
    const raw = localStorage.getItem("zaphire_session");
    return raw ? JSON.parse(raw) : null;
  });
  const [profile, setProfile] = useState(null);

  useEffect(() => {
    if (!token) {
      setProfile(null);
      return;
    }

    apiFetch("/api/users/me", { token })
      .then((data) => setProfile(data))
      .catch(() => {
        logout();
      });
  }, [token]);

  function persist(nextToken, nextSession) {
    setToken(nextToken);
    setSession(nextSession);
    localStorage.setItem("zaphire_token", nextToken);
    localStorage.setItem("zaphire_session", JSON.stringify(nextSession));
  }

  function login(authResponse) {
    const nextSession = {
      email: authResponse.email,
      role: authResponse.role,
      name: authResponse.name,
      companyName: authResponse.companyName,
    };
    persist(authResponse.token, nextSession);
  }

  function logout() {
    setToken(null);
    setSession(null);
    setProfile(null);
    localStorage.removeItem("zaphire_token");
    localStorage.removeItem("zaphire_session");
  }

  async function refreshProfile() {
    if (!token) return null;
    const data = await apiFetch("/api/users/me", { token });
    setProfile(data);
    return data;
  }

  const value = useMemo(
    () => ({
      token,
      session,
      profile,
      login,
      logout,
      refreshProfile,
      isAuthenticated: Boolean(token),
    }),
    [token, session, profile]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const value = useContext(AuthContext);
  if (!value) {
    throw new Error("useAuth must be used inside AuthProvider");
  }
  return value;
}
