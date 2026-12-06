import { type SVGAttributes } from 'react';

interface IconProps extends SVGAttributes<SVGSVGElement> {
  name: string;
}

export function Icon({ name, className = 'h-5 w-5', ...props }: IconProps) {
  return (
    <svg
      className={className}
      aria-hidden="true"
      {...props}
    >
      <use href={`/icons.svg#${name}`} />
    </svg>
  );
}

export const MailIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="mail" {...props} />;
export const LockIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="lock" {...props} />;
export const EyeIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="visibility" {...props} />;
export const EyeOffIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="visibility_off" {...props} />;
export const ArrowForwardIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="arrow_forward" {...props} />;
export const ChevronRightIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="chevron_right" {...props} />;
export const XIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="close" {...props} />;
export const CheckIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="check" {...props} />;
export const MenuIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="menu" {...props} />;
export const HomeIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="home" {...props} />;
export const MenuBookIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="menu_book" {...props} />;
export const CalendarMonthIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="calendar_month" {...props} />;
export const TableRestaurantIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="table_restaurant" {...props} />;
export const ReceiptIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="receipt_long" {...props} />;
export const SettingsIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="settings" {...props} />;
export const PersonIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="person" {...props} />;
export const GroupIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="group" {...props} />;
export const DashboardIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="dashboard" {...props} />;
export const FilterIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="filter_list" {...props} />;
export const TuneIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="tune" {...props} />;
export const LogoutIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="logout" {...props} />;
export const AlertCircleIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="error" {...props} />;
export const RefreshCwIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="refresh" {...props} />;
export const BarChartIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="bar_chart" {...props} />;
export const SearchIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="search" {...props} />;
export const InboxIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="inbox" {...props} />;
export const ChevronLeftIcon = (props?: Omit<IconProps, 'name'>) => <Icon name="chevron_left" {...props} />;