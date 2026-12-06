import { createBrowserRouter, redirect, Navigate } from 'react-router-dom';
import { lazy } from 'react';
import Root from './root';
import { useAuth } from '@/features/auth/context';

// Lazy loading para code splitting
const Login = lazy(() => import('./auth/login').then((m) => ({ default: m.Login })));
const ClientLayout = lazy(() => import('./client/layout').then((m) => ({ default: m.ClientLayout })));
const ClientHome = lazy(() => import('./client/home').then((m) => ({ default: m.ClientHome })));
const ClientMenu = lazy(() => import('./client/menu').then((m) => ({ default: m.ClientMenu })));
const ClientReservations = lazy(() => import('./client/reservations').then((m) => ({ default: m.ClientReservations })));
const ClientVoucher = lazy(() => import('./client/voucher').then((m) => ({ default: m.ClientVoucher })));
const ClientLookup = lazy(() => import('./client/lookup').then((m) => ({ default: m.ClientLookup })));

const StaffLayout = lazy(() => import('./staff/layout').then((m) => ({ default: m.StaffLayout })));
const ShiftReservations = lazy(() => import('./staff/shift-reservations').then((m) => ({ default: m.ShiftReservations })));
const TableDetail = lazy(() => import('./staff/table-detail').then((m) => ({ default: m.TableDetail })));
const LiveOrders = lazy(() => import('./staff/live-orders').then((m) => ({ default: m.LiveOrders })));
const Checkout = lazy(() => import('./staff/checkout').then((m) => ({ default: m.Checkout })));
const Ticket = lazy(() => import('./staff/ticket').then((m) => ({ default: m.Ticket })));
const CashRegister = lazy(() => import('./staff/cash-register').then((m) => ({ default: m.CashRegister })));
const Tables = lazy(() => import('./staff/tables').then((m) => ({ default: m.Tables })));
const StaffMenu = lazy(() => import('./staff/menu').then((m) => ({ default: m.StaffMenu })));

const AdminLayout = lazy(() => import('./admin/layout').then((m) => ({ default: m.AdminLayout })));
const Dashboard = lazy(() => import('./admin/dashboard').then((m) => ({ default: m.Dashboard })));
const ReservationsPlanning = lazy(() => import('./admin/reservations-planning').then((m) => ({ default: m.ReservationsPlanning })));
const OperationsTables = lazy(() => import('./admin/operations-tables').then((m) => ({ default: m.OperationsTables })));
const MenuRecipes = lazy(() => import('./admin/menu-recipes').then((m) => ({ default: m.MenuRecipes })));
const ReportsSales = lazy(() => import('./admin/reports-sales').then((m) => ({ default: m.ReportsSales })));
const AdminRoles = lazy(() => import('./admin/admin-roles').then((m) => ({ default: m.AdminRoles })));
const Audit = lazy(() => import('./admin/audit').then((m) => ({ default: m.Audit })));
const AdminOrders = lazy(() => import('./admin/orders').then((m) => ({ default: m.AdminOrders })));
const AdminClients = lazy(() => import('./admin/clients').then((m) => ({ default: m.AdminClients })));
const AdminSettings = lazy(() => import('./admin/settings').then((m) => ({ default: m.AdminSettings })));

// Guards
function requireAuth() {
  const { state } = useAuth();
  if (!state.isAuthenticated) {
    throw redirect(`/auth/login?redirect=${encodeURIComponent(window.location.pathname)}`);
  }
}

function requireRoles(...allowed: string[]) {
  requireAuth();
  const { state } = useAuth();
  if (!state.roles.some((r) => allowed.includes(r))) {
    throw redirect('/403');
  }
}

export const router = createBrowserRouter([
  {
    path: '/',
    element: <Root />,
    children: [
      { index: true, element: <Navigate to="/auth/login" replace /> },

      // Auth
      { path: 'auth/login', element: <Login /> },

      // Client (Guest)
      {
        path: 'client',
        element: <ClientLayout />,
        children: [
          { index: true, element: <Navigate to="home" replace /> },
          { path: 'home', element: <ClientHome /> },
          { path: 'menu', element: <ClientMenu /> },
          { path: 'reservations', element: <ClientReservations /> },
          { path: 'voucher', element: <ClientVoucher /> },
          { path: 'lookup', element: <ClientLookup /> },
        ],
      },

      // Staff (WAITER, HOST, ADMIN, MANAGER)
      {
        path: 'staff',
        element: <StaffLayout />,
        loader: () => requireRoles('WAITER', 'HOST', 'ADMIN', 'MANAGER'),
        children: [
          { path: 'shift-reservations', element: <ShiftReservations /> },
          { path: 'table-detail/:id', element: <TableDetail /> },
          { path: 'live-orders', element: <LiveOrders /> },
          { path: 'checkout', element: <Checkout /> },
          { path: 'ticket', element: <Ticket /> },
          { path: 'cash-register', element: <CashRegister /> },
          { path: 'tables', element: <Tables /> },
          { path: 'menu', element: <StaffMenu /> },
        ],
      },

      // Admin/Manager (ADMIN, MANAGER)
      {
        path: 'admin',
        element: <AdminLayout />,
        loader: () => requireRoles('ADMIN', 'MANAGER'),
        children: [
          { path: 'dashboard', element: <Dashboard /> },
          { path: 'reservations-planning', element: <ReservationsPlanning /> },
          { path: 'operations-tables', element: <OperationsTables /> },
          { path: 'menu-recipes', element: <MenuRecipes /> },
          { path: 'reports-sales', element: <ReportsSales /> },
          { path: 'admin-roles', element: <AdminRoles /> },
          { path: 'orders', element: <AdminOrders /> },
          { path: 'clients', element: <AdminClients /> },
          { path: 'settings', element: <AdminSettings /> },
        ],
      },

      // Solo ADMIN
      {
        path: 'admin/audit',
        element: <Audit />,
        loader: () => requireRoles('ADMIN'),
      },

      // Pública: consulta de reserva por código
      { path: 'reservations/lookup', element: <ClientLookup /> },
    ],
  },
]);