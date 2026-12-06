import { Outlet } from 'react-router-dom';
import { useLocation } from 'react-router-dom';
import { Sidebar } from '@/features/common/components/ui/Sidebar';
import { TopBar } from '@/features/common/components/ui/TopBar';
import { useAuthState } from '@/features/auth/context';
import { DashboardIcon, CalendarMonthIcon, TableRestaurantIcon, MenuBookIcon, BarChartIcon, SettingsIcon, ReceiptIcon, GroupIcon, TuneIcon } from '@/features/common/components/ui/Icon';

const navigation = [
  { href: '/admin/dashboard', label: 'Dashboard', icon: <DashboardIcon />, roles: ['ADMIN', 'MANAGER'] },
  { href: '/admin/reservations-planning', label: 'Reservaciones', icon: <CalendarMonthIcon />, roles: ['ADMIN', 'MANAGER', 'HOST'] },
  { href: '/admin/operations-tables', label: 'Operaciones', icon: <TableRestaurantIcon />, roles: ['ADMIN', 'MANAGER', 'HOST'] },
  { href: '/admin/menu-recipes', label: 'Menú', icon: <MenuBookIcon />, roles: ['ADMIN', 'MANAGER'] },
  { href: '/admin/reports-sales', label: 'Reportes', icon: <BarChartIcon />, roles: ['ADMIN', 'MANAGER'] },
  { href: '/admin/admin-roles', label: 'Administración', icon: <SettingsIcon />, roles: ['ADMIN'] },
  { href: '/admin/orders', label: 'Comandas', icon: <ReceiptIcon />, roles: ['ADMIN', 'MANAGER'] },
  { href: '/admin/clients', label: 'Clientes', icon: <GroupIcon />, roles: ['ADMIN', 'MANAGER'] },
  { href: '/admin/settings', label: 'Configuración', icon: <TuneIcon />, roles: ['ADMIN', 'MANAGER'] },
];

export function AdminLayout() {
  const location = useLocation();
  const { roles } = useAuthState((s) => ({ roles: s.roles }));
  const allowedNav = navigation.filter((n) => n.roles.some((r) => roles.includes(r)));

  return (
    <div className="flex min-h-screen bg-neutral-cream">
      <Sidebar
        items={allowedNav}
        activeHref={location.pathname}
        onNavigate={(href) => window.location.href = href}
      />
      <div className="flex-1 flex flex-col overflow-hidden">
        <TopBar title="Bistro 360" subtitle="Admin Panel" user={{ name: 'Usuario', roles }} />
        <main className="flex-1 overflow-auto p-4 md:p-6 lg:p-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
}