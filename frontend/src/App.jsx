import { Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ShopProvider } from './context/ShopContext';
import { ToastProvider } from './context/ToastContext';
import { LoadingSpinner } from './components/CommonUI';
import { usePointerEffects } from './components/motion';
import LoginPage from './pages/LoginPage';
import AdminLayout from './layouts/AdminLayout';
import SellerLayout from './layouts/SellerLayout';
import AdminDashboardPage from './pages/admin/AdminDashboardPage';
import AdminBrandsPage from './pages/admin/AdminBrandsPage';
import AdminProductsPage from './pages/admin/AdminProductsPage';
import AdminBottlesPage from './pages/admin/AdminBottlesPage';
import AdminInventoryPage from './pages/admin/AdminInventoryPage';
import AdminPurchasesPage from './pages/admin/AdminPurchasesPage';
import AdminReturnsPage from './pages/admin/AdminReturnsPage';
import AdminDayClosingPage from './pages/admin/AdminDayClosingPage';
import AdminReportsPage from './pages/admin/AdminReportsPage';
import AdminSellersPage from './pages/admin/AdminSellersPage';
import AdminSettingsPage from './pages/admin/AdminSettingsPage';
import SellerDashboardPage from './pages/seller/SellerDashboardPage';
import SellerScanBillingPage from './pages/seller/SellerScanBillingPage';
import SellerInventoryPage from './pages/seller/SellerInventoryPage';
import SellerSalesPage from './pages/seller/SellerSalesPage';

function RoleRoute({ allowedRoles, children }) {
  const { user, loading } = useAuth();
  if (loading) return <LoadingSpinner label="Verifying session..." />;
  if (!user) return <Navigate to="/login" replace />;
  if (!allowedRoles.includes(user.role)) {
    return <Navigate to={user.role === 'ADMIN' ? '/admin' : '/seller'} replace />;
  }
  return children;
}

function HomeRedirect() {
  const { user, loading } = useAuth();
  if (loading) return <LoadingSpinner />;
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={user.role === 'ADMIN' ? '/admin' : '/seller'} replace />;
}

export default function App() {
  usePointerEffects();
  return (
    <AuthProvider>
      <ShopProvider>
        <ToastProvider>
          <Routes>
          <Route path="/login" element={<LoginPage defaultPanel="ADMIN" />} />
          <Route path="/login/admin" element={<LoginPage defaultPanel="ADMIN" />} />
          <Route path="/login/seller" element={<LoginPage defaultPanel="SELLER" />} />
          <Route path="/" element={<HomeRedirect />} />

          <Route
            path="/admin"
            element={
              <RoleRoute allowedRoles={['ADMIN']}>
                <AdminLayout />
              </RoleRoute>
            }
          >
            <Route index element={<AdminDashboardPage />} />
            <Route path="brands" element={<AdminBrandsPage />} />
            <Route path="products" element={<AdminProductsPage />} />
            <Route path="bottles" element={<AdminBottlesPage />} />
            <Route path="inventory" element={<AdminInventoryPage />} />
            <Route path="purchases" element={<AdminPurchasesPage />} />
            <Route path="returns" element={<AdminReturnsPage />} />
            <Route path="day-closing" element={<AdminDayClosingPage />} />
            <Route path="pos" element={<SellerScanBillingPage />} />
            <Route path="reports" element={<AdminReportsPage />} />
            <Route path="sellers" element={<AdminSellersPage />} />
            <Route path="settings" element={<AdminSettingsPage />} />
          </Route>

          <Route
            path="/seller"
            element={
              <RoleRoute allowedRoles={['SELLER', 'ADMIN']}>
                <SellerLayout />
              </RoleRoute>
            }
          >
            <Route index element={<SellerDashboardPage />} />
            <Route path="scan" element={<SellerScanBillingPage />} />
            <Route path="inventory" element={<SellerInventoryPage />} />
            <Route path="sales" element={<SellerSalesPage />} />
          </Route>

          <Route path="*" element={<HomeRedirect />} />
          </Routes>
        </ToastProvider>
      </ShopProvider>
    </AuthProvider>
  );
}
