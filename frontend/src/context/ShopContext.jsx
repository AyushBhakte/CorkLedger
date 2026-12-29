import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import api from '../api/client';
import { useAuth } from './AuthContext';

const ShopContext = createContext({ shopName: 'CorkLedger', shopAddress: '', updateShopInfo: () => {} });

export function ShopProvider({ children }) {
  const { user } = useAuth();
  const [shopName, setShopName] = useState('CorkLedger');
  const [shopAddress, setShopAddress] = useState('');

  const applyShop = useCallback((name, address = '') => {
    const cleanName = (name || '').trim() || 'CorkLedger';
    setShopName(cleanName);
    setShopAddress(address || '');
    document.title = cleanName === 'CorkLedger'
      ? 'CorkLedger — Wine & Beer Billing'
      : `${cleanName} — CorkLedger`;
  }, []);

  const loadShopInfo = useCallback(async () => {
    try {
      const res = await api.get('/public/shop-info');
      applyShop(res.data.shopName, res.data.address);
      return;
    } catch {
      // Fallback for already-running backend before restart
    }

    if (user) {
      try {
        const res = await api.get('/seller/settings');
        applyShop(res.data.shopName, res.data.address);
      } catch {
        // Ignore gracefully
      }
    }
  }, [applyShop, user]);

  useEffect(() => {
    loadShopInfo();
  }, [loadShopInfo]);

  return (
    <ShopContext.Provider value={{ shopName, shopAddress, updateShopInfo: applyShop, refreshShopInfo: loadShopInfo }}>
      {children}
    </ShopContext.Provider>
  );
}

export function useShop() {
  return useContext(ShopContext);
}
