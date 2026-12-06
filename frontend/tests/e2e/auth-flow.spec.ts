import { test, expect } from '@playwright/test';

test.describe('Auth Flow', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/auth/login');
    await page.waitForLoadState('networkidle');
  });

  test('should show login form', async ({ page }) => {
    await expect(page.locator('h1')).toContainText('Bistro 360');
    await expect(page.locator('input[type="email"]')).toBeVisible();
    await expect(page.locator('input[type="password"]')).toBeVisible();
    await expect(page.locator('button[type="submit"]')).toContainText('Iniciar sesión');
  });

  test('should show validation errors for empty fields', async ({ page }) => {
    await page.click('button[type="submit"]');
    await expect(page.locator('text=Requerido')).toBeVisible();
    await expect(page.locator('text=Email inválido')).toBeVisible();
  });

  test('should show error for invalid email format', async ({ page }) => {
    await page.fill('input[type="email"]', 'invalid-email');
    await page.fill('input[type="password"]', 'password123');
    await page.click('button[type="submit"]');
    await expect(page.locator('text=Email inválido')).toBeVisible();
  });

  test('should show error for short password', async ({ page }) => {
    await page.fill('input[type="email"]', 'test@example.com');
    await page.fill('input[type="password"]', '123');
    await page.click('button[type="submit"]');
    await expect(page.locator('text=Mínimo 8 caracteres')).toBeVisible();
  });

  test('should login as admin and redirect to dashboard', async ({ page }) => {
    await page.fill('input[type="email"]', 'admin@bistro360.local');
    await page.fill('input[type="password"]', 'password123');
    await page.click('button[type="submit"]');

    // Wait for redirect
    await page.waitForURL('**/admin/dashboard');
    await expect(page.locator('h1')).toContainText('Dashboard');
  });

  test('should login as waiter and redirect to staff', async ({ page }) => {
    await page.fill('input[type="email"]', 'waiter@bistro360.local');
    await page.fill('input[type="password"]', 'password123');
    await page.click('button[type="submit"]');

    await page.waitForURL('**/staff/shift-reservations');
    await expect(page.locator('h1')).toContainText('Reservaciones del Turno');
  });

  test('should show error for invalid credentials', async ({ page }) => {
    await page.fill('input[type="email"]', 'wrong@email.com');
    await page.fill('input[type="password"]', 'wrongpass');
    await page.click('button[type="submit"]');

    // Should show error toast
    await expect(page.locator('text=Email o contraseña incorrectos')).toBeVisible();
  });

  test('should toggle password visibility', async ({ page }) => {
    const passwordInput = page.locator('input[type="password"]');
    await expect(passwordInput).toBeVisible();

    // Click eye icon
    await page.click('button[aria-label="Mostrar contraseña"]');
    await expect(page.locator('input[type="text"]')).toBeVisible();

    // Click again to hide
    await page.click('button[aria-label="Ocultar contraseña"]');
    await expect(page.locator('input[type="password"]')).toBeVisible();
  });
});

test.describe('Rate limiting', () => {
  test('should show rate limit toast after multiple failed attempts', async ({ page }) => {
    await page.goto('/auth/login');

    // Make 5 failed attempts quickly
    for (let i = 0; i < 5; i++) {
      await page.fill('input[type="email"]', `fail${i}@test.com`);
      await page.fill('input[type="password"]', 'wrong');
      await page.click('button[type="submit"]');
      await page.waitForTimeout(100);
    }

    // Should show rate limit toast
    await expect(page.locator('text=Demasiadas peticiones')).toBeVisible({ timeout: 5000 });
  });
});