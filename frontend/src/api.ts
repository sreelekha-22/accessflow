export type Role = "REQUESTER" | "APPROVER" | "IT_FULFILLER" | "ADMIN";
export type RequestStatus =
  | "PENDING_APPROVAL"
  | "APPROVED"
  | "REJECTED"
  | "CANCELLED"
  | "FULFILLED";

export interface CurrentUser {
  username: string;
  roles: Role[];
}

export interface AccessRequest {
  id: string;
  requesterId: string;
  targetResource: string;
  requestedAccessLevel: string;
  businessJustification: string;
  status: RequestStatus;
  reviewedBy: string | null;
  reviewedAt: string | null;
  rejectionReason: string | null;
  fulfilledBy: string | null;
  fulfilledAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface AuditEvent {
  id: string;
  requestId: string;
  action: string;
  previousStatus: RequestStatus | null;
  newStatus: RequestStatus;
  actorId: string;
  actorRole: Role;
  reason: string | null;
  occurredAt: string;
}

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? "";

let accessToken: string | null = localStorage.getItem("accessflow.accessToken");

export function setAccessToken(token: string | null) {
  accessToken = token;
  if (token) localStorage.setItem("accessflow.accessToken", token);
  else localStorage.removeItem("accessflow.accessToken");
}

export function getAccessToken() {
  return accessToken;
}

async function api<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = new Headers(options.headers);
  if (options.body && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }
  if (accessToken) headers.set("Authorization", `Bearer ${accessToken}`);

  const response = await fetch(`${API_BASE}/api/v1${path}`, {
    ...options,
    headers
  });

  if (response.status === 204) return undefined as T;

  const raw = await response.text();
  let payload: unknown;
  try {
    payload = raw ? JSON.parse(raw) : undefined;
  } catch {
    payload = raw;
  }

  if (!response.ok) {
    const data = payload as { detail?: string; message?: string; title?: string } | string | undefined;
    let message = `Request failed (${response.status})`;
    if (typeof data === "string" && data.trim()) {
      message = data;
    } else if (data && typeof data === "object") {
      message = data.detail ?? data.message ?? data.title ?? message;
    }
    if (response.status === 401) {
      setAccessToken(null);
      window.dispatchEvent(new Event("accessflow:unauthorized"));
    }
    throw new Error(message);
  }

  return payload as T;
}

export const authApi = {
  login: (username: string, password: string) =>
    api<{ accessToken: string; tokenType: string; expiresIn: number }>("/auth/token", {
      method: "POST",
      body: JSON.stringify({ username, password })
    }),
  me: () => api<CurrentUser>("/auth/me")
};

export const requestApi = {
  mine: () => api<AccessRequest[]>("/requests"),
  pending: () => api<AccessRequest[]>("/requests/pending-approval"),
  fulfillment: () => api<AccessRequest[]>("/requests/fulfillment"),
  submit: (input: {
    targetResource: string;
    requestedAccessLevel: string;
    businessJustification: string;
  }) =>
    api<AccessRequest>("/requests", { method: "POST", body: JSON.stringify(input) }),
  approve: (id: string) => api<AccessRequest>(`/requests/${id}/approve`, { method: "POST" }),
  reject: (id: string, reason: string) =>
    api<AccessRequest>(`/requests/${id}/reject`, {
      method: "POST",
      body: JSON.stringify({ reason })
    }),
  cancel: (id: string) => api<AccessRequest>(`/requests/${id}/cancel`, { method: "POST" }),
  fulfill: (id: string) => api<AccessRequest>(`/requests/${id}/fulfill`, { method: "POST" }),
  audit: (id: string) => api<AuditEvent[]>(`/requests/${id}/audit`)
};
