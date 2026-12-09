import React, { useState, useEffect } from 'react';
import { api } from '../api';

export default function InvestView({ user, balance, setBalance, triggerToast, formatINR }) {
  const [investData, setInvestData] = useState({ hasDemat: false, demat: null, quotes: [], trades: [] });
  const [loading, setLoading] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');

  // Trade State
  const [tradeType, setTradeType] = useState('BUY');
  const [selectedSymbol, setSelectedSymbol] = useState('RELIANCE');
  const [selectedCompany, setSelectedCompany] = useState('Reliance Industries');
  const [tradeQty, setTradeQty] = useState('1');
  const [tradePrice, setTradePrice] = useState('2934.45');
  const [executingTrade, setExecutingTrade] = useState(false);

  // Demat Activation State
  const [nomineeName, setNomineeName] = useState('');
  const [experienceYears, setExperienceYears] = useState('2');
  const [activatingDemat, setActivatingDemat] = useState(false);

  // Mutual Fund SIP State
  const [sipFund, setSipFund] = useState('SOUND Bluechip Nifty 50 Index Fund');
  const [sipAmount, setSipAmount] = useState('2000');
  const [activatingSip, setActivatingSip] = useState(false);

  const loadInvestData = async () => {
    if (!user?.userId) return;
    setLoading(true);
    try {
      const res = await api.getInvestData(user.userId);
      if (res && res.success) {
        setInvestData(res);
        if (res.quotes && res.quotes.length > 0 && !selectedSymbol) {
          setSelectedSymbol(res.quotes[0].symbol);
          setSelectedCompany(res.quotes[0].company);
          setTradePrice(String(res.quotes[0].price));
        }
      }
    } catch (e) {
      console.warn('Invest data fetch error:', e);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadInvestData();
  }, [user?.userId]);

  const handleSelectStock = (q) => {
    setSelectedSymbol(q.symbol);
    setSelectedCompany(q.company);
    setTradePrice(String(q.price));
  };

  const handleExecuteTrade = async (e) => {
    e.preventDefault();
    const qty = parseInt(tradeQty, 10);
    const price = parseFloat(tradePrice);
    if (!selectedSymbol || isNaN(qty) || qty <= 0 || isNaN(price) || price <= 0) {
      triggerToast('Please provide a valid stock, quantity, and price.');
      return;
    }

    const orderValue = qty * price;
    if (tradeType === 'BUY' && orderValue > balance) {
      triggerToast(`Insufficient balance (₹${balance.toFixed(2)}) for order value ₹${orderValue.toFixed(2)}.`);
      return;
    }

    setExecutingTrade(true);
    try {
      const res = await api.tradeStock({
        userId: user.userId,
        symbol: selectedSymbol,
        type: tradeType,
        quantity: qty,
        price: price,
      });

      if (tradeType === 'BUY') {
        setBalance((prev) => prev - orderValue);
      } else {
        setBalance((prev) => prev + orderValue);
      }

      triggerToast(res?.message || `${tradeType} order for ${qty}x ${selectedSymbol} executed successfully!`);
      await loadInvestData();
    } catch (err) {
      triggerToast(err.message || 'Trade execution failed.');
    } finally {
      setExecutingTrade(false);
    }
  };

  const handleActivateDemat = async (e) => {
    e.preventDefault();
    setActivatingDemat(true);
    try {
      const res = await api.activateDemat({
        userId: user.userId,
        nominee: nomineeName || 'Self',
        experienceYears: experienceYears || '1',
      });
      triggerToast(res?.message || 'Demat Account activation request submitted!');
      await loadInvestData();
    } catch (err) {
      triggerToast(err.message || 'Failed to activate Demat account.');
    } finally {
      setActivatingDemat(false);
    }
  };

  const handleStartSip = async (e) => {
    e.preventDefault();
    const amt = Number(sipAmount);
    if (!amt || amt < 500) {
      triggerToast('Minimum monthly SIP installment is ₹500.');
      return;
    }
    setActivatingSip(true);
    try {
      const res = await api.activateSip({
        userId: user.userId,
        fundName: sipFund,
        monthlyAmount: sipAmount,
      });
      triggerToast(res?.message || `SIP of ₹${amt}/mo started in ${sipFund}!`);
    } catch (err) {
      triggerToast(err.message || 'Failed to activate SIP.');
    } finally {
      setActivatingSip(false);
    }
  };

  const filteredQuotes = (investData.quotes || []).filter((q) => {
    if (!searchQuery.trim()) return true;
    const s = searchQuery.toLowerCase();
    return q.symbol.toLowerCase().includes(s) || q.company.toLowerCase().includes(s);
  });

  const orderValue = (parseInt(tradeQty || 0, 10) * parseFloat(tradePrice || 0)) || 0;

  return (
    <div className="invest-tab-view" style={{ display: 'flex', flexDirection: 'column', gap: 28 }}>
      {/* Top Demat Status Banner */}
      <div className="dash-form-card" style={{ width: '100%' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 16 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
            <div style={{
              width: 48,
              height: 48,
              borderRadius: 12,
              background: investData.hasDemat ? '#ECFDF5' : '#FEF3C7',
              color: investData.hasDemat ? '#059669' : '#D97706',
              display: 'grid',
              placeItems: 'center',
              fontSize: 24,
            }}>
              📈
            </div>
            <div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <h2 className="dash-form-title" style={{ margin: 0 }}>Integrated 3-in-1 Demat &amp; Trading Account</h2>
                <span className={`status-pill ${investData.hasDemat ? 'active' : 'pending'}`}>
                  {investData.hasDemat ? 'ACTIVE' : 'ACTION REQUIRED'}
                </span>
              </div>
              <p className="dash-form-sub" style={{ margin: '4px 0 0 0' }}>
                {investData.hasDemat
                  ? `Depository Participant: ${investData.demat?.brokerName || 'Bank Securities'} · DP ID: ${investData.demat?.dpId} · BO ID: ${investData.demat?.boId}`
                  : 'Activate your integrated Demat account to buy & sell Indian equities, ETFs, and Mutual Funds.'}
              </p>
            </div>
          </div>

          <button
            type="button"
            className="secondary-btn"
            onClick={loadInvestData}
            disabled={loading}
          >
            {loading ? 'Refreshing…' : '↻ Refresh Market'}
          </button>
        </div>

        {/* If Not Active: Demat Activation Box */}
        {!investData.hasDemat && (
          <form onSubmit={handleActivateDemat} style={{
            marginTop: 20,
            padding: 20,
            background: '#F8FAFC',
            borderRadius: 12,
            border: '1px solid #E2E8F0',
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr)) auto',
            gap: 16,
            alignItems: 'flex-end',
          }}>
            <div>
              <label className="field-label" style={{ margin: '0 0 6px' }}>Nominee Full Name *</label>
              <input
                type="text"
                className="dash-input"
                placeholder="Enter nominee name"
                value={nomineeName}
                onChange={(e) => setNomineeName(e.target.value)}
                required
              />
            </div>
            <div>
              <label className="field-label" style={{ margin: '0 0 6px' }}>Trading Experience (Years)</label>
              <select
                className="dash-input"
                value={experienceYears}
                onChange={(e) => setExperienceYears(e.target.value)}
              >
                <option value="0">Beginner (0 years)</option>
                <option value="1">1 Year</option>
                <option value="2">2 - 5 Years</option>
                <option value="5">5+ Years</option>
              </select>
            </div>
            <button
              type="submit"
              className="primary-btn"
              disabled={activatingDemat}
              style={{ height: 42 }}
            >
              {activatingDemat ? 'Activating Demat…' : 'Activate Free Demat Account →'}
            </button>
          </form>
        )}
      </div>

      {/* Main Trading & Market Grid */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(360px, 1fr))', gap: 24 }}>
        {/* Left: Stock Market Live Exchange Ticker */}
        <div className="dash-form-card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
            <div>
              <span className="card-top-tag">NSE / BSE LIVE TICKER</span>
              <h2 className="dash-form-title" style={{ margin: 0 }}>Stock Market Quotes</h2>
            </div>
            <span style={{ fontSize: 11, background: '#EFF6FF', color: '#1D4ED8', padding: '4px 8px', borderRadius: 8, fontWeight: 700 }}>
              ● LIVE QUOTES
            </span>
          </div>

          {/* Search Box */}
          <div style={{ marginBottom: 14 }}>
            <input
              type="text"
              className="dash-input"
              placeholder="🔍 Search company or stock symbol (e.g. RELIANCE, TCS, INFY)..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
            />
          </div>

          <div className="admin-table-container" style={{ maxHeight: 380, overflowY: 'auto' }}>
            <table className="admin-data-table">
              <thead>
                <tr>
                  <th>SYMBOL</th>
                  <th>COMPANY</th>
                  <th style={{ textAlign: 'right' }}>PRICE (₹)</th>
                  <th style={{ textAlign: 'center' }}>ACTION</th>
                </tr>
              </thead>
              <tbody>
                {filteredQuotes.length === 0 ? (
                  <tr>
                    <td colSpan="4" style={{ textAlign: 'center', padding: '24px', color: 'var(--text-secondary)' }}>
                      No matching stocks found.
                    </td>
                  </tr>
                ) : (
                  filteredQuotes.map((q) => {
                    const isSelected = selectedSymbol === q.symbol;
                    return (
                      <tr
                        key={q.symbol}
                        onClick={() => handleSelectStock(q)}
                        style={{
                          cursor: 'pointer',
                          backgroundColor: isSelected ? 'rgba(59, 130, 246, 0.08)' : undefined,
                        }}
                      >
                        <td style={{ fontWeight: 700, fontFamily: 'monospace' }}>{q.symbol}</td>
                        <td style={{ fontSize: 12 }}>{q.company}</td>
                        <td style={{ textAlign: 'right', fontWeight: 600 }}>₹{q.price.toLocaleString('en-IN', { minimumFractionDigits: 2 })}</td>
                        <td style={{ textAlign: 'center' }}>
                          <button
                            type="button"
                            className="secondary-btn"
                            style={{ padding: '3px 8px', fontSize: 11 }}
                            onClick={(e) => {
                              e.stopPropagation();
                              handleSelectStock(q);
                            }}
                          >
                            Trade
                          </button>
                        </td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>
          <span style={{ fontSize: 11, color: 'var(--text-secondary)', display: 'block', marginTop: 10 }}>
            💡 Tip: Click any stock in the table to load its current price into the Trade Order terminal.
          </span>
        </div>

        {/* Right: Trade Order Execution Terminal */}
        <div className="dash-form-card">
          <span className="card-top-tag">ORDER EXECUTION TERMINAL</span>
          <h2 className="dash-form-title">Place Stock Trade</h2>
          <p className="dash-form-sub">Trades execute instantly with automatic settlement against your savings balance.</p>

          <form onSubmit={handleExecuteTrade}>
            {/* BUY / SELL Switcher */}
            <div className="dash-field-group">
              <label className="field-label">Order Type</label>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
                <button
                  type="button"
                  onClick={() => setTradeType('BUY')}
                  style={{
                    padding: '10px 14px',
                    borderRadius: 8,
                    fontWeight: 700,
                    cursor: 'pointer',
                    border: tradeType === 'BUY' ? '2px solid #059669' : '1px solid var(--border-color)',
                    background: tradeType === 'BUY' ? '#ECFDF5' : '#FFFFFF',
                    color: tradeType === 'BUY' ? '#065F46' : 'var(--text-secondary)',
                  }}
                >
                  🟢 BUY (Acquire Shares)
                </button>
                <button
                  type="button"
                  onClick={() => setTradeType('SELL')}
                  style={{
                    padding: '10px 14px',
                    borderRadius: 8,
                    fontWeight: 700,
                    cursor: 'pointer',
                    border: tradeType === 'SELL' ? '2px solid #DC2626' : '1px solid var(--border-color)',
                    background: tradeType === 'SELL' ? '#FEF2F2' : '#FFFFFF',
                    color: tradeType === 'SELL' ? '#991B1B' : 'var(--text-secondary)',
                  }}
                >
                  🔴 SELL (Liquidate Shares)
                </button>
              </div>
            </div>

            {/* Selected Stock Banner */}
            <div style={{
              padding: '12px 16px',
              borderRadius: 10,
              background: '#F1F5F9',
              border: '1px solid #CBD5E1',
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              marginBottom: 16,
            }}>
              <div>
                <strong style={{ fontSize: 14, color: '#0F172A', display: 'block' }}>{selectedSymbol}</strong>
                <span style={{ fontSize: 12, color: '#64748B' }}>{selectedCompany}</span>
              </div>
              <div style={{ textAlign: 'right' }}>
                <span style={{ fontSize: 11, color: '#64748B', display: 'block' }}>MARKET PRICE</span>
                <strong style={{ fontSize: 16, color: '#0F172A' }}>₹{Number(tradePrice).toLocaleString('en-IN', { minimumFractionDigits: 2 })}</strong>
              </div>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 16 }}>
              <div className="dash-field-group">
                <label className="field-label">Quantity (Shares)</label>
                <input
                  type="number"
                  className="dash-input"
                  min="1"
                  max="10000"
                  value={tradeQty}
                  onChange={(e) => setTradeQty(e.target.value)}
                  required
                />
              </div>

              <div className="dash-field-group">
                <label className="field-label">Order Limit Price (₹)</label>
                <input
                  type="number"
                  step="0.05"
                  className="dash-input"
                  value={tradePrice}
                  onChange={(e) => setTradePrice(e.target.value)}
                  required
                />
              </div>
            </div>

            {/* Order Total Breakdown */}
            <div style={{
              padding: '14px 18px',
              background: 'var(--dark-primary, #111110)',
              borderRadius: 12,
              color: '#FFFFFF',
              marginTop: 10,
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
            }}>
              <div>
                <span style={{ fontSize: 11, opacity: 0.75, textTransform: 'uppercase', display: 'block' }}>ESTIMATED TOTAL ORDER VALUE</span>
                <span style={{ fontSize: 12, opacity: 0.85 }}>Brokerage: ₹0 · Free Demat Clearing</span>
              </div>
              <strong style={{ fontSize: 20 }}>₹{orderValue.toLocaleString('en-IN', { minimumFractionDigits: 2 })}</strong>
            </div>

            <button
              type="submit"
              className="primary-btn full-width-btn"
              style={{
                marginTop: 18,
                backgroundColor: tradeType === 'SELL' ? '#DC2626' : undefined,
                borderColor: tradeType === 'SELL' ? '#DC2626' : undefined,
              }}
              disabled={executingTrade}
            >
              {executingTrade ? 'Submitting Order to Exchange…' : `Confirm ${tradeType} Order for ${tradeQty}x ${selectedSymbol} →`}
            </button>
          </form>
        </div>
      </div>

      {/* Mutual Fund Systematic Investment Plan (SIP) Card */}
      <div className="dash-form-card" style={{ width: '100%' }}>
        <span className="card-top-tag">WEALTH CREATION &amp; LONG-TERM COMPOUNDING</span>
        <h2 className="dash-form-title">Start Mutual Fund SIP (Systematic Investment Plan)</h2>
        <p className="dash-form-sub">Disciplined monthly wealth creation with automatic deduction from your savings account.</p>

        <form onSubmit={handleStartSip} style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr)) auto',
          gap: 16,
          alignItems: 'flex-end',
          marginTop: 14,
        }}>
          <div>
            <label className="field-label" style={{ margin: '0 0 6px' }}>Select Mutual Fund Scheme</label>
            <select
              className="dash-input"
              value={sipFund}
              onChange={(e) => setSipFund(e.target.value)}
            >
              <option value="SOUND Bluechip Nifty 50 Index Fund">SOUND Bluechip Nifty 50 Index Fund (13.8% 3Y Return)</option>
              <option value="SOUND Large & Mid Cap Equity Fund">SOUND Large &amp; Mid Cap Equity Fund (16.2% 3Y Return)</option>
              <option value="SOUND Focused Tax Saver ELSS Fund">SOUND Focused Tax Saver ELSS (Section 80C Tax Deduction)</option>
              <option value="SOUND Liquid & Overnight Debt Fund">SOUND Liquid &amp; Overnight Fund (Low Risk · 7.1% Return)</option>
            </select>
          </div>

          <div>
            <label className="field-label" style={{ margin: '0 0 6px' }}>Monthly SIP Installment (₹)</label>
            <input
              type="number"
              className="dash-input"
              min="500"
              step="500"
              value={sipAmount}
              onChange={(e) => setSipAmount(e.target.value)}
              placeholder="e.g. 2000"
              required
            />
          </div>

          <button
            type="submit"
            className="primary-btn"
            disabled={activatingSip}
            style={{ height: 42 }}
          >
            {activatingSip ? 'Setting Up SIP…' : 'Start Monthly SIP →'}
          </button>
        </form>
      </div>

      {/* Trade History Table */}
      <div className="dash-form-card" style={{ width: '100%' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
          <div>
            <h2 className="dash-form-title" style={{ margin: 0 }}>Demat Portfolio &amp; Trade History</h2>
            <p className="dash-form-sub" style={{ margin: '4px 0 0 0' }}>Record of completed equity transactions and depository holdings.</p>
          </div>
          <button
            type="button"
            className="secondary-btn"
            onClick={loadInvestData}
            disabled={loading}
          >
            {loading ? 'Refreshing…' : '↻ Refresh Trades'}
          </button>
        </div>

        <div className="admin-table-container">
          <table className="admin-data-table">
            <thead>
              <tr>
                <th>TRADE ID</th>
                <th>ACTION</th>
                <th>STOCK SYMBOL</th>
                <th>QUANTITY</th>
                <th>EXECUTION PRICE</th>
                <th>TOTAL AMOUNT</th>
                <th>STATUS</th>
                <th>EXECUTION TIME</th>
              </tr>
            </thead>
            <tbody>
              {(investData.trades || []).length === 0 ? (
                <tr>
                  <td colSpan="8" style={{ textAlign: 'center', padding: '32px', color: 'var(--text-secondary)' }}>
                    {loading ? 'Loading trade ledger…' : 'No trades executed yet. Select a stock above and place your first trade.'}
                  </td>
                </tr>
              ) : (
                investData.trades.map((t) => (
                  <tr key={t.tradeId}>
                    <td style={{ fontWeight: 700, fontFamily: 'monospace' }}>#{t.tradeId}</td>
                    <td>
                      <span className={`status-pill ${t.tradeType === 'BUY' ? 'active' : 'inactive'}`}>
                        {t.tradeType}
                      </span>
                    </td>
                    <td style={{ fontWeight: 700 }}>{t.symbol}</td>
                    <td>{t.quantity} Shares</td>
                    <td>₹{Number(t.price).toLocaleString('en-IN', { minimumFractionDigits: 2 })}</td>
                    <td style={{ fontWeight: 600 }}>₹{Number(t.totalAmount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}</td>
                    <td>
                      <span className="status-pill active">{t.status}</span>
                    </td>
                    <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{t.createdAt || '—'}</td>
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

