import axios from "axios";
import Cookies from "js-cookie";
import { jwtDecode } from "jwt-decode";

export interface SessionClaims {
  sub: string; exp: number; iat: number;
  sid?: string; sxp?: number; idl?: number; rmb?: boolean; roles?: string[];
}
const cookie = "access_token";
const activityKey = "npv-session-activity";
export const sessionEvent = "npv-session-change";
let pending: Promise<string | undefined> | undefined;
let generation = 0;
const announce = () => window.dispatchEvent(new Event(sessionEvent));

export function readSession(): { token: string; claims: SessionClaims } | undefined {
  const token = Cookies.get(cookie);
  if (!token) return;
  try {
    const claims = jwtDecode<SessionClaims>(token);
    if (!claims.sub || !Number.isFinite(claims.exp) || !Number.isFinite(claims.iat)) throw new Error("Invalid session");
    return { token, claims };
  } catch { endSession(); }
}
export function lastActivity(claims: SessionClaims): number {
  try {
    const value = JSON.parse(localStorage.getItem(activityKey) || "null");
    if (value?.sid === claims.sid && Number.isFinite(value?.at)) return value.at;
  } catch { /* Use signed issue time if storage is unavailable. */ }
  return claims.iat * 1000;
}
export function remainingSession(claims: SessionClaims): number {
  const absolute = claims.sxp || claims.exp * 1000;
  const idle = claims.idl && claims.idl > 0
    ? Math.min(lastActivity(claims), claims.iat * 1000) + claims.idl : Infinity;
  return Math.min(absolute, idle) - Date.now();
}
export function recordActivity(): void {
  const session = readSession();
  if (!session || remainingSession(session.claims) <= 0) return;
  try { localStorage.setItem(activityKey, JSON.stringify({ sid: session.claims.sid, at: Date.now() })); }
  catch { /* The session remains bounded without browser storage. */ }
}
export function saveSession(token: string, login = false): void {
  const claims = jwtDecode<SessionClaims>(token);
  if (!claims.sub || !Number.isFinite(claims.exp) || !Number.isFinite(claims.iat)) throw new Error("Invalid session");
  Cookies.set(cookie, token, {
    sameSite: "strict", secure: location.protocol === "https:", path: "/",
    ...(claims.rmb && claims.sxp ? { expires: new Date(claims.sxp) } : {})
  });
  if (login) { generation++; recordActivity(); }
  announce();
}
export function endSession(): void {
  generation++;
  Cookies.remove(cookie, { path: "/" });
  try { localStorage.removeItem(activityKey); localStorage.removeItem("Us_d"); } catch { /* Best effort. */ }
  announce();
}
// Do not attach an expired Authorization header to the renewal request.
export async function ensureSession(force = false): Promise<string | undefined> {
  const session = readSession();
  if (!session) return;
  if (remainingSession(session.claims) <= 0) { endSession(); return; }
  if (!force && session.claims.exp * 1000 - Date.now() > 60000) return session.token;
  if (!session.claims.sid) {
    if (session.claims.exp * 1000 <= Date.now()) { endSession(); return; }
    return session.token;
  }
  if (pending) return pending;
  const revision = generation, original = session.token;
  pending = (async () => {
    try {
      const base = (import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/").replace(/\/$/, "");
      const response = await axios.post(base + "/user/session/refresh", { token: original }, { timeout: 15000 });
      // A late response must never resurrect a signed-out or replaced session.
      if (revision !== generation || Cookies.get(cookie) !== original) return Cookies.get(cookie);
      const token: string = response.data.jwt.token;
      saveSession(token);
      return token;
    } catch (error) {
      if (revision === generation && Cookies.get(cookie) === original &&
          axios.isAxiosError(error) && [400, 401, 403].includes(error.response?.status ?? 0)) endSession();
      throw error;
    } finally { pending = undefined; }
  })();
  return pending;
}
