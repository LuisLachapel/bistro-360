import { Outlet } from 'react-router-dom';
import { BottomNav, clientBottomNavItems } from '@/features/common/components/ui/BottomNav';
import { useLocation } from 'react-router-dom';

export function ClientLayout() {
  const location = useLocation();
  const isMenuActive = location.pathname.startsWith('/client/menu');
  const isReservationsActive = location.pathname.startsWith('/client/reservations');

  return (
    <div className="flex flex-col min-h-screen bg-neutral-cream">
      <Outlet />
      <BottomNav
        items={clientBottomNavItems}
        activeTab={isMenuActive ? 'menu' : isReservationsActive ? 'reservations' : 'home'}
        onTabChange={(tab) => {
          const paths = { home: '/client/home', menu: '/client/menu', reservations: '/client/reservations' };
          window.location.href = paths[tab as keyof typeof paths];
        }}
      />
    </div>
  );
}