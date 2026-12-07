import { http, HttpResponse, delay } from 'msw';
import type { PaginationParams, SearchFilters } from '@/shared/utils/validation';

// ============================================
// MOCK DATA
// ============================================

const mockUsers = [
  { id: 1, email: 'admin@bistro360.local', fullName: 'Admin User', roles: ['ADMIN'], enabled: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
  { id: 2, email: 'manager@bistro360.local', fullName: 'Manager User', roles: ['MANAGER'], enabled: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
  { id: 3, email: 'host@bistro360.local', fullName: 'Host User', roles: ['HOST'], enabled: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
  { id: 4, email: 'waiter@bistro360.local', fullName: 'Waiter User', roles: ['WAITER'], enabled: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
];

const mockCategories = [
  { id: 1, name: 'Entradas', slug: 'entradas', description: 'Platos para empezar', displayOrder: 1, active: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
  { id: 2, name: 'Platos Fuertes', slug: 'platos-fuertes', description: 'Platos principales', displayOrder: 2, active: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
  { id: 3, name: 'Postres', slug: 'postres', description: 'Dulces finales', displayOrder: 3, active: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
  { id: 4, name: 'Bebidas', slug: 'bebidas', description: 'Bebidas y cocteles', displayOrder: 4, active: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
];

const mockDishes = [
  { id: 1, categoryId: 1, name: 'Ceviche Mixto', description: 'Pescado fresco marinado', price: '350.00', imageUrl: null, available: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
  { id: 2, categoryId: 1, name: 'Tostones con Queso', description: 'Plátano frito con queso fundido', price: '180.00', imageUrl: null, available: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
  { id: 3, categoryId: 2, name: 'Churrasco', description: 'Carne a la parrilla con chimichurri', price: '650.00', imageUrl: null, available: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
  { id: 4, categoryId: 2, name: 'Pollo a la Brasa', description: 'Pollo marinado al horno', price: '420.00', imageUrl: null, available: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
  { id: 5, categoryId: 3, name: 'Flan de Coco', description: 'Flan casero de coco', price: '150.00', imageUrl: null, available: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
  { id: 6, categoryId: 4, name: 'Presidente', description: 'Cerveza nacional', price: '120.00', imageUrl: null, available: true, version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
];

const mockTables = [
  { id: 1, code: 'M01', zone: 'Terraza', capacity: 2, status: 'FREE', version: 1 },
  { id: 2, code: 'M02', zone: 'Terraza', capacity: 4, status: 'FREE', version: 1 },
  { id: 3, code: 'M03', zone: 'Salón', capacity: 6, status: 'OCCUPIED', version: 1 },
  { id: 4, code: 'M04', zone: 'Salón', capacity: 8, status: 'RESERVED', version: 1 },
  { id: 5, code: 'M05', zone: 'VIP', capacity: 10, status: 'BLOCKED', version: 1 },
];

const mockReservations = [
  {
    id: 1,
    code: 'RES-001',
    status: 'CONFIRMED',
    date: '2024-12-15',
    startTime: '19:00',
    endTime: '21:00',
    partySize: 4,
    holdExpiresAt: null,
    tables: [{ id: 1, code: 'M01' }],
    customer: { id: 1, fullName: 'Juan Pérez', email: 'juan@test.com', phone: '809-555-0001', version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
    notes: 'Ventana preferida',
    version: 1,
    createdAt: '2024-12-01T10:00:00Z',
    updatedAt: '2024-12-01T10:00:00Z',
  },
];

const mockOrders = [
  {
    id: 1,
    channel: 'DINE_IN',
    status: 'OPEN',
    reservationId: 1,
    tableId: 1,
    customerId: null,
    openedAt: '2024-12-15T19:30:00Z',
    closedAt: null,
    businessDate: '2024-12-15',
    subtotal: '1000.00',
    tax: '180.00',
    tip: '100.00',
    total: '1280.00',
    version: 1,
    items: [
      { id: 1, dishId: 3, dishName: 'Churrasco', unitPrice: '650.00', quantity: 1, lineTotal: '650.00', notes: 'Término medio' },
      { id: 2, dishId: 6, dishName: 'Presidente', unitPrice: '120.00', quantity: 2, lineTotal: '240.00', notes: null },
    ],
  },
];

const mockCustomers = [
  { id: 1, fullName: 'Juan Pérez', email: 'juan@test.com', phone: '809-555-0001', version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
  { id: 2, fullName: 'María García', email: 'maria@test.com', phone: '829-555-0002', version: 1, createdAt: '2024-01-01T00:00:00Z', updatedAt: '2024-01-01T00:00:00Z' },
];

const mockReports = {
  topDishes: [
    { dishId: 3, dishName: 'Churrasco', quantity: 45, revenue: '29250.00' },
    { dishId: 6, dishName: 'Presidente', quantity: 120, revenue: '14400.00' },
    { dishId: 1, dishName: 'Ceviche Mixto', quantity: 30, revenue: '10500.00' },
  ],
  revenue: { total: '150000.00', byChannel: { DINE_IN: '120000.00', TAKEOUT: '20000.00', DELIVERY: '10000.00' } },
  summary: { totalOrders: 150, avgTicket: '1000.00', occupancyRate: 0.75 },
  occupancy: { date: '2024-12-15', totalTables: 20, occupiedTables: 15, avgDuration: 90 },
  reservations: { date: '2024-12-15', total: 25, confirmed: 20, seated: 15, cancelled: 3, noShow: 2 },
};

const mockAuditLogs = [
  { id: 1, timestamp: '2024-12-15T10:00:00Z', userId: 1, userEmail: 'admin@bistro360.local', action: 'CREATE', entity: 'Category', entityId: 5, details: { name: 'Nueva Categoría' }, ip: '127.0.0.1' },
  { id: 2, timestamp: '2024-12-15T11:00:00Z', userId: 2, userEmail: 'manager@bistro360.local', action: 'UPDATE', entity: 'Dish', entityId: 3, details: { price: '650.00' }, ip: '127.0.0.1' },
];

// ============================================
// HELPERS
// ============================================

function paginate<T>(items: T[], params: PaginationParams & SearchFilters) {
  const { page = 0, size = 20, q } = params;
  let filtered = items;
  if (q) {
    const query = q.toLowerCase();
    filtered = items.filter((item: any) =>
      JSON.stringify(item).toLowerCase().includes(query)
    );
  }
  const start = page * size;
  const end = start + size;
  return {
    content: filtered.slice(start, end),
    page,
    size,
    totalElements: filtered.length,
    totalPages: Math.ceil(filtered.length / size),
  };
}

function problemDetails(status: number, code: string, detail: string, errors?: Record<string, string[]>) {
  return HttpResponse.json(
    { type: 'about:blank', title: 'Error', status, detail, code, errors },
    { status }
  );
}

// ============================================
// HANDLERS
// ============================================

export const handlers = [
  // ----------------------------------------
  // AUTH
  // ----------------------------------------
  http.post('/auth/login', async ({ request }) => {
    const body = await request.json() as { email: string; password: string };
    const user = mockUsers.find(u => u.email === body.email);
    if (!user || body.password !== 'password123') {
      return problemDetails(401, 'INVALID_CREDENTIALS', 'Email o contraseña incorrectos');
    }
    // Simular cookie de refresh (en navegador/MSW no puede ser httpOnly real;
    // en el backend real es httpOnly). Permite hidratar sesión tras recargas en E2E.
    if (typeof document !== 'undefined') {
      document.cookie = `refreshToken=mock-refresh-token-${user.id}; path=/`;
    }
    return HttpResponse.json({
      accessToken: 'mock-access-token-' + user.id,
      refreshToken: 'mock-refresh-token-' + user.id,
      tokenType: 'Bearer',
      expiresIn: 900,
      user,
    });
  }),

  http.post('/auth/refresh', async ({ request }) => {
    // Flujo real: refreshToken viaja en cookie httpOnly (sin body).
    // En tests simulamos la cookie con header Cookie o body (compatibilidad).
    let refreshToken: string | undefined;
    try {
      const body = await request.json() as { refreshToken?: string };
      refreshToken = body.refreshToken;
    } catch {
      // Body vacío - flujo cookie-based
    }
    if (!refreshToken) {
      const cookie = request.headers.get('Cookie') ?? '';
      refreshToken = cookie.match(/refreshToken=([^;]+)/)?.[1];
    }
    if (!refreshToken?.startsWith('mock-refresh-token-')) {
      return problemDetails(401, 'REFRESH_TOKEN_INVALID', 'Token de refresh inválido');
    }
    const userId = parseInt(refreshToken.replace('mock-refresh-token-', ''));
    const user = mockUsers.find(u => u.id === userId);
    if (!user) return problemDetails(401, 'REFRESH_TOKEN_INVALID', 'Token de refresh inválido');
    return HttpResponse.json({
      accessToken: 'mock-access-token-' + userId + '-new',
      expiresIn: 900,
    });
  }),

  http.post('/auth/logout', () => {
    if (typeof document !== 'undefined') {
      document.cookie = 'refreshToken=; path=/; max-age=0';
    }
    return HttpResponse.json({ success: true });
  }),
  http.post('/auth/logout-all', () => {
    if (typeof document !== 'undefined') {
      document.cookie = 'refreshToken=; path=/; max-age=0';
    }
    return HttpResponse.json({ success: true });
  }),

  http.get('/auth/me', ({ request }) => {
    const auth = request.headers.get('Authorization');
    if (!auth?.startsWith('Bearer mock-access-token-')) {
      return problemDetails(401, 'UNAUTHORIZED', 'Token inválido');
    }
    const userId = parseInt(auth.replace('Bearer mock-access-token-', '').split('-')[0]);
    const user = mockUsers.find(u => u.id === userId);
    if (!user) return problemDetails(401, 'UNAUTHORIZED', 'Usuario no encontrado');
    return HttpResponse.json(user);
  }),

  // ----------------------------------------
  // MENU - CATEGORIES
  // ----------------------------------------
  http.get('/menu/categories', ({ request }) => {
    const url = new URL(request.url);
    const params = Object.fromEntries(url.searchParams) as PaginationParams & SearchFilters;
    return HttpResponse.json(paginate(mockCategories, params));
  }),

  http.get('/menu/categories/:id', ({ params }) => {
    const category = mockCategories.find(c => c.id === parseInt(params.id as string));
    if (!category) return problemDetails(404, 'NOT_FOUND', 'Categoría no encontrada');
    return HttpResponse.json(category);
  }),

  http.post('/admin/categories', async ({ request }) => {
    const body = await request.json();
    const newCategory = { id: mockCategories.length + 1, ...body, version: 1, active: true, createdAt: new Date().toISOString(), updatedAt: new Date().toISOString() };
    mockCategories.push(newCategory);
    return HttpResponse.json(newCategory, { status: 201 });
  }),

  http.patch('/admin/categories/:id', async ({ params, request }) => {
    const idx = mockCategories.findIndex(c => c.id === parseInt(params.id as string));
    if (idx === -1) return problemDetails(404, 'NOT_FOUND', 'Categoría no encontrada');
    const body = await request.json();
    mockCategories[idx] = { ...mockCategories[idx], ...body, updatedAt: new Date().toISOString() };
    return HttpResponse.json(mockCategories[idx]);
  }),

  http.delete('/admin/categories/:id', ({ params }) => {
    const idx = mockCategories.findIndex(c => c.id === parseInt(params.id as string));
    if (idx === -1) return problemDetails(404, 'NOT_FOUND', 'Categoría no encontrada');
    mockCategories.splice(idx, 1);
    return new HttpResponse(null, { status: 204 });
  }),

  // ----------------------------------------
  // MENU - DISHES
  // ----------------------------------------
  http.get('/menu/dishes', ({ request }) => {
    const url = new URL(request.url);
    const params = Object.fromEntries(url.searchParams) as PaginationParams & SearchFilters & { categoryId?: string };
    let filtered = mockDishes;
    if (params.categoryId) filtered = filtered.filter(d => d.categoryId === parseInt(params.categoryId!));
    if (params.q) {
      const q = params.q.toLowerCase();
      filtered = filtered.filter(d => d.name.toLowerCase().includes(q) || d.description?.toLowerCase().includes(q));
    }
    return HttpResponse.json(paginate(filtered, params));
  }),

  http.get('/menu/dishes/:id', ({ params }) => {
    const dish = mockDishes.find(d => d.id === parseInt(params.id as string));
    if (!dish) return problemDetails(404, 'NOT_FOUND', 'Plato no encontrado');
    return HttpResponse.json(dish);
  }),

  http.get('/availability', ({ request }) => {
    const url = new URL(request.url);
    const date = url.searchParams.get('date');
    const partySize = parseInt(url.searchParams.get('partySize') || '2');
    // Mock availability response
    return HttpResponse.json({
      date: date || new Date().toISOString().split('T')[0],
      partySize,
      slots: [
        { startTime: '18:00', available: true, tableIds: [1, 2] },
        { startTime: '19:00', available: true, tableIds: [1, 2] },
        { startTime: '20:00', available: true, tableIds: [1, 2] },
        { startTime: '21:00', available: false, tableIds: [] },
      ],
    });
  }),

  http.post('/admin/dishes', async ({ request }) => {
    const body = await request.json();
    const newDish = { id: mockDishes.length + 1, ...body, version: 1, createdAt: new Date().toISOString(), updatedAt: new Date().toISOString() };
    mockDishes.push(newDish);
    return HttpResponse.json(newDish, { status: 201 });
  }),

  http.put('/admin/dishes/:id', async ({ params, request }) => {
    const idx = mockDishes.findIndex(d => d.id === parseInt(params.id as string));
    if (idx === -1) return problemDetails(404, 'NOT_FOUND', 'Plato no encontrado');
    const body = await request.json();
    mockDishes[idx] = { ...mockDishes[idx], ...body, updatedAt: new Date().toISOString() };
    return HttpResponse.json(mockDishes[idx]);
  }),

  http.patch('/admin/dishes/:id/availability', async ({ params, request }) => {
    const idx = mockDishes.findIndex(d => d.id === parseInt(params.id as string));
    if (idx === -1) return problemDetails(404, 'NOT_FOUND', 'Plato no encontrado');
    const body = await request.json() as { available: boolean };
    mockDishes[idx] = { ...mockDishes[idx], available: body.available, updatedAt: new Date().toISOString() };
    return HttpResponse.json(mockDishes[idx]);
  }),

  http.delete('/admin/dishes/:id', ({ params }) => {
    const idx = mockDishes.findIndex(d => d.id === parseInt(params.id as string));
    if (idx === -1) return problemDetails(404, 'NOT_FOUND', 'Plato no encontrado');
    mockDishes.splice(idx, 1);
    return new HttpResponse(null, { status: 204 });
  }),

  // ----------------------------------------
  // RESERVATIONS
  // ----------------------------------------
  http.post('/reservations', async ({ request }) => {
    const body = await request.json();
    const newReservation = {
      id: mockReservations.length + 1,
      code: `RES-${String(mockReservations.length + 1).padStart(3, '0')}`,
      ...body,
      status: 'PENDING',
      holdExpiresAt: new Date(Date.now() + 15 * 60 * 1000).toISOString(),
      tables: [{ id: 1, code: 'M01' }],
      customer: { id: mockCustomers.length + 1, ...{ fullName: body.fullName, email: body.email, phone: body.phone }, version: 1, createdAt: new Date().toISOString(), updatedAt: new Date().toISOString() },
      version: 1,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    };
    mockReservations.push(newReservation);
    return HttpResponse.json(newReservation, { status: 201 });
  }),

  http.post('/reservations/lookup', async ({ request }) => {
    const body = await request.json() as { code: string; email?: string; phone?: string };
    const reservation = mockReservations.find(r =>
      r.code === body.code &&
      (body.email ? r.customer.email === body.email : true) &&
      (body.phone ? r.customer.phone === body.phone : true)
    );
    if (!reservation) return problemDetails(404, 'NOT_FOUND', 'Reserva no encontrada');
    return HttpResponse.json(reservation);
  }),

  http.post('/reservations/:code/cancel', async ({ params, request }) => {
    const idx = mockReservations.findIndex(r => r.code === params.code);
    if (idx === -1) return problemDetails(404, 'NOT_FOUND', 'Reserva no encontrada');
    mockReservations[idx] = { ...mockReservations[idx], status: 'CANCELLED', updatedAt: new Date().toISOString() };
    return HttpResponse.json(mockReservations[idx]);
  }),

  http.get('/admin/reservations', ({ request }) => {
    const url = new URL(request.url);
    const params = Object.fromEntries(url.searchParams) as PaginationParams & SearchFilters & { date?: string; status?: string; tableId?: string; customerId?: string };
    let filtered = mockReservations;
    if (params.date) filtered = filtered.filter(r => r.date === params.date);
    if (params.status) filtered = filtered.filter(r => r.status === params.status);
    if (params.tableId) filtered = filtered.filter(r => r.tables.some(t => t.id === parseInt(params.tableId!)));
    if (params.customerId) filtered = filtered.filter(r => r.customer.id === parseInt(params.customerId!));
    return HttpResponse.json(paginate(filtered, params));
  }),

  http.get('/admin/reservations/:id', ({ params }) => {
    const reservation = mockReservations.find(r => r.id === parseInt(params.id as string));
    if (!reservation) return problemDetails(404, 'NOT_FOUND', 'Reserva no encontrada');
    return HttpResponse.json(reservation);
  }),

  http.post('/admin/reservations', async ({ request }) => {
    const body = await request.json();
    const newReservation = { id: mockReservations.length + 1, code: `RES-${String(mockReservations.length + 1).padStart(3, '0')}`, ...body, version: 1, createdAt: new Date().toISOString(), updatedAt: new Date().toISOString() };
    mockReservations.push(newReservation);
    return HttpResponse.json(newReservation, { status: 201 });
  }),

  http.put('/admin/reservations/:id', async ({ params, request }) => {
    const idx = mockReservations.findIndex(r => r.id === parseInt(params.id as string));
    if (idx === -1) return problemDetails(404, 'NOT_FOUND', 'Reserva no encontrada');
    const body = await request.json();
    mockReservations[idx] = { ...mockReservations[idx], ...body, updatedAt: new Date().toISOString() };
    return HttpResponse.json(mockReservations[idx]);
  }),

  http.patch('/admin/reservations/:id/status', async ({ params, request }) => {
    const idx = mockReservations.findIndex(r => r.id === parseInt(params.id as string));
    if (idx === -1) return problemDetails(404, 'NOT_FOUND', 'Reserva no encontrada');
    const body = await request.json() as { status: string };
    mockReservations[idx] = { ...mockReservations[idx], status: body.status as any, updatedAt: new Date().toISOString() };
    return HttpResponse.json(mockReservations[idx]);
  }),

  http.get('/admin/customers', ({ request }) => {
    const url = new URL(request.url);
    const params = Object.fromEntries(url.searchParams) as PaginationParams & SearchFilters;
    return HttpResponse.json(paginate(mockCustomers, params));
  }),

  // ----------------------------------------
  // ORDERS
  // ----------------------------------------
  http.get('/admin/orders', ({ request }) => {
    const url = new URL(request.url);
    const params = Object.fromEntries(url.searchParams) as PaginationParams & SearchFilters & { status?: string; channel?: string; tableId?: string; businessDate?: string };
    let filtered = mockOrders;
    if (params.status) filtered = filtered.filter(o => o.status === params.status);
    if (params.channel) filtered = filtered.filter(o => o.channel === params.channel);
    if (params.tableId) filtered = filtered.filter(o => o.tableId === parseInt(params.tableId!));
    if (params.businessDate) filtered = filtered.filter(o => o.businessDate === params.businessDate);
    return HttpResponse.json(paginate(filtered, params));
  }),

  http.get('/admin/orders/:id', ({ params }) => {
    const order = mockOrders.find(o => o.id === parseInt(params.id as string));
    if (!order) return problemDetails(404, 'NOT_FOUND', 'Comanda no encontrada');
    return HttpResponse.json(order);
  }),

  http.post('/admin/orders', async ({ request }) => {
    const body = await request.json();
    const newOrder = {
      id: mockOrders.length + 1,
      ...body,
      status: 'OPEN',
      openedAt: new Date().toISOString(),
      subtotal: '0.00', tax: '0.00', tip: '0.00', total: '0.00',
      version: 1,
      items: [],
    };
    mockOrders.push(newOrder);
    return HttpResponse.json(newOrder, { status: 201 });
  }),

  http.post('/admin/orders/:id/items', async ({ params, request }) => {
    const order = mockOrders.find(o => o.id === parseInt(params.id as string));
    if (!order) return problemDetails(404, 'NOT_FOUND', 'Comanda no encontrada');
    const body = await request.json();
    const newItem = { id: order.items.length + 1, ...body, lineTotal: String(Math.round(parseFloat(body.price || '0') * body.quantity)) };
    order.items.push(newItem);
    // Recalculate totals
    const subtotal = order.items.reduce((sum, i) => sum + parseFloat(i.lineTotal), 0);
    order.subtotal = subtotal.toFixed(2);
    order.tax = (subtotal * 0.18).toFixed(2);
    order.tip = (subtotal * 0.10).toFixed(2);
    order.total = (subtotal + parseFloat(order.tax) + parseFloat(order.tip)).toFixed(2);
    return HttpResponse.json(newItem, { status: 201 });
  }),

  http.patch('/admin/orders/:orderId/items/:itemId', async ({ params, request }) => {
    const order = mockOrders.find(o => o.id === parseInt(params.orderId as string));
    if (!order) return problemDetails(404, 'NOT_FOUND', 'Comanda no encontrada');
    const item = order.items.find(i => i.id === parseInt(params.itemId as string));
    if (!item) return problemDetails(404, 'NOT_FOUND', 'Item no encontrado');
    const body = await request.json();
    Object.assign(item, body);
    item.lineTotal = String(Math.round(parseFloat(item.unitPrice) * item.quantity));
    return HttpResponse.json(item);
  }),

  http.delete('/admin/orders/:orderId/items/:itemId', ({ params }) => {
    const order = mockOrders.find(o => o.id === parseInt(params.orderId as string));
    if (!order) return problemDetails(404, 'NOT_FOUND', 'Comanda no encontrada');
    const idx = order.items.findIndex(i => i.id === parseInt(params.itemId as string));
    if (idx === -1) return problemDetails(404, 'NOT_FOUND', 'Item no encontrado');
    order.items.splice(idx, 1);
    return new HttpResponse(null, { status: 204 });
  }),

  http.post('/admin/orders/:id/close', ({ params }) => {
    const idx = mockOrders.findIndex(o => o.id === parseInt(params.id as string));
    if (idx === -1) return problemDetails(404, 'NOT_FOUND', 'Comanda no encontrada');
    mockOrders[idx] = { ...mockOrders[idx], status: 'CLOSED', closedAt: new Date().toISOString() };
    return HttpResponse.json(mockOrders[idx]);
  }),

  http.post('/admin/orders/:id/cancel', async ({ params, request }) => {
    const idx = mockOrders.findIndex(o => o.id === parseInt(params.id as string));
    if (idx === -1) return problemDetails(404, 'NOT_FOUND', 'Comanda no encontrada');
    const body = await request.json() as { reason: string };
    mockOrders[idx] = { ...mockOrders[idx], status: 'CANCELLED', closedAt: new Date().toISOString() };
    return HttpResponse.json(mockOrders[idx]);
  }),

  // ----------------------------------------
  // REPORTS
  // ----------------------------------------
  http.get('/admin/reports/top-dishes', () => HttpResponse.json(mockReports.topDishes)),
  http.get('/admin/reports/revenue', () => HttpResponse.json(mockReports.revenue)),
  http.get('/admin/reports/summary', () => HttpResponse.json(mockReports.summary)),
  http.get('/admin/reports/occupancy', () => HttpResponse.json(mockReports.occupancy)),
  http.get('/admin/reports/reservations', () => HttpResponse.json(mockReports.reservations)),

  // ----------------------------------------
  // ADMIN USERS
  // ----------------------------------------
  http.get('/admin/users', ({ request }) => {
    const url = new URL(request.url);
    const params = Object.fromEntries(url.searchParams) as PaginationParams & SearchFilters & { role?: string; enabled?: boolean };
    let filtered = mockUsers;
    if (params.role) filtered = filtered.filter(u => u.roles.includes(params.role as any));
    if (params.enabled !== undefined) filtered = filtered.filter(u => u.enabled === params.enabled);
    return HttpResponse.json(paginate(filtered, params));
  }),

  http.post('/admin/users', async ({ request }) => {
    const body = await request.json();
    const newUser = { id: mockUsers.length + 1, ...body, version: 1, createdAt: new Date().toISOString(), updatedAt: new Date().toISOString() };
    mockUsers.push(newUser);
    return HttpResponse.json(newUser, { status: 201 });
  }),

  http.patch('/admin/users/:id', async ({ params, request }) => {
    const idx = mockUsers.findIndex(u => u.id === parseInt(params.id as string));
    if (idx === -1) return problemDetails(404, 'NOT_FOUND', 'Usuario no encontrado');
    const body = await request.json();
    mockUsers[idx] = { ...mockUsers[idx], ...body, updatedAt: new Date().toISOString() };
    return HttpResponse.json(mockUsers[idx]);
  }),

  http.delete('/admin/users/:id', ({ params }) => {
    const idx = mockUsers.findIndex(u => u.id === parseInt(params.id as string));
    if (idx === -1) return problemDetails(404, 'NOT_FOUND', 'Usuario no encontrado');
    if (mockUsers[idx].roles.includes('ADMIN') && mockUsers.filter(u => u.roles.includes('ADMIN')).length <= 1) {
      return problemDetails(409, 'LAST_ADMIN_PROTECTED', 'No se puede eliminar el último administrador');
    }
    mockUsers.splice(idx, 1);
    return new HttpResponse(null, { status: 204 });
  }),

  http.get('/admin/roles', () => HttpResponse.json(['ADMIN', 'MANAGER', 'HOST', 'WAITER'])),

  // ----------------------------------------
  // SETTINGS
  // ----------------------------------------
  http.get('/admin/settings', () => HttpResponse.json({
    restaurantName: 'Bistro 360',
    timezone: 'America/Santo_Domingo',
    currency: 'DOP',
    operatingHours: { open: '12:00', close: '23:00' },
    reservationHoldMinutes: 15,
    maxPartySize: 20,
    taxRate: 0.18,
    tipRate: 0.10,
    version: 1,
  })),

  http.put('/admin/settings', async ({ request }) => {
    const body = await request.json();
    return HttpResponse.json({ ...body, version: 2 });
  }),

  // ----------------------------------------
  // AUDIT
  // ----------------------------------------
  http.get('/admin/audit', ({ request }) => {
    const url = new URL(request.url);
    const params = Object.fromEntries(url.searchParams) as PaginationParams & SearchFilters;
    return HttpResponse.json(paginate(mockAuditLogs, params));
  }),

  // ----------------------------------------
  // DINING - TABLES
  // ----------------------------------------
  http.get('/admin/tables', ({ request }) => {
    const url = new URL(request.url);
    const params = Object.fromEntries(url.searchParams) as PaginationParams & SearchFilters & { zone?: string; status?: string };
    let filtered = mockTables;
    if (params.zone) filtered = filtered.filter(t => t.zone === params.zone);
    if (params.status) filtered = filtered.filter(t => t.status === params.status);
    return HttpResponse.json(paginate(filtered, params));
  }),

  // Default delay para simular latencia real
] satisfies Array<ReturnType<typeof http.get> | ReturnType<typeof http.post> | ReturnType<typeof http.put> | ReturnType<typeof http.patch> | ReturnType<typeof http.delete>>;

// Añadir delay a todos los handlers
handlers.forEach(h => {
  if ('handler' in h) {
    const original = h.handler;
    h.handler = async (...args) => {
      await delay(100); // 100ms simulado
      return original(...args);
    };
  }
});

export { problemDetails };