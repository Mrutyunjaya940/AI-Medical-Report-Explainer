import { test, expect } from "@playwright/test";
for (const width of [375, 768, 1280, 1440])
  test("demo " + width, async ({ page }) => {
    await page.setViewportSize({ width, height: 900 });
    const fits = async () =>
      expect(
        await page.evaluate(() => document.documentElement.scrollWidth),
      ).toBeLessThanOrEqual(width);
    const click = (s: string) =>
      page
        .getByText(s, { exact: true })
        .filter({ visible: true })
        .first()
        .click({ timeout: 6000 });
    await page.goto("/");
    await expect(page.locator("h1")).toBeVisible();
    await fits();
    await click("हिन्दी");
    await expect(page.locator("html")).toHaveAttribute("lang", "hi");
    await click("ଓଡ଼ିଆ");
    await expect(page.locator("html")).toHaveAttribute("lang", "or");
    await click("English");
    await click("Upload Your Report");
    await click("Enter demo account");
    await page.getByRole("checkbox").check();
    await click("Continue");
    await page
      .locator("input[type=file]")
      .first()
      .setInputFiles({
        name: "sample.png",
        mimeType: "image/png",
        buffer: Buffer.from(
          "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII=",
          "base64",
        ),
      });
    await page
      .locator("main")
      .getByRole("button", { name: "Upload Report" })
      .click({ timeout: 6000 });
    await click("Review results");
    await page.locator(".obs").first().waitFor({ timeout: 6000 });
    await fits();
    await page.locator(".obs").first().getByLabel("Result").fill("10.50");
    for (const c of await page.locator(".obs input[type=checkbox]").all())
      await c.check();
    await click("Save changes");
    page.on("dialog", (d) => d.accept());
    await click("Confirm results");
    await expect(page.locator("main")).toContainText("10.50", {
      timeout: 8000,
    });
    await fits();
    await click("Questions for your doctor");
    await expect(page.locator("textarea")).toBeVisible();
    await click("My reports");
    await page.locator(".list").waitFor({ timeout: 6000 });
    await fits();
    await click("→");
    await expect(page.locator("main")).toContainText("2 / 2");
    await page.locator(".list summary").first().click();
    await click("Delete report");
    await click("Completed");
    await click("My reports");
    await click("Dashboard");
    await page.locator(".stats").waitFor({ timeout: 6000 });
    await fits();
    await page.locator("header summary").click();
    await page.locator("header").getByText("Log out").click();
    await expect(page).toHaveURL(/login/);
  });
