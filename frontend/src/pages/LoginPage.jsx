import { lazy, Suspense, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { KeyRound, ShieldCheck, Store, UserCheck, Wine, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useShop } from '../context/ShopContext';
import { useToast } from '../context/ToastContext';
import { GiantName } from '../components/motion';
import api, { getErrorMessage, IS_DEMO_MODE } from '../api/client';

// Loaded only here, so the 3D library never slows down the billing screens.
const Bottles3D = lazy(() => import('../components/Bottles3D'));

export default function LoginPage({ defaultPanel = 'ADMIN' }) {
  const { login, logout } = useAuth();
  const { shopName } = useShop();
  const toast = useToast();
  const navigate = useNavigate();

  const [panel, setPanel] = useState(defaultPanel === 'SELLER' ? 'SELLER' : 'ADMIN');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  // Forgot password modal state
  const [forgotOpen, setForgotOpen] = useState(false);
  const [resetEmail, setResetEmail] = useState('');
  const [recoveryCode, setRecoveryCode] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [resetError, setResetError] = useState('');
  const [resetSuccess, setResetSuccess] = useState('');
  const [resetting, setResetting] = useState(false);

  useEffect(() => {
    setPanel(defaultPanel === 'SELLER' ? 'SELLER' : 'ADMIN');
    setError('');
  }, [defaultPanel]);

  const isAdminPanel = panel === 'ADMIN';

  const switchPanel = (nextPanel) => {
    setPanel(nextPanel);
    setError('');
    navigate(nextPanel === 'ADMIN' ? '/login/admin' : '/login/seller', { replace: true });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const profile = await login(email.trim(), password);
      if (isAdminPanel && profile.role !== 'ADMIN') {
        logout();
        setPanel('SELLER');
        setError('This is a Seller account. Switched to Seller Panel — please sign in here.');
        return;
      }
      if (!isAdminPanel && profile.role === 'ADMIN') {
        logout();
        setPanel('ADMIN');
        setError('This is an Admin account (Shop Owner). Switched to Admin Panel — to record sales under a Seller\'s name, use that Seller\'s email and password on Seller Panel.');
        return;
      }
      navigate(profile.role === 'ADMIN' ? '/admin' : '/seller', { replace: true });
    } catch (err) {
      setError(getErrorMessage(err, 'Invalid email or password.'));
    } finally {
      setSubmitting(false);
    }
  };

  const openForgotModal = () => {
    setResetEmail(email.trim());
    setRecoveryCode('');
    setNewPassword('');
    setConfirmPassword('');
    setResetError('');
    setResetSuccess('');
    setForgotOpen(true);
  };

  const handleAdminReset = async (e) => {
    e.preventDefault();
    setResetError('');
    setResetSuccess('');
    if (newPassword !== confirmPassword) {
      setResetError('New password and confirm password do not match.');
      return;
    }
    setResetting(true);
    try {
      const res = await api.post('/auth/reset-admin-password', {
        email: resetEmail.trim(),
        recoveryCode: recoveryCode.trim(),
        newPassword,
      });
      setResetSuccess(res.data.message || 'Password reset successfully.');
      setEmail(resetEmail.trim());
      setPassword('');
      toast.success('Admin password updated. Sign in with your new password.');
    } catch (err) {
      setResetError(getErrorMessage(err, 'Could not reset password.'));
    } finally {
      setResetting(false);
    }
  };

  return (
    <div className="login-page">
      <header className="login-head">
        <strong>CorkLedger</strong>
        <span>{shopName && shopName !== 'CorkLedger' ? `${shopName} · Staff Login` : 'For shop staff only'}</span>
      </header>
      <GiantName name="CorkLedger" />
      <Suspense fallback={<div className="bottle-stage" />}>
        <Bottles3D name="CorkLedger" />
      </Suspense>
      <div className="login-tag">
        <h1>
          Scan the bottle.
          <br />
          Print the bill.
        </h1>
        <p>Every bottle counted by its own QR code.</p>
      </div>

      <div className="login-form-panel">
        <div className="login-card">
          <div className="panel-switch">
            <button
              type="button"
              className={`btn btn-sm ${isAdminPanel ? 'btn-primary' : 'btn-ghost'}`}
              onClick={() => switchPanel('ADMIN')}
            >
              <ShieldCheck size={14} /> Admin Panel
            </button>
            <button
              type="button"
              className={`btn btn-sm ${!isAdminPanel ? 'btn-primary' : 'btn-ghost'}`}
              onClick={() => switchPanel('SELLER')}
            >
              <Store size={14} /> Seller Panel
            </button>
          </div>

          <h2>{isAdminPanel ? 'Admin Panel Login' : 'Seller Panel Login'}</h2>
          <p className="subtitle">
            {isAdminPanel
              ? 'Sign in as Shop Owner to manage brands, products, QR stock, sellers & reports.'
              : 'Sign in as Counter Staff to scan bottle QR codes, bill customers & view your sales.'}
          </p>

          {error && (
            <div className="notice notice-error" style={{ marginBottom: 16 }}>
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            <div className="field">
              <label htmlFor="email">Email Address</label>
              <input
                id="email"
                type="email"
                className="input"
                placeholder={isAdminPanel ? 'admin@wineshop.local' : 'seller@wineshop.local'}
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
                autoFocus
              />
            </div>

            <div className="field">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <label htmlFor="password">Password</label>
                <button
                  type="button"
                  onClick={openForgotModal}
                  style={{
                    background: 'none',
                    border: 'none',
                    padding: 0,
                    color: 'var(--accent)',
                    fontSize: 12.5,
                    fontWeight: 600,
                    cursor: 'pointer',
                  }}
                >
                  Forgot password?
                </button>
              </div>
              <input
                id="password"
                type="password"
                className="input"
                placeholder="Enter your password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
            </div>

            <button
              type="submit"
              className="btn btn-primary"
              style={{ marginTop: 6, padding: '10px 14px' }}
              disabled={submitting}
            >
              {submitting
                ? 'Signing in...'
                : isAdminPanel
                ? 'Sign In to Admin Panel'
                : 'Sign In to Seller Panel'}
            </button>
          </form>

          {IS_DEMO_MODE && (
            <div
              style={{
                marginTop: 16,
                padding: '12px 14px',
                borderRadius: 'var(--radius-sm)',
                background: 'var(--bg-subtle)',
                border: '1px solid var(--border)',
                fontSize: 12.5,
              }}
            >
              <div style={{ fontWeight: 700, color: 'var(--accent)', marginBottom: 6 }}>
                Quick Preview Access
              </div>
              <div style={{ color: 'var(--text-secondary)', marginBottom: 8, lineHeight: 1.5 }}>
                {isAdminPanel
                  ? 'Owner: admin@wineshop.local / Admin@12345'
                  : 'Staff: seller@wineshop.local / Seller@123'}
              </div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => {
                    setEmail(isAdminPanel ? 'admin@wineshop.local' : 'seller@wineshop.local');
                    setPassword(isAdminPanel ? 'Admin@12345' : 'Seller@123');
                  }}
                >
                  {isAdminPanel ? 'Use Owner Account' : 'Use Staff Account'}
                </button>
                <button
                  type="button"
                  className="btn btn-ghost btn-sm"
                  onClick={async () => {
                    const mod = await import('../api/demoAdapter');
                    mod.resetDemoData();
                    toast.success('Sample data reset.');
                  }}
                >
                  Reset Sample Data
                </button>
              </div>
            </div>
          )}
        </div>
      </div>

      {forgotOpen && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal" style={{ maxWidth: 460 }}>
            <div className="modal-header">
              <h3 style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <KeyRound size={17} />
                {isAdminPanel ? 'Reset Admin Password' : 'Forgot Seller Password'}
              </h3>
              <button type="button" className="btn-ghost" onClick={() => setForgotOpen(false)} aria-label="Close">
                <X size={18} />
              </button>
            </div>

            {isAdminPanel ? (
              <form onSubmit={handleAdminReset}>
                <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                  <p style={{ margin: 0, fontSize: 13, color: 'var(--text-secondary)', lineHeight: 1.5 }}>
                    Enter your Owner email and your private <strong>Recovery Code</strong> (given to you during shop setup). If you forgot it, contact CorkLedger support.
                  </p>
                  {resetError && <div className="notice notice-error">{resetError}</div>}
                  {resetSuccess && <div className="notice notice-success">{resetSuccess}</div>}

                  <div className="field">
                    <label>Admin Email *</label>
                    <input
                      type="email"
                      className="input"
                      placeholder="admin@wineshop.local"
                      value={resetEmail}
                      onChange={(e) => setResetEmail(e.target.value)}
                      required
                    />
                  </div>
                  <div className="field">
                    <label>Recovery Code *</label>
                    <input
                      type="password"
                      className="input"
                      placeholder="Enter your recovery code"
                      value={recoveryCode}
                      onChange={(e) => setRecoveryCode(e.target.value)}
                      required
                    />
                  </div>
                  <div className="field">
                    <label>New Password (min 8 chars) *</label>
                    <input
                      type="password"
                      minLength={8} maxLength={72}
                      className="input"
                      value={newPassword}
                      onChange={(e) => setNewPassword(e.target.value)}
                      required
                    />
                  </div>
                  <div className="field">
                    <label>Confirm New Password *</label>
                    <input
                      type="password"
                      minLength={8} maxLength={72}
                      className="input"
                      value={confirmPassword}
                      onChange={(e) => setConfirmPassword(e.target.value)}
                      required
                    />
                  </div>
                </div>
                <div className="modal-footer">
                  <button type="button" className="btn btn-secondary" onClick={() => setForgotOpen(false)}>
                    Close
                  </button>
                  <button type="submit" className="btn btn-primary" disabled={resetting}>
                    {resetting ? 'Resetting...' : 'Reset Password'}
                  </button>
                </div>
              </form>
            ) : (
              <div>
                <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                  <div className="notice notice-warning" style={{ alignItems: 'flex-start' }}>
                    <UserCheck size={16} style={{ flexShrink: 0, marginTop: 2 }} />
                    <span>
                      For security, Seller accounts cannot reset passwords without owner approval.
                    </span>
                  </div>
                  <ol style={{ margin: 0, paddingLeft: 18, color: 'var(--text-secondary)', fontSize: 13.5, lineHeight: 1.7 }}>
                    <li>Ask the Shop Owner (Admin) to sign in to the <strong>Admin Panel</strong>.</li>
                    <li>Open <strong>Sellers</strong> from the left sidebar.</li>
                    <li>Click <strong>Reset Pwd</strong> next to your name and set a new password.</li>
                    <li>Return to the <strong>Seller Panel</strong> login tab and sign in.</li>
                  </ol>
                </div>
                <div className="modal-footer">
                  <button type="button" className="btn btn-primary" onClick={() => setForgotOpen(false)}>
                    Got It
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
