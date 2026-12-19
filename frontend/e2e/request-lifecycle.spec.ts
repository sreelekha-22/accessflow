import { expect, test, type Page } from "@playwright/test";
import axe from "axe-core";

declare global {
  interface Window {
    axe: typeof axe;
  }
}

const passwords = {
  requester: process.env.ACCESSFLOW_E2E_REQUESTER_PASSWORD,
  requester2: process.env.ACCESSFLOW_E2E_REQUESTER2_PASSWORD,
  approver: process.env.ACCESSFLOW_E2E_APPROVER_PASSWORD,
  fulfiller: process.env.ACCESSFLOW_E2E_FULFILLER_PASSWORD
};

async function signIn(page: Page, username: string, password: string | undefined) {
  if (!password) {
    throw new Error(`Missing E2E password for ${username}. Configure ACCESSFLOW_E2E_${username.toUpperCase()}_PASSWORD.`);
  }

  await page.goto("/");
  await page.getByLabel("Username").fill(username);
  await page.getByLabel("Password").fill(password);
  await page.getByRole("button", { name: "Sign in" }).click();
}


async function submitRequest(page: Page, resource: string) {
  await page.getByRole("navigation", { name: "Main navigation" })
    .getByRole("button", { name: "New request" }).click();
  await page.getByLabel("Resource name").fill(resource);
  await page.getByLabel("Access level").selectOption("READ_ONLY");
  await page.getByLabel("Business justification")
    .fill("End-to-end verification of the AccessFlow request lifecycle.");
  await page.getByRole("button", { name: /Submit request/ }).click();
  await expect(page.locator(".notice"))
    .toContainText("Your access request was submitted for approval.");
  await expect(page.getByRole("heading", { name: resource })).toBeVisible();
}


async function expectNoBrowserAxeViolations(page: Page) {
  await page.addScriptTag({ content: axe.source });
  const violations = await page.evaluate(async () => {
    const results = await window.axe.run(document.body, {
      runOnly: { type: "tag", values: ["wcag2a", "wcag2aa", "wcag21aa"] }
    });
    return results.violations.map(violation => ({
      id: violation.id,
      help: violation.help,
      targets: violation.nodes.map(node => node.target.join(" "))
    }));
  });
  expect(violations).toEqual([]);
}

async function signOut(page: Page) {
  await page.getByRole("button", { name: "Sign out" }).click();
  await expect(page.getByRole("heading", { name: "Welcome to AccessFlow" })).toBeVisible();
}

test("requester submission → approver decision → IT fulfillment → requester audit", async ({ page }) => {
  const resource = `E2E Finance Portal ${Date.now()}`;

  // Scan actual browser-rendered sign-in and dashboard screens, including color contrast.
  await page.goto("/");
  await expect(page.getByRole("heading", { name: "Welcome to AccessFlow" })).toBeVisible();
  await expectNoBrowserAxeViolations(page);

  // Requester creates a real record through the Spring Boot API.
  await signIn(page, "requester", passwords.requester);
  await expect(page.getByRole("heading", { name: "Your access requests" })).toBeVisible();
  await expectNoBrowserAxeViolations(page);
  await page.getByRole("navigation", { name: "Main navigation" })
    .getByRole("button", { name: "New request" }).click();
  await page.getByLabel("Resource name").fill(resource);
  await page.getByLabel("Access level").selectOption("READ_ONLY");
  await page.getByLabel("Business justification")
    .fill("End-to-end verification of the AccessFlow request lifecycle.");
  await page.getByRole("button", { name: /Submit request/ }).click();
  await expect(page.locator(".notice"))
    .toContainText("Your access request was submitted for approval.");
  await expect(page.getByRole("heading", { name: resource })).toBeVisible();
  await signOut(page);

  // Approver makes the decision through the protected approver endpoint.
  await signIn(page, "approver", passwords.approver);
  await expect(page.getByRole("heading", { name: "Requests awaiting your decision" })).toBeVisible();
  await expectNoBrowserAxeViolations(page);
  const approvalRow = page.locator(".request-row").filter({ has: page.getByRole("heading", { name: resource }) });
  await expect(approvalRow).toBeVisible();
  await approvalRow.getByRole("button", { name: "Approve" }).click();
  await expect(page.locator(".notice")).toContainText("Request approved.");
  await signOut(page);

  // IT fulfiller completes the approved request.
  await signIn(page, "fulfiller", passwords.fulfiller);
  await expect(page.getByRole("heading", { name: "Approved requests awaiting IT" })).toBeVisible();
  await expectNoBrowserAxeViolations(page);
  const fulfillmentRow = page.locator(".request-row").filter({ has: page.getByRole("heading", { name: resource }) });
  await expect(fulfillmentRow).toBeVisible();
  await fulfillmentRow.getByRole("button", { name: "Mark fulfilled" }).click();
  await expect(page.locator(".notice")).toContainText("Request marked as fulfilled.");
  await signOut(page);

  // Requester can see the final state and all three audit transitions.
  await signIn(page, "requester", passwords.requester);
  const requesterRow = page.locator(".request-row").filter({ has: page.getByRole("heading", { name: resource }) });
  await expect(requesterRow).toContainText("Fulfilled");
  await requesterRow.getByRole("button", { name: "History" }).click();
  const history = page.locator(".timeline");
  await expect(history).toContainText("SUBMITTED");
  await expect(history).toContainText("APPROVED");
  await expect(history).toContainText("FULFILLED");
});


