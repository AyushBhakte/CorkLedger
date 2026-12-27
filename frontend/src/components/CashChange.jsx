import { formatINR } from '../utils/format';

// Exact amount plus the next round figures a customer is likely to hand over.
export function cashSuggestions(total) {
  const rounded = [100, 500, 2000].map((note) => Math.ceil(total / note) * note);
  return [...new Set([total, ...rounded])];
}

export default function CashChange({ total, value, onChange }) {
  const received = Number(value);
  const difference = Math.round((received - total) * 100) / 100;

  return (
    <div className="cash-box">
      <div className="field">
        <label htmlFor="cash-received">Cash received (optional)</label>
        <input
          id="cash-received"
          type="number"
          min="0"
          step="0.01"
          inputMode="decimal"
          className="input"
          placeholder="Amount the customer gave"
          value={value}
          onChange={(e) => onChange(e.target.value)}
        />
      </div>
      <div className="cash-quick">
        {cashSuggestions(total).map((amount) => (
          <button key={amount} type="button" className="btn btn-secondary btn-sm" onClick={() => onChange(String(amount))}>
            {amount === total ? 'Exact amount' : formatINR(amount)}
          </button>
        ))}
      </div>
      {value !== '' && (
        <div className={`cash-result ${difference >= 0 ? 'ok' : 'short'}`} role="status">
          <span>{difference >= 0 ? 'Change to return' : 'Still to collect'}</span>
          <span className="tabular">{formatINR(Math.abs(difference))}</span>
        </div>
      )}
    </div>
  );
}
