import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertTriangle,
  BarChart3,
  Boxes,
  IndianRupee,
  Package,
  ShoppingBag,
  Tag,
  TrendingUp,
} from 'lucide-react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import api, { getErrorMessage } from '../../api/client';
import { LoadingSpinner } from '../../components/CommonUI';
import { CountUp } from '../../components/motion';
import { formatINR } from '../../utils/format';
import { useToast } from '../../context/ToastContext';

export default function AdminDashboardPage() {
  const toast = useToast();
  const [stats, setStats] = useState(null);
  const [lowStock, setLowStock] = useState([]);
  const [range, setRange] = useState('daily');
  const [chartData, setChartData] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([api.get('/admin/dashboard'), api.get('/admin/inventory/low-stock')])
      .then(([sRes, lRes]) => {
        setStats(sRes.data);
        setLowStock(lRes.data);
      })
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [toast]);

  useEffect(() => {
    api
      .get('/admin/dashboard/charts', { params: { range } })
      .then((res) => setChartData(res.data))
      .catch((err) => toast.error(getErrorMessage(err)));
  }, [range, toast]);

  if (loading || !stats) return <LoadingSpinner label="Loading shop overview..." />;

  const kpis = [
    { label: 'Registered Brands', value: stats.totalBrands, icon: Tag },
    { label: 'Bottle Products (SKUs)', value: stats.totalProducts, icon: Package },
    { label: 'Total Physical Bottles', value: stats.totalPhysicalBottles, icon: Boxes, sub: `${stats.totalBottlesDamaged} damaged` },
    { label: 'Currently Available', value: stats.totalBottlesAvailable, icon: Boxes },
    { label: 'Total Bottles Sold', value: stats.totalBottlesSold, icon: ShoppingBag },
    { label: "Today's Sales (MRP)", value: stats.todaySales, money: true, tone: 'accent', icon: IndianRupee, sub: `${stats.todayBottlesSold} bottles` },
    { label: 'Monthly Sales (MRP)', value: stats.monthlySales, money: true, icon: TrendingUp, sub: `${stats.monthlyBottlesSold} bottles` },
    { label: 'Total Revenue (MRP)', value: stats.totalRevenue, money: true, tone: 'accent wide', icon: BarChart3 },
    {
      label: 'Low-Stock Alerts',
      value: stats.lowStockCount,
      icon: AlertTriangle,
      tone: 'ink',
      sub: stats.lowStockCount > 0 ? 'Needs restocking' : 'All stocked',
    },
  ];

  return (
    <div>
      <div className="page-header big">
        <div>
          <h2>Shop Overview</h2>
          <p>Live inventory counts derived from physical QR-coded bottles and MRP sales.</p>
        </div>
        <div className="btn-group">
          <Link to="/admin/bottles" className="btn btn-primary">
            Register Bottles / QR
          </Link>
          <Link to="/admin/reports" className="btn btn-secondary">
            Sales Reports
          </Link>
        </div>
      </div>

      <div className="kpi-grid bento">
        {kpis.map((k, index) => {
          const Icon = k.icon;
          return (
            <div key={k.label} className={`kpi-card ${k.tone || ''}`} style={{ '--i': index }}>
              <div className="kpi-label">
                <span>{k.label}</span>
                <Icon size={15} />
              </div>
              <div className="kpi-value">
                <CountUp value={k.value} format={k.money ? formatINR : undefined} />
              </div>
              {k.sub && <div className="kpi-sub">{k.sub}</div>}
            </div>
          );
        })}
      </div>

      <div className="grid-2 grid-chart">
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">Sales Revenue (MRP)</h3>
            <div className="tabs" style={{ marginBottom: 0 }}>
              {['daily', 'weekly', 'monthly'].map((r) => (
                <button
                  key={r}
                  type="button"
                  className={`tab-btn ${range === r ? 'active' : ''}`}
                  onClick={() => setRange(r)}
                >
                  {r.charAt(0).toUpperCase() + r.slice(1)}
                </button>
              ))}
            </div>
          </div>
          <div style={{ width: '100%', height: 290 }}>
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData} margin={{ top: 8, right: 12, left: 4, bottom: 0 }}>
                <defs>
                  <linearGradient id="barFill" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0" stopColor="#4cc79a" />
                    <stop offset="1" stopColor="#0f766e" />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#dfe4d6" vertical={false} />
                <XAxis dataKey="label" tick={{ fontSize: 11, fill: '#54604e' }} />
                <YAxis tick={{ fontSize: 11, fill: '#54604e' }} />
                <Tooltip
                  formatter={(value) => [formatINR(value), 'Revenue']}
                  contentStyle={{ borderRadius: 6, border: '1px solid #dde2d3', fontSize: 12.5 }}
                />
                <Bar dataKey="revenue" fill="url(#barFill)" radius={[12, 12, 12, 12]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card-tight">
          <div style={{ padding: '16px 18px', borderBottom: '1px solid var(--border)', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <h3 className="card-title">Low-Stock Alerts</h3>
            <Link to="/admin/inventory" style={{ fontSize: 12.5, color: 'var(--accent)', fontWeight: 600 }}>
              View Inventory
            </Link>
          </div>
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Product</th>
                  <th className="right">Avail</th>
                  <th className="right">Min</th>
                </tr>
              </thead>
              <tbody>
                {lowStock.length === 0 ? (
                  <tr>
                    <td colSpan={3} className="table-empty">
                      No low-stock alerts right now.
                    </td>
                  </tr>
                ) : (
                  lowStock.slice(0, 7).map((p) => (
                    <tr key={p.id}>
                      <td>
                        <div style={{ fontWeight: 500 }}>{p.name}</div>
                        <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                          {p.brandName} · {p.volumeMl}ml
                        </div>
                      </td>
                      <td className="right tabular">
                        <span className="badge badge-warning">{p.availableQuantity}</span>
                      </td>
                      <td className="right tabular" style={{ color: 'var(--text-muted)' }}>
                        {p.effectiveLowStockThreshold}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}