test("requester cancellation, approver rejection, and role-based API denial", async ({ page }) => {
  const cancelledResource = `E2E Cancelled Resource ${Date.now()}`;
  const rejectedResource = `E2E Rejected Resource ${Date.now()}`;
  const rejectionReason = "The request needs a named business owner.";

  await signIn(page, "requester", passwords.requester);
  await submitRequest(page, cancelledResource);

  const cancelledRow = page.locator(".request-row")
    .filter({ has: page.getByRole("heading", { name: cancelledResource }) });
  await cancelledRow.getByRole("button", { name: "Cancel" }).click();
  await expect(page.locator(".notice")).toContainText("Request cancelled.");
  await expect(cancelledRow).toContainText("Cancelled");

  await submitRequest(page, rejectedResource);

  // A valid requester token must not access the approver-only queue.
  const requesterToken = await page.evaluate(() => localStorage.getItem("accessflow.accessToken"));
  if (!requesterToken) throw new Error("Requester session token was not stored.");
  const forbiddenQueue = await page.request.get("http://127.0.0.1:8080/api/v1/requests/pending-approval", {
    headers: { Authorization: `Bearer ${requesterToken}` }
  });
  expect(forbiddenQueue.status()).toBe(403);
  await signOut(page);

  await signIn(page, "approver", passwords.approver);
  const rejectedRow = page.locator(".request-row")
    .filter({ has: page.getByRole("heading", { name: rejectedResource }) });
  await expect(rejectedRow).toBeVisible();
  await rejectedRow.getByRole("textbox", { name: `Rejection reason for ${rejectedResource}` })
    .fill(rejectionReason);
  await rejectedRow.getByRole("button", { name: "Reject" }).click();
  await expect(page.locator(".notice")).toContainText("Request rejected.");
  await signOut(page);

  await signIn(page, "requester", passwords.requester);
  const requesterCancelledRow = page.locator(".request-row")
    .filter({ has: page.getByRole("heading", { name: cancelledResource }) });
  const requesterRejectedRow = page.locator(".request-row")
    .filter({ has: page.getByRole("heading", { name: rejectedResource }) });
  await expect(requesterCancelledRow).toContainText("Cancelled");
  await expect(requesterRejectedRow).toContainText("Rejected");
  await expect(requesterRejectedRow).toContainText(rejectionReason);

  await requesterCancelledRow.getByRole("button", { name: "History" }).click();
  await expect(page.locator(".timeline")).toContainText("CANCELLED");
  await page.locator(".audit-panel").getByRole("button", { name: /Close/ }).click();
  await requesterRejectedRow.getByRole("button", { name: "History" }).click();
  await expect(page.locator(".timeline")).toContainText("REJECTED");
  await expect(page.locator(".timeline")).toContainText(rejectionReason);
});


test("a second requester cannot read, cancel, or inspect another user's request", async ({ page }) => {
  const resource = `E2E Owner Isolation ${Date.now()}`;

  await signIn(page, "requester", passwords.requester);
  const createdResponsePromise = page.waitForResponse(response =>
    response.url().endsWith("/api/v1/requests") && response.request().method() === "POST"
  );
  await submitRequest(page, resource);
  const createdResponse = await createdResponsePromise;
  expect(createdResponse.status()).toBe(201);
  const created = await createdResponse.json() as { id: string };

  await signOut(page);
  await signIn(page, "requester2", passwords.requester2);
  await expect(page.getByRole("heading", { name: "Your access requests" })).toBeVisible();
  await expect(page.getByRole("heading", { name: resource })).toHaveCount(0);

  const secondRequesterToken = await page.evaluate(() => localStorage.getItem("accessflow.accessToken"));
  if (!secondRequesterToken) throw new Error("Second requester session token was not stored.");
  const headers = { Authorization: `Bearer ${secondRequesterToken}` };

  const detail = await page.request.get(`http://127.0.0.1:8080/api/v1/requests/${created.id}`, { headers });
  expect(detail.status()).toBe(404);

  const audit = await page.request.get(`http://127.0.0.1:8080/api/v1/requests/${created.id}/audit`, { headers });
  expect(audit.status()).toBe(404);

  const cancel = await page.request.post(`http://127.0.0.1:8080/api/v1/requests/${created.id}/cancel`, { headers });
  expect(cancel.status()).toBe(404);
  await signOut(page);

  await signIn(page, "requester", passwords.requester);
  const ownerRow = page.locator(".request-row")
    .filter({ has: page.getByRole("heading", { name: resource }) });
  await expect(ownerRow).toBeVisible();
  await expect(ownerRow).toContainText("Pending approval");
  await ownerRow.getByRole("button", { name: "Cancel" }).click();
  await expect(page.locator(".notice")).toContainText("Request cancelled.");
  await expect(ownerRow).toContainText("Cancelled");
});


test("requester dashboard remains usable at phone, tablet, and desktop widths", async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await signIn(page, "requester", passwords.requester);
  await expect(page.getByRole("heading", { name: "Your access requests" })).toBeVisible();

  for (const viewport of [
    { width: 390, height: 844 },
    { width: 768, height: 1024 },
    { width: 1280, height: 900 }
  ]) {
    await page.setViewportSize(viewport);
    await expect(page.getByRole("heading", { name: "Your access requests" })).toBeVisible();
    const hasHorizontalOverflow = await page.evaluate(
      () => document.documentElement.scrollWidth > window.innerWidth
    );
    expect(hasHorizontalOverflow, `Unexpected page overflow at ${viewport.width}px`).toBe(false);
  }

  await expectNoBrowserAxeViolations(page);
});
