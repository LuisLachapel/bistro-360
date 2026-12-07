import { createBrowserRouter, Navigate } from 'react-router-dom';
import { lazy, Suspense } from 'react';
import { useAuth } from '@/features/auth/context';
import Root from './root';

// Lazy loading para code splitting
const Login = lazy(() => import('./auth/login').then((m) => ({ default: m.Login })));
const Forbidden = lazy(() => import('./forbidden').then((m) => ({ default: m.Forbidden })));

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

/**
 * Componente wrapper que protege rutas por autenticación y roles
 */
function RequireAuth({ children, requiredRoles }: { children: React.ReactNode; requiredRoles?: string[] }) {
  const { state } = useAuth();

  // Si aún se está hidratando, mostrar loading
  if (state.isHydrating) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary" />
      </div>
    );
  }

  // Si no autenticado, redirigir a login
  if (!state.isAuthenticated) {
    return <Navigate to={`/auth/login?redirect=${encodeURIComponent(window.location.pathname)}`} replace />;
  }

  // Si hay roles requeridos y el usuario no los tiene
  if (requiredRoles && requiredRoles.length > 0) {
    const hasRequiredRole = state.user?.roles.some((r: string) => requiredRoles.includes(r));
    if (!hasRequiredRole) {
      return <Navigate to="/forbidden" replace />;
    }
  }

  return <>{children}</>;
}

function LoadingFallback() {
  return (
    <div className="min-h-screen flex items-center justify-center">
      <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary" />
    </div>
  );
}

// Wrapper para lazy components con Suspense
function WithSuspense({ children }: { children: React.ReactNode }) {
  return <Suspense fallback={<LoadingFallback />}>{children}</Suspense>;
}

function createProtectedRoute(element: React.ReactNode, requiredRoles?: string[]) {
  return (
    <RequireAuth requiredRoles={requiredRoles}>
      <WithSuspense>{element}</WithSuspense>
    </RequireAuth>
  );
}

export const router = createBrowserRouter([
  {
    path: '/',
    element: <Root />,
    children: [
      { index: true, element: <Navigate to="/auth/login" replace /> },

      // Auth - público
      { path: 'auth/login', element: <Login /> },
      { path: 'forbidden', element: <Forbidden /> },

      // Client (Guest) - público
      {
        path: 'client',
        element: (
          <Suspense fallback={<LoadingFallback />}>
            <ClientLayout />
          </Suspense>
        ),
        children: [
          { index: true, element: <Navigate to="home" replace /> },
          { path: 'home', element: <WithSuspense><ClientHome /></WithSuspense> },
          { path: 'menu', element: <WithSuspense><ClientMenu /></WithSuspense> },
          { path: 'reservations', element: <WithSuspense><ClientReservations /></WithSuspense> },
          { path: 'voucher', element: <WithSuspense><ClientVoucher /></WithSuspense> },
          { path: 'lookup', element: <WithSuspense><ClientLookup /></WithSuspense> },
        ],
      },

      // Staff (WAITER, HOST, ADMIN, MANAGER)
      {
        path: 'staff',
        element: <Suspense fallback={<LoadingFallback />}><StaffLayout /></Suspense>,
        children: [
          { path: 'shift-reservations', element: createProtectedRoute(<ShiftReservations />, ['WAITER', 'HOST', 'ADMIN', 'MANAGER']) },
          { path: 'table-detail/:id', element: createProtectedRoute(<TableDetail />, ['WAITER', 'HOST', 'ADMIN', 'MANAGER']) },
          { path: 'live-orders', element: createProtectedRoute(<LiveOrders />, ['WAITER', 'HOST', 'ADMIN', 'MANAGER']) },
          { path: 'checkout', element: createProtectedRoute(<Checkout />, ['WAITER', 'HOST', 'ADMIN', 'MANAGER']) },
          { path: 'ticket', element: createProtectedRoute(<Ticket />, ['WAITER', 'HOST', 'ADMIN', 'MANAGER']) },
          { path: 'cash-register', element: createProtectedRoute(<CashRegister />, ['WAITER', 'HOST', 'ADMIN', 'MANAGER']) },
          { path: 'tables', element: createProtectedRoute(<Tables />, ['WAITER', 'HOST', 'ADMIN', 'MANAGER']) },
          { path: 'menu', element: createProtectedRoute(<StaffMenu />, ['WAITER', 'HOST', 'ADMIN', 'MANAGER']) },
        ],
      },

      // Admin/Manager (ADMIN, MANAGER)
      {
        path: 'admin',
        element: <Suspense fallback={<LoadingFallback />}><AdminLayout /></Suspense>,
        children: [
          { path: 'dashboard', element: createProtectedRoute(<Dashboard />, ['ADMIN', 'MANAGER']) },
          { path: 'reservations-planning', element: createProtectedRoute(<ReservationsPlanning />, ['ADMIN', 'MANAGER']) },
          { path: 'operations-tables', element: createProtectedRoute(<OperationsTables />, ['ADMIN', 'MANAGER']) },
          { path: 'menu-recipes', element: createProtectedRoute(<MenuRecipes />, ['ADMIN', 'MANAGER']) },
          { path: 'reports-sales', element: createProtectedRoute(<ReportsSales />, ['ADMIN', 'MANAGER']) },
          { path: 'admin-roles', element: createProtectedRoute(<AdminRoles />, ['ADMIN', 'MANAGER']) },
          { path: 'orders', element: createProtectedRoute(<AdminOrders />, ['ADMIN', 'MANAGER']) },
          { path: 'clients', element: createProtectedRoute(<AdminClients />, ['ADMIN', 'MANAGER']) },
          { path: 'settings', element: createProtectedRoute(<AdminSettings />, ['ADMIN', 'MANAGER']) },
        ],
      },

      // Solo ADMIN
      {
        path: 'admin/audit',
        element: createProtectedRoute(<Audit />, ['ADMIN']),
      },

      // Pública: consulta de reserva por código
      { path: 'reservations/lookup', element: <WithSuspense><ClientLookup /></WithSuspense> },
    ],
  },
]);