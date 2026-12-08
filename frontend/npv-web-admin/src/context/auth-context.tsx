import * as React from "react";
import { Button, Dialog, DialogActions, DialogContent, DialogTitle } from "@mui/material";
import { endSession, ensureSession, lastActivity, readSession, recordActivity, remainingSession, saveSession, sessionEvent } from "../services/session";

interface AuthContextType {
  isLoggedIn: boolean; setToken: (jwtToken: string) => void; logout: () => void;
  userEmail?: string; isLoading: boolean; roles: string[];
}
const AuthContext = React.createContext<AuthContextType | undefined>(undefined);
// eslint-disable-next-line react-refresh/only-export-components
export const useAuth = (): AuthContextType => {
  const context = React.useContext(AuthContext);
  if (!context) throw new Error("useAuth must be used within an AuthProvider");
  return context;
};
export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [session, setSession] = React.useState(readSession);
  const [isLoading, setLoading] = React.useState(true);
  const [remaining, setRemaining] = React.useState(Infinity);
  const [renewing, setRenewing] = React.useState(false);
  const [renewError, setRenewError] = React.useState("");
  const warning = !!session && remaining > 0 && remaining <= 60000;
  const absoluteWarning = !!session && (session.claims.sxp || session.claims.exp * 1000) - Date.now() <= 60000;

  React.useEffect(() => {
    let alive = true, lastAttempt = 0;
    const sync = () => { if (alive) setSession(readSession()); };
    const tick = () => {
      const current = readSession();
      if (!current) { sync(); setRemaining(Infinity); return; }
      const left = remainingSession(current.claims);
      setRemaining(left);
      if (left <= 0) { endSession(); return; }
      sync();
      // Background polling is not user activity.
      const active = current.claims.rmb || Date.now() - lastActivity(current.claims) < 60000;
      if (active && left > 60000 && Date.now() - lastAttempt >= 30000 &&
          (Date.now() - current.claims.iat * 1000 >= 60000 || current.claims.exp * 1000 - Date.now() < 60000)) {
        lastAttempt = Date.now();
        void ensureSession(true).catch(() => { /* Retry while the session remains valid. */ });
      }
    };
    const activity = () => {
      const current = readSession();
      if (!current || remainingSession(current.claims) <= 60000) return;
      recordActivity(); tick();
    };
    window.addEventListener(sessionEvent, sync);
    window.addEventListener("storage", sync);
    const events = ["pointerdown", "keydown", "scroll", "touchstart"] as const;
    events.forEach(name => window.addEventListener(name, activity, { passive: true }));
    void ensureSession().catch(() => {}).finally(() => { if (alive) { sync(); setLoading(false); tick(); } });
    const timer = window.setInterval(tick, 1000);
    return () => {
      alive = false; clearInterval(timer);
      window.removeEventListener(sessionEvent, sync);
      window.removeEventListener("storage", sync);
      events.forEach(name => window.removeEventListener(name, activity));
    };
  }, []);
  const stay = async () => {
    setRenewing(true); setRenewError("");
    try { await ensureSession(true); recordActivity(); setRemaining(Infinity); }
    catch { setRenewError("Unable to extend your session. Check your connection and try again."); }
    finally { setRenewing(false); }
  };
  const roles = Array.isArray(session?.claims.roles)
    ? session.claims.roles.filter((role): role is string => typeof role === "string").map(role => role.replace(/^ROLE_/, "")) : [];
  return <AuthContext.Provider value={{
    isLoggedIn: !!session, setToken: token => saveSession(token, true),
    logout: endSession, userEmail: session?.claims.sub, roles, isLoading
  }}>
    {children}
    <Dialog open={warning} aria-labelledby="session-timeout-title" maxWidth="xs" fullWidth>
      <DialogTitle id="session-timeout-title">Your session is about to end</DialogTitle>
      <DialogContent>
        <p>{absoluteWarning ? "For your security, please sign in again when this session ends." : "You have been inactive. Stay signed in to continue working."}</p>
        <p role="timer">Signing out in {Math.max(0, Math.ceil(remaining / 1000))} seconds.</p>
        {renewError && <p role="alert">{renewError}</p>}
      </DialogContent>
      <DialogActions>
        <Button onClick={endSession}>Sign out now</Button>
        {!absoluteWarning && <Button variant="contained" onClick={() => void stay()} disabled={renewing}>{renewing ? "Extending session…" : "Stay signed in"}</Button>}
      </DialogActions>
    </Dialog>
  </AuthContext.Provider>;
};
