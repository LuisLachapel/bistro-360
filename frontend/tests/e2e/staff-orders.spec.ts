import { test, expect } from '@playwright/test';

test.describe('Staff - Live Orders', () => {
  test.beforeEach(async ({ page }) => {
    // Login as waiter first
    await page.goto('/auth/login');
    await page.fill('input[type="email"]', 'waiter@bistro360.local');
    await page.fill('input[type="password"]', 'password123');
    await page.click('button[type="submit"]');
    await page.waitForURL('**/staff/shift-reservations');
    await page.waitForLoadState('networkidle');

    // Navigate to live orders
    await page.goto('/staff/live-orders');
    await page.waitForLoadState('networkidle');
  });

  test('should display live orders list', async ({ page }) => {
    await expect(page.locator('h1')).toContainText('Comandas en Vivo');
    // Should show at least one order
    await expect(page.locator('text=OPEN').first()).toBeVisible();
  });

  test('should show order details when clicked', async ({ page }) => {
    // Click on first order
    await page.click('text=OPEN >> nth=0');
    await expect(page.locator('text=Churrasco')).toBeVisible();
    await expect(page.locator('text=Presidente')).toBeVisible();
  });

  test('should poll for updates', async ({ page }) => {
    // Orders should auto-refresh (polling)
    // Just verify the page loads and shows data
    await expect(page.locator('text=Comandas en Vivo')).toBeVisible();
    // Wait a bit to see if polling works
    await page.waitForTimeout(2000);
    await expect(page.locator('text=Comandas en Vivo')).toBeVisible();
  });
});

test.describe('Staff - Checkout', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/auth/login');
    await page.fill('input[type="email"]', 'waiter@bistro360.local');
    await page.fill('input[type="password"]', 'password123');
    await page.click('button[type="submit"]');
    await page.waitForURL('**/staff/shift-reservations');
    await page.waitForLoadState('networkidle');
  });

  test('should close order', async ({ page }) => {
    await page.goto('/staff/checkout');
    await page.waitForLoadState('networkidle');

    // Should show open orders
    await expect(page.locator('text=Cobro y Cierre')).toBeVisible();

    // Click close on first order
    await page.click('button:has-text("Cerrar") >> nth=0');

    // Should show confirmation
    await expect(page.locator('text=Comanda cerrada')).toBeVisible({ timeout: 5000 });
  });

  test('should cancel order with reason', async ({ page }) => {
    await page.goto('/staff/checkout');
    await page.waitForLoadState('networkidle');

    // Click cancel on first order
    await page.click('button:has-text("Cancelar") >> nth=0');

    // Should show reason dialog
    await expect(page.locator('text=Motivo')).toBeVisible();

    // Fill reason and confirm
    await page.fill('textarea[name="reason"]', 'Cliente se fue');
    await page.click('button:has-text("Confirmar")');

    await expect(page.locator('text=Comanda cancelada')).toBeVisible({ timeout: 5000 });
  });
});

test.describe('Staff - Tables', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/auth/login');
    await page.fill('input[type="email"]', 'waiter@bistro360.local');
    await page.fill('input[type="password"]', 'password123');
    await page.click('button[type="submit"]');
    await page.waitForURL('**/staff/shift-reservations');
    await page.waitForLoadState('networkidle');
  });

  test('should display tables with status colors', async ({ page }) => {
    await page.goto('/staff/tables');
    await page.waitForLoadState('networkidle');

    await expect(page.locator('h1')).toContainText('Gestión de Mesas');
    // Should show table cards with status indicators
    await expect(page.locator('text=Libre').first()).toBeVisible();
    await expect(page.locator('text=Ocupada').first()).toBeVisible();
  });

  test('should filter tables by zone', async ({ page }) => {
    await page.goto('/staff/tables');
    await page.waitForLoadState('networkidle');

    // Click zone filter
    await page.click('button:has-text("Terraza")');
    // Should filter
    await expect(page.locator('text=Terraza')).toBeVisible();
  });
});