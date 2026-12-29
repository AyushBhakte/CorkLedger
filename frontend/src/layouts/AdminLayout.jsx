import { useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Boxes,
  LayoutDashboard,
  LogOut,
  Menu,
  Package,
  QrCode,
  RotateCcw,
  ScanLine,
  Settings,
  ShoppingBag,
  Tag,
  Users,
  Wallet,
  Wine,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useShop } from '../context/ShopContext';

const ADMIN_NAV = [
  { to: '/admin', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/admin/brands', label: 'Brands', icon: Tag },
  { to: '/admin/products', label: 'Products', icon: Package },
  { to: '/admin/bottles', label: 'Bottles & QR', icon: QrCode },
  { to: '/admin/inventory', label: 'Inventory', icon: Boxes },
  { to: '/admin/purchases', label: 'Purchases', icon: ShoppingBag },
  { to: '/admin/pos', label: 'Scan & Bill (POS)', icon: ScanLine },
  { to: '/admin/returns', label: 'Returns & Cancels', icon: RotateCcw },
  { to: '/admin/day-closing', label: 'Day Closing', icon: Wallet },
  { to: '/admin/reports', label: 'Sales & Reports', icon: BarChart3 },
  { to: '/admin/sellers', label: 'Sellers', icon: Users },
  { to: '/admin/settings', label: 'Shop Settings', icon: Settings },
];

export default function AdminLayout() {
  const { user, logout } = useAuth();
  const { shopName } = useShop();
  const navigate = useNavigate();
  const location = useLocation();
  const [menuOpen, setMenuOpen] = useState(false);

  const currentItem =
    ADMIN_NAV.find((item) => (item.end ? location.pathname === item.to : location.pathname.startsWith(item.to))) ||
    ADMIN_NAV[0];

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="app-shell">
      <div className={`sidebar-overlay ${menuOpen ? 'open' : ''}`} onClick={() => setMenuOpen(false)} />
      <aside className={`sidebar ${menuOpen ? 'open' : ''}`}>
        <div className="sidebar-brand">
          <div className="sidebar-brand-mark">
            <Wine size={18} />
          </div>
          <div>
            <div className="sidebar-brand-title">{shopName}</div>
            <div className="sidebar-brand-sub">CorkLedger · Admin</div>
          </div>
        </div>
        <nav className="sidebar-nav">
          {ADMIN_NAV.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                className={({ isActive }) => `sidebar-link ${isActive ? 'active' : ''}`}
                onClick={() => setMenuOpen(false)}
              >
                <Icon size={17} />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>
        <div className="sidebar-footer">
          <div className="sidebar-user">
            <span className="sidebar-user-name">{user?.fullName}</span>
            <span className="sidebar-user-role">Owner · ADMIN</span>
          </div>
          <button type="button" className="sidebar-logout" onClick={handleLogout}>
            <LogOut size={15} />
            Sign Out
          </button>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="mobile-menu-btn"
              onClick={() => setMenuOpen(true)}
              aria-label="Open menu"
            >
              <Menu size={18} />
            </button>
            <h1 className="topbar-title">{currentItem.label}</h1>
          </div>
          <span className="badge badge-neutral">INR · MRP Tax-Inclusive</span>
        </header>
        <main key={location.pathname} className="page-content page-enter">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
