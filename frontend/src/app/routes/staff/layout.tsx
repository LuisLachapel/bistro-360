import { Outlet } from 'react-router-dom';
import { useLocation } from 'react-router-dom';
import { TopBar } from '@/features/common/components/ui/TopBar';
import { BottomNav, staffBottomNavItems } from '@/features/common/components/ui/BottomNav';

export function StaffLayout() {
  const location = useLocation();
  const isReservationsActive = location.pathname.startsWith('/staff/shift-reservations');
  const isLiveOrdersActive = location.pathname.startsWith('/staff/live-orders');
  const isTablesActive = location.pathname.startsWith('/staff/tables');

  return (
    <div className="flex flex-col min-h-screen bg-neutral-cream">
      <TopBar title="Bistro 360" subtitle="TURNO CENA • EN VIVO" />
      <Outlet />
      <BottomNav
        items={staffBottomNavItems}
        activeTab={isReservationsActive ? 'reservations' : isLiveOrdersActive ? 'orders' : isTablesActive ? 'tables' : 'menu'}
        onTabChange={(tab) => {
          const paths = {
            tables: '/staff/tables',
            orders: '/staff/live-orders',
            reservations: '/staff/shift-reservations',
            menu: '/staff/menu',
          };
          window.location.href = paths[tab as keyof typeof paths];
        }}
      />
    </div>
  );
}