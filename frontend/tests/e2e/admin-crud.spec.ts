import { test, expect } from '@playwright/test';

test.describe('Admin CRUD', () => {
  test.beforeEach(async ({ page }) => {
    // Login as admin
    await page.goto('/auth/login');
    await page.fill('input[type="email"]', 'admin@bistro360.local');
    await page.fill('input[type="password"]', 'password123');
    await page.click('button[type="submit"]');
    await page.waitForURL('**/admin/dashboard');
    await page.waitForLoadState('networkidle');
  });

  test.describe('Users Management', () => {
    test('should list users', async ({ page }) => {
      await page.goto('/admin/admin-roles');
      await page.waitForLoadState('networkidle');

      await expect(page.locator('h1')).toContainText('Administración y Roles');
      await expect(page.locator('text=admin@bistro360.local')).toBeVisible();
    });

    test('should create new user', async ({ page }) => {
      await page.goto('/admin/admin-roles');
      await page.waitForLoadState('networkidle');

      await page.click('button:has-text("Nuevo usuario")');

      // Fill form
      await page.fill('input[name="email"]', 'newuser@test.com');
      await page.fill('input[name="fullName"]', 'New User');
      await page.fill('input[name="password"]', 'Password123');
      await page.selectOption('select[name="roles"]', 'WAITER');
      await page.click('button:has-text("Crear")');

      await expect(page.locator('text=Usuario creado')).toBeVisible({ timeout: 5000 });
      await expect(page.locator('text=newuser@test.com')).toBeVisible();
    });

    test('should edit user', async ({ page }) => {
      await page.goto('/admin/admin-roles');
      await page.waitForLoadState('networkidle');

      // Click edit on first user
      await page.click('button[aria-label="Editar"] >> nth=0');

      await page.fill('input[name="fullName"]', 'Updated Name');
      await page.click('button:has-text("Guardar")');

      await expect(page.locator('text=Usuario actualizado')).toBeVisible({ timeout: 5000 });
    });

    test('should not delete last admin', async ({ page }) => {
      await page.goto('/admin/admin-roles');
      await page.waitForLoadState('networkidle');

      // Try to delete admin user
      await page.click('button[aria-label="Eliminar"] >> nth=0');
      await page.click('button:has-text("Confirmar")');

      await expect(page.locator('text=No se puede eliminar el último administrador')).toBeVisible({ timeout: 5000 });
    });
  });

  test.describe('Categories Management', () => {
    test('should list categories', async ({ page }) => {
      await page.goto('/admin/menu-recipes');
      await page.waitForLoadState('networkidle');

      await expect(page.locator('h1')).toContainText('Menú y Escandallos');
      await expect(page.locator('text=Entradas')).toBeVisible();
    });

    test('should create category', async ({ page }) => {
      await page.goto('/admin/menu-recipes');
      await page.waitForLoadState('networkidle');

      await page.click('button:has-text("Nueva categoría")');
      await page.fill('input[name="name"]', 'Nueva Categoría');
      await page.fill('input[name="slug"]', 'nueva-categoria');
      await page.fill('textarea[name="description"]', 'Descripción de prueba');
      await page.click('button:has-text("Crear")');

      await expect(page.locator('text=Categoría creada')).toBeVisible({ timeout: 5000 });
      await expect(page.locator('text=Nueva Categoría')).toBeVisible();
    });
  });

  test.describe('Settings', () => {
    test('should display and update settings', async ({ page }) => {
      await page.goto('/admin/settings');
      await page.waitForLoadState('networkidle');

      await expect(page.locator('h1')).toContainText('Configuración');
      await expect(page.locator('input[name="restaurantName"]')).toHaveValue('Bistro 360');

      // Update setting
      await page.fill('input[name="restaurantName"]', 'Bistro 360 Updated');
      await page.click('button:has-text("Guardar")');

      await expect(page.locator('text=Configuración guardada')).toBeVisible({ timeout: 5000 });
    });
  });

  test.describe('Audit Log', () => {
    test('should show audit entries (admin only)', async ({ page }) => {
      await page.goto('/admin/audit');
      await page.waitForLoadState('networkidle');

      await expect(page.locator('h1')).toContainText('Auditoría');
      await expect(page.locator('text=CREATE')).toBeVisible();
      await expect(page.locator('text=UPDATE')).toBeVisible();
    });
  });
});