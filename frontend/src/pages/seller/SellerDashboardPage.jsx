import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Boxes, IndianRupee, ReceiptText, ScanLine, ShoppingBag } from 'lucide-react';
import api, { downloadAuthorizedFile, getErrorMessage } from '../../api/client';
import { LoadingSpinner, StatusBadge } from '../../components/CommonUI';
import { useToast } from '../../context/ToastContext';
import { CountUp } from '../../components/motion';
import { formatDateTime, formatINR } from '../../utils/format';

export default function SellerDashboardPage() {
  const toast = useToast();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api
      .get('/seller/dashboard')
      .then((res) => setData(res.data))
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [toast]);

  if (loading || !data) return <LoadingSpinner label="Loading counter dashboard..." />;

  const openReceipt = async (id, invoiceNo) => {
    try {
      await downloadAuthorizedFile(`/seller/sales/${id}/receipt`, `${invoiceNo}.pdf`, true);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div>
      <div className="page-header big">
        <div>
          <h2>Counter Overview</h2>
          <p>Your personal daily sales and live available stock (read-only).</p>
        </div>
        <Link to="/seller/scan" className="btn btn-primary">
          <ScanLine size={16} /> Scan Bottle &amp; Bill
        </Link>
      </div>

      <div className="kpi-grid">
        <div className="kpi-card">
          <div className="kpi-label"><span>Available Bottles</span><Boxes size={15} /></div>
          <div className="kpi-value"><CountUp value={data.totalAvailableBottles} /></div>
          <div className="kpi-sub">Ready for sale</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label"><span>My Sales Today (MRP)</span><IndianRupee size={15} /></div>
          <div className="kpi-value"><CountUp value={data.todayPersonalSales} format={formatINR} /></div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label"><span>My Bottles Sold Today</span><ShoppingBag size={15} /></div>
          <div className="kpi-value"><CountUp value={data.todayPersonalBottles} /></div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label"><span>My Invoices Today</span><ReceiptText size={15} /></div>
          <div className="kpi-value"><CountUp value={data.todayPersonalTransactions} /></div>
        </div>
      </div>

      <div className="card-tight">
        <div style={{ padding: '16px 18px', borderBottom: '1px solid var(--border)', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <h3 className="card-title">Recent Transactions</h3>
          <Link to="/seller/sales" style={{ fontSize: 12.5, color: 'var(--accent)', fontWeight: 600 }}>
            View All My Sales
          </Link>
        </div>
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Invoice No</th>
                <th>Date &amp; Time</th>
                <th className="right">Bottles</th>
                <th>Payment</th>
                <th className="right">Total MRP</th>
                <th className="right">Receipt</th>
              </tr>
            </thead>
            <tbody>
              {data.recentTransactions.length === 0 ? (
                <tr>
                  <td colSpan={6} className="table-empty">
                    No sales yet. Open “Scan &amp; Bill” to make your first sale.
                  </td>
                </tr>
              ) : (
                data.recentTransactions.map((s) => (
                  <tr key={s.id}>
                    <td className="mono" style={{ fontWeight: 600 }}>{s.invoiceNumber}</td>
                    <td style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>{formatDateTime(s.createdAt)}</td>
                    <td className="right tabular">{s.totalBottles}</td>
                    <td><StatusBadge value={s.paymentMethod} /></td>
                    <td className="right tabular" style={{ fontWeight: 600 }}>{formatINR(s.totalMrpAmount)}</td>
                    <td className="right">
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => openReceipt(s.id, s.invoiceNumber)}>
                        PDF
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
