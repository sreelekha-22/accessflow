import { expect, test, type Page } from "@playwright/test";

const passwords = {
  requester: process.env.ACCESSFLOW_E2E_REQUESTER_PASSWORD,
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

async function signOut(page: Page) {
  await page.getByRole("button", { name: "Sign out" }).click();
  await expect(page.getByRole("heading", { name: "Welcome to AccessFlow" })).toBeVisible();
}

test("requester submission → approver decision → IT fulfillment → requester audit", async ({ page }) => {
  const resource = `E2E Finance Portal ${Date.now()}`;

  // Requester creates a real record through the Spring Boot API.
  await signIn(page, "requester", passwords.requester);
  await expect(page.getByRole("heading", { name: "Your access requests" })).toBeVisible();
  await page.getByRole("navigation", { name: "Main navigation" })
    .getByRole("button", { name: "New request" }).click();
  await page.getByLabel("Resource name").fill(resource);
  await page.getByLabel("Access level").selectOption("READ_ONLY");
  await page.getByLabel("Business justification")
    .fill("End-to-end verification of the AccessFlow request lifecycle.");
  await page.getByRole("button", { name: /Submit request/ }).click();
  await expect(page.getByRole("status"))
    .toContainText("Your access request was submitted for approval.");
  await expect(page.getByRole("heading", { name: resource })).toBeVisible();
  await signOut(page);

  // Approver makes the decision through the protected approver endpoint.
  await signIn(page, "approver", passwords.approver);
  await expect(page.getByRole("heading", { name: "Requests awaiting your decision" })).toBeVisible();
  const approvalRow = page.locator(".request-row").filter({ has: page.getByRole("heading", { name: resource }) });
  await expect(approvalRow).toBeVisible();
  await approvalRow.getByRole("button", { name: "Approve" }).click();
  await expect(page.getByRole("status")).toContainText("Request approved.");
  await signOut(page);

  // IT fulfiller completes the approved request.
  await signIn(page, "fulfiller", passwords.fulfiller);
  await expect(page.getByRole("heading", { name: "Approved requests awaiting IT" })).toBeVisible();
  const fulfillmentRow = page.locator(".request-row").filter({ has: page.getByRole("heading", { name: resource }) });
  await expect(fulfillmentRow).toBeVisible();
  await fulfillmentRow.getByRole("button", { name: "Mark fulfilled" }).click();
  await expect(page.getByRole("status")).toContainText("Request marked as fulfilled.");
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
