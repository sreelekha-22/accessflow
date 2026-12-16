import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { authApi, getAccessToken, requestApi, setAccessToken } from "./api";

function jsonResponse(status: number, body: unknown): Response {
  return {
    status,
    ok: status >= 200 && status < 300,
    text: async () => JSON.stringify(body)
  } as Response;
}

describe("AccessFlow API client", () => {
  const fetchMock = vi.fn();

  beforeEach(() => {
    localStorage.clear();
    setAccessToken(null);
    fetchMock.mockReset();
    vi.stubGlobal("fetch", fetchMock);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    setAccessToken(null);
  });

  it("sends local login credentials and returns the JWT response", async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, {
      accessToken: "signed.jwt.token",
      tokenType: "Bearer",
      expiresIn: 900
    }));

    const result = await authApi.login("requester", "local-password");

    expect(result.accessToken).toBe("signed.jwt.token");
    const [url, init] = fetchMock.mock.calls[0] as unknown as [string, RequestInit];
    expect(url).toBe("/api/v1/auth/token");
    expect(init.method).toBe("POST");
    expect(JSON.parse(String(init.body))).toEqual({
      username: "requester",
      password: "local-password"
    });
  });

  it("attaches the bearer token to authenticated API calls", async () => {
    setAccessToken("test-access-token");
    fetchMock.mockResolvedValue(jsonResponse(200, []));

    await expect(requestApi.mine()).resolves.toEqual([]);

    const [url, init] = fetchMock.mock.calls[0] as unknown as [string, RequestInit];
    expect(url).toBe("/api/v1/requests");
    expect(new Headers(init.headers).get("Authorization")).toBe("Bearer test-access-token");
  });

  it("sends the approver rejection reason in the API contract", async () => {
    setAccessToken("approver-token");
    fetchMock.mockResolvedValue(jsonResponse(200, { id: "request-1", status: "REJECTED" }));

    await requestApi.reject("request-1", "Insufficient business justification");

    const [, init] = fetchMock.mock.calls[0] as unknown as [string, RequestInit];
    expect(init.method).toBe("POST");
    expect(JSON.parse(String(init.body))).toEqual({
      reason: "Insufficient business justification"
    });
  });

  it("clears an expired token and notifies the application after HTTP 401", async () => {
    setAccessToken("expired-token");
    fetchMock.mockResolvedValue(jsonResponse(401, { detail: "Token expired" }));
    const unauthorized = vi.fn();
    window.addEventListener("accessflow:unauthorized", unauthorized);

    await expect(requestApi.mine()).rejects.toThrow("Token expired");

    expect(getAccessToken()).toBeNull();
    expect(localStorage.getItem("accessflow.accessToken")).toBeNull();
    expect(unauthorized).toHaveBeenCalledOnce();
    window.removeEventListener("accessflow:unauthorized", unauthorized);
  });
});
