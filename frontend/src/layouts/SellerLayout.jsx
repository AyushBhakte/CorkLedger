import { useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { Boxes, LayoutDashboard, LogOut, Menu, ReceiptText, ScanLine, Wine } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useShop } from '../context/ShopContext';

const SELLER_NAV = [
  { to: '/seller', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/seller/scan', label: 'Scan & Bill', icon: ScanLine },
  { to: '/seller/inventory', label: 'Available Stock', icon: Boxes },
  { to: '/seller/sales', label: 'My Sales', icon: ReceiptText },
];

export default function SellerLayout() {
  const { user, logout } = useAuth();
  const { shopName } = useShop();
  const navigate = useNavigate();
  const location = useLocation();
  const [menuOpen, setMenuOpen] = useState(false);

  const currentItem =
    SELLER_NAV.find((item) => (item.end ? location.pathname === item.to : location.pathname.startsWith(item.to))) ||
    SELLER_NAV[0];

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
            <div className="sidebar-brand-sub">CorkLedger · Counter</div>
          </div>
        </div>
        <nav className="sidebar-nav">
          {SELLER_NAV.map((item) => {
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
            <span className="sidebar-user-role">
              {user?.role === 'ADMIN' ? 'Owner · ADMIN' : 'Counter Staff · SELLER'}
            </span>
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
          <span className="badge badge-neutral">Read-Only Stock · MRP Billing</span>
        </header>
        <main key={location.pathname} className="page-content page-enter">
          {user?.role === 'ADMIN' && (
            <div className="notice notice-warning" style={{ marginBottom: 16, justifyContent: 'space-between', flexWrap: 'wrap' }}>
              <span>
                You are signed in as <strong>{user.fullName} (ADMIN)</strong>. Sales billed here are recorded under <strong>{user.fullName}</strong>.
              </span>
              <div className="btn-group">
                <button type="button" className="btn btn-secondary btn-sm" onClick={() => navigate('/admin')}>
                  Back to Admin Panel
                </button>
                <button type="button" className="btn btn-primary btn-sm" onClick={handleLogout}>
                  Sign Out for Seller Login
                </button>
              </div>
            </div>
          )}
          <Outlet />
        </main>
      </div>
    </div>
  );
}
