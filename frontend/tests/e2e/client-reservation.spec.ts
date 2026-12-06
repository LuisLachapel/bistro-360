import { test, expect } from '@playwright/test';

test.describe('Client Reservation Wizard', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/client/reservations');
    await page.waitForLoadState('networkidle');
  });

  test('should show step 1: party size', async ({ page }) => {
    await expect(page.locator('text=Paso 1 de 5')).toBeVisible();
    await expect(page.locator('text=Tamaño del grupo')).toBeVisible();
    await expect(page.locator('input[type="number"]')).toBeVisible();
  });

  test('should validate party size', async ({ page }) => {
    await page.click('button:has-text("Continuar")');
    await expect(page.locator('text=Mínimo 1 persona')).toBeVisible();
  });

  test('should navigate through all 5 steps', async ({ page }) => {
    // Step 1: Party size
    await page.fill('input[type="number"]', '4');
    await page.click('button:has-text("Continuar")');

    // Step 2: Date & time
    await expect(page.locator('text=Paso 2 de 5')).toBeVisible();
    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    const dateStr = tomorrow.toISOString().split('T')[0];
    await page.fill('input[type="date"]', dateStr);
    await page.fill('input[type="time"]', '19:00');
    await page.click('button:has-text("Continuar")');

    // Step 3: Allergies (optional)
    await expect(page.locator('text=Paso 3 de 5')).toBeVisible();
    await page.fill('textarea[name="notes"]', 'Sin mariscos');
    await page.click('button:has-text("Continuar")');

    // Step 4: Contact
    await expect(page.locator('text=Paso 4 de 5')).toBeVisible();
    await page.fill('input[name="fullName"]', 'Juan Pérez');
    await page.fill('input[name="email"]', 'juan@test.com');
    await page.click('button:has-text("Continuar")');

    // Step 5: Confirmation
    await expect(page.locator('text=Paso 5 de 5')).toBeVisible();
    await expect(page.locator('text=Juan Pérez')).toBeVisible();
    await expect(page.locator('text=juan@test.com')).toBeVisible();
    await expect(page.locator('text=4 personas')).toBeVisible();

    // Submit
    await page.click('button:has-text("Confirmar reserva")');

    // Should show voucher
    await expect(page.locator('text=Reserva confirmada')).toBeVisible({ timeout: 10000 });
    await expect(page.locator('text=RES-')).toBeVisible();
  });

  test('should validate required contact info', async ({ page }) => {
    // Navigate to step 4
    await page.fill('input[type="number"]', '2');
    await page.click('button:has-text("Continuar")');

    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    const dateStr = tomorrow.toISOString().split('T')[0];
    await page.fill('input[type="date"]', dateStr);
    await page.fill('input[type="time"]', '19:00');
    await page.click('button:has-text("Continuar")');

    await page.click('button:has-text("Continuar")'); // Skip step 3

    // Step 4 - try to continue without contact
    await page.click('button:has-text("Continuar")');
    await expect(page.locator('text=Debe proporcionar email o teléfono')).toBeVisible();
  });

  test('should allow going back', async ({ page }) => {
    await page.fill('input[type="number"]', '3');
    await page.click('button:has-text("Continuar")');

    // Step 2
    await expect(page.locator('text=Paso 2 de 5')).toBeVisible();
    await page.click('button:has-text("Atrás")');

    // Back to step 1
    await expect(page.locator('text=Paso 1 de 5')).toBeVisible();
  });
});

test.describe('Public reservation lookup', () => {
  test('should lookup reservation by code and email', async ({ page }) => {
    await page.goto('/reservations/lookup');
    await page.waitForLoadState('networkidle');

    await expect(page.locator('h1')).toContainText('Consultar Reserva');
    await page.fill('input[name="code"]', 'RES-001');
    await page.fill('input[name="email"]', 'juan@test.com');
    await page.click('button:has-text("Buscar")');

    await expect(page.locator('text=RES-001')).toBeVisible({ timeout: 5000 });
    await expect(page.locator('text=CONFIRMED')).toBeVisible();
  });

  test('should show error for invalid code', async ({ page }) => {
    await page.goto('/reservations/lookup');
    await page.fill('input[name="code"]', 'INVALID-001');
    await page.fill('input[name="email"]', 'test@test.com');
    await page.click('button:has-text("Buscar")');

    await expect(page.locator('text=Reserva no encontrada')).toBeVisible({ timeout: 5000 });
  });
});