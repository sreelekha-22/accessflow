import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import axe from "axe-core";
import App from "./App";
import { authApi, requestApi } from "./api";
import type { AccessRequest, CurrentUser } from "./api";

vi.mock("./api", () => ({
  authApi: { login: vi.fn(), me: vi.fn() },
  requestApi: {
    mine: vi.fn(),
    pending: vi.fn(),
    fulfillment: vi.fn(),
    submit: vi.fn(),
    approve: vi.fn(),
    reject: vi.fn(),
    cancel: vi.fn(),
    fulfill: vi.fn(),
    audit: vi.fn()
  },
  getAccessToken: vi.fn(() => null),
  setAccessToken: vi.fn()
}));

const request: AccessRequest = {
  id: "request-1",
  requesterId: "sreelekha",
  targetResource: "Finance Portal",
  requestedAccessLevel: "READ_ONLY",
  businessJustification: "Monthly reconciliation work",
  status: "PENDING_APPROVAL",
  reviewedBy: null,
  reviewedAt: null,
  rejectionReason: null,
  fulfilledBy: null,
  fulfilledAt: null,
  createdAt: "2026-12-18T10:00:00Z",
  updatedAt: "2026-12-18T10:00:00Z"
};

async function signIn(user: CurrentUser) {
  const actor = userEvent.setup();
  vi.mocked(authApi.login).mockResolvedValue({
    accessToken: "test.jwt.token",
    tokenType: "Bearer",
    expiresIn: 900
  });
  vi.mocked(authApi.me).mockResolvedValue(user);
  render(<App />);
  await actor.type(screen.getByLabelText("Password"), "local-password");
  await actor.click(screen.getByRole("button", { name: "Sign in" }));
  await waitFor(() => expect(screen.queryByText("Welcome to AccessFlow")).not.toBeInTheDocument());
  return actor;
}

describe("AccessFlow role-based application", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(requestApi.mine).mockResolvedValue([request]);
    vi.mocked(requestApi.pending).mockResolvedValue([request]);
    vi.mocked(requestApi.fulfillment).mockResolvedValue([]);
    vi.mocked(requestApi.submit).mockResolvedValue({ ...request, id: "request-2" });
    vi.mocked(requestApi.reject).mockResolvedValue({ ...request, status: "REJECTED" });
    vi.mocked(requestApi.approve).mockResolvedValue({ ...request, status: "APPROVED" });
    vi.mocked(requestApi.cancel).mockResolvedValue({ ...request, status: "CANCELLED" });
    vi.mocked(requestApi.fulfill).mockResolvedValue({ ...request, status: "FULFILLED" });
    vi.mocked(requestApi.audit).mockResolvedValue([]);
  });

  it("shows only requester navigation and loads the requester's own requests", async () => {
    await signIn({ username: "sreelekha", roles: ["REQUESTER"] });

    expect(await screen.findByRole("heading", { name: "Your access requests" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Finance Portal" })).toBeInTheDocument();
    expect(screen.getByRole("navigation", { name: "Main navigation" })).toHaveTextContent("My requests");
    expect(screen.queryByRole("button", { name: "Approval queue" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Fulfillment" })).not.toBeInTheDocument();
    expect(requestApi.mine).toHaveBeenCalled();
  });

  it("submits a requester access form and returns to the request list", async () => {
    const actor = await signIn({ username: "sreelekha", roles: ["REQUESTER"] });
    await actor.click(within(screen.getByRole("navigation", { name: "Main navigation" })).getByRole("button", { name: "New request" }));

    await actor.type(screen.getByLabelText("Resource name"), "Payroll Dashboard");
    await actor.selectOptions(screen.getByLabelText("Access level"), "READ_WRITE");
    await actor.type(screen.getByLabelText("Business justification"), "I need to reconcile monthly payroll reports.");
    await actor.click(screen.getByRole("button", { name: /Submit request/ }));

    await waitFor(() => expect(requestApi.submit).toHaveBeenCalledWith({
      targetResource: "Payroll Dashboard",
      requestedAccessLevel: "READ_WRITE",
      businessJustification: "I need to reconcile monthly payroll reports."
    }));
    expect(await screen.findByRole("status")).toHaveTextContent("Your access request was submitted for approval.");
    expect(await screen.findByRole("heading", { name: "Your access requests" })).toBeInTheDocument();
  });

  it("shows the approver queue and requires a rejection reason before rejecting", async () => {
    const actor = await signIn({ username: "approver", roles: ["APPROVER"] });

    expect(await screen.findByRole("heading", { name: "Requests awaiting your decision" })).toBeInTheDocument();
    expect(screen.getByText("Finance Portal")).toBeInTheDocument();
    const reject = screen.getByRole("button", { name: "Reject" });
    expect(reject).toBeDisabled();

    await actor.type(screen.getByRole("textbox", { name: "Rejection reason for Finance Portal" }), "Please provide a business owner.");
    expect(reject).toBeEnabled();
    await actor.click(reject);

    await waitFor(() => expect(requestApi.reject).toHaveBeenCalledWith("request-1", "Please provide a business owner."));
    expect(await screen.findByRole("status")).toHaveTextContent("Request rejected.");
  });
  it("shows the IT fulfiller queue and records fulfillment", async () => {
    vi.mocked(requestApi.fulfillment).mockResolvedValue([{ ...request, status: "APPROVED" }]);
    const actor = await signIn({ username: "it-operator", roles: ["IT_FULFILLER"] });

    expect(await screen.findByRole("heading", { name: "Approved requests awaiting IT" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Finance Portal" })).toBeInTheDocument();
    await actor.click(screen.getByRole("button", { name: "Mark fulfilled" }));

    await waitFor(() => expect(requestApi.fulfill).toHaveBeenCalledWith("request-1"));
    expect(await screen.findByRole("status")).toHaveTextContent("Request marked as fulfilled.");
  });

  it("keeps primary navigation keyboard reachable", async () => {
    const actor = await signIn({ username: "approver", roles: ["APPROVER"] });
    await actor.tab();
    expect(screen.getByRole("button", { name: "Approval queue" })).toHaveFocus();
  });

  it("has no WCAG A/AA violations on the sign-in screen", async () => {
    const { container } = render(<App />);
    const results = await axe.run(container, {
      runOnly: { type: "tag", values: ["wcag2a", "wcag2aa", "wcag21aa"] },
      rules: { "color-contrast": { enabled: false } }
    });

    expect(results.violations.map(violation => `${violation.id}: ${violation.help}`)).toEqual([]);
  });

  it("has no WCAG A/AA violations on the requester dashboard", async () => {
    await signIn({ username: "sreelekha", roles: ["REQUESTER"] });
    const results = await axe.run(document.querySelector(".app-shell") as HTMLElement, {
      runOnly: { type: "tag", values: ["wcag2a", "wcag2aa", "wcag21aa"] },
      rules: { "color-contrast": { enabled: false } }
    });

    expect(results.violations.map(violation => `${violation.id}: ${violation.help}`)).toEqual([]);
  });

});
