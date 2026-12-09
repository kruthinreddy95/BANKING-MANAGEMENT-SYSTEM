import React, { useState, useEffect } from 'react';
import { api } from '../api';

export default function SaveView({ user, balance, setBalance, triggerToast, formatINR, initialSubTab = 'fd', initialRdAmount, initialRdTenure }) {
  const [subTab, setSubTab] = useState(initialSubTab || 'fd'); // 'fd' | 'rd' | 'locker' | 'holdings'
  
  // FD State
  const [fdAmount, setFdAmount] = useState('10000');
  const [fdTenure, setFdTenure] = useState('12');
  const [submittingFd, setSubmittingFd] = useState(false);

  // RD State
  const [rdAmount, setRdAmount] = useState(initialRdAmount ? String(initialRdAmount) : '2000');
  const [rdTenure, setRdTenure] = useState(initialRdTenure ? String(initialRdTenure) : '12');
  const [submittingRd, setSubmittingRd] = useState(false);

  useEffect(() => {
    if (initialSubTab) setSubTab(initialSubTab);
    if (initialRdAmount) setRdAmount(String(initialRdAmount));
    if (initialRdTenure) setRdTenure(String(initialRdTenure));
  }, [initialSubTab, initialRdAmount, initialRdTenure]);

  // Holdings State
  const [holdings, setHoldings] = useState({ fds: [], rds: [], locker: null });
  const [loadingHoldings, setLoadingHoldings] = useState(false);

  const loadHoldings = async () => {
    if (!user?.userId) return;
    setLoadingHoldings(true);
    try {
      const res = await api.getSaveHoldings(user.userId);
      if (res && res.success) {
        setHoldings(res);
      }
    } catch (e) {
      console.warn('Holdings fetch notice:', e);
    } finally {
      setLoadingHoldings(false);
    }
  };

  useEffect(() => {
    loadHoldings();
  }, [user?.userId]);

  const handleOpenFd = async (e) => {
    e?.preventDefault();
    const amt = Number(fdAmount);
    if (!amt || amt < 5000) {
      triggerToast('Minimum deposit amount for FD is ₹5,000.');
      return;
    }
    if (amt > balance) {
      triggerToast('Deposit amount exceeds current available balance.');
      return;
    }

    setSubmittingFd(true);
    try {
      const res = await api.save(user.userId, 'OPEN_FD', { amount: fdAmount, tenureMonths: fdTenure });
      setBalance((prev) => prev - amt);
      triggerToast(res?.message || `Fixed Deposit of ${formatINR(amt)} opened successfully at 7.20% p.a.!`);
      await loadHoldings();
      setSubTab('holdings');
    } catch (err) {
      triggerToast(err.message || 'Failed to open Fixed Deposit.');
    } finally {
      setSubmittingFd(false);
    }
  };

  const handleOpenRd = async (e) => {
    e?.preventDefault();
    const monthlyAmt = Number(rdAmount);
    if (!monthlyAmt || monthlyAmt < 500) {
      triggerToast('Minimum monthly RD deposit is ₹500.');
      return;
    }
    if (monthlyAmt > balance) {
      triggerToast('First monthly deposit exceeds available balance.');
      return;
    }

    setSubmittingRd(true);
    try {
      const res = await api.save(user.userId, 'OPEN_RD', { monthlyDeposit: rdAmount, tenureMonths: rdTenure });
      setBalance((prev) => prev - monthlyAmt);
      triggerToast(res?.message || `Recurring Deposit (₹${monthlyAmt}/mo) opened successfully at 6.80% p.a.!`);
      await loadHoldings();
      setSubTab('holdings');
    } catch (err) {
      triggerToast(err.message || 'Failed to open Recurring Deposit.');
    } finally {
      setSubmittingRd(false);
    }
  };

  const handleBookLocker = async (size) => {
    try {
      const res = await api.save(user.userId, 'LOCKER', { size });
      triggerToast(res?.message || `${size} Locker reservation request submitted.`);
      await loadHoldings();
      setSubTab('holdings');
    } catch (e) {
      triggerToast(e.message || 'Failed to allocate locker.');
    }
  };

  // RD Calculations
  const rdMonths = Number(rdTenure) || 12;
  const rdMonthlyNum = Number(rdAmount) || 0;
  const rdTotalDeposit = rdMonthlyNum * rdMonths;
  const rdInterest = rdTotalDeposit * (0.068) * (rdMonths / 24.0);
  const rdMaturity = rdTotalDeposit + rdInterest;

  return (
    <div className="save-tab-view" style={{ display: 'flex', flexDirection: 'column', gap: 24 }}>
      {/* Top Controls & Sub-Tabs */}
      <div className="dash-form-card" style={{ width: '100%' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 16 }}>
          <div>
            <h2 className="dash-form-title" style={{ margin: 0 }}>Savings, Deposits &amp; Safety Lockers</h2>
            <p className="dash-form-sub" style={{ margin: '4px 0 0 0' }}>High-yield guaranteed deposits, monthly savings plans, and insured vault allocations.</p>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <div style={{
              display: 'flex',
              background: '#EBEBE6',
              borderRadius: 8,
              padding: 4,
              gap: 4,
            }}>
              {[
                { id: 'fd', label: 'Fixed Deposit (FD)' },
                { id: 'rd', label: 'Recurring Deposit (RD)' },
                { id: 'locker', label: 'Safety Lockers' },
                { id: 'holdings', label: `My Holdings (${(holdings.fds?.length || 0) + (holdings.rds?.length || 0) + (holdings.locker ? 1 : 0)})` },
              ].map((tab) => (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => setSubTab(tab.id)}
                  style={{
                    padding: '6px 14px',
                    borderRadius: 6,
                    border: 'none',
                    fontSize: 12,
                    fontWeight: 600,
                    cursor: 'pointer',
                    background: subTab === tab.id ? '#FFFFFF' : 'transparent',
                    color: subTab === tab.id ? 'var(--dark-primary)' : 'var(--text-secondary)',
                    boxShadow: subTab === tab.id ? '0 1px 3px rgba(0,0,0,0.08)' : 'none',
                    transition: 'all 0.15s ease',
                  }}
                >
                  {tab.label}
                </button>
              ))}
            </div>

            <button
              type="button"
              className="secondary-btn"
              onClick={loadHoldings}
              disabled={loadingHoldings}
            >
              {loadingHoldings ? 'Refreshing…' : '↻ Refresh'}
            </button>
          </div>
        </div>
      </div>

      {/* ── 1. SUBTAB: FIXED DEPOSIT ── */}
      {subTab === 'fd' && (
        <div className="dash-form-card">
          <span className="card-top-tag">GUARANTEED HIGH-YIELD RETURNS</span>
          <h2 className="dash-form-title">Fixed Deposit (FD) Account</h2>
          <p className="dash-form-sub">Grow your wealth with assured returns of up to 7.60% p.a. compounded quarterly.</p>

          <form onSubmit={handleOpenFd}>
            <div className="dash-field-group">
              <label className="field-label">Deposit Principal Amount (₹)</label>
              <input
                type="number"
                className="dash-input amount-input"
                value={fdAmount}
                onChange={(e) => setFdAmount(e.target.value)}
                placeholder="e.g. 10000"
                min="5000"
                required
              />
              <div className="quick-amount-pills" style={{ marginTop: 8, display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                {['10000', '25000', '50000', '100000', '500000'].map((amt) => (
                  <button
                    key={amt}
                    type="button"
                    className={`quick-amt-chip ${fdAmount === amt ? 'selected' : ''}`}
                    onClick={() => setFdAmount(amt)}
                  >
                    {formatINR(amt)}
                  </button>
                ))}
              </div>
            </div>

            <div className="dash-field-group">
              <label className="field-label">Tenure Duration</label>
              <div className="channel-options-row">
                {[
                  { label: '6 Months (6.80%)', val: '6' },
                  { label: '1 Year (7.20%)', val: '12' },
                  { label: '2 Years (7.60%)', val: '24' },
                ].map((ten) => (
                  <button
                    key={ten.val}
                    type="button"
                    className={`channel-opt-btn ${fdTenure === ten.val ? 'selected' : ''}`}
                    onClick={() => setFdTenure(ten.val)}
                  >
                    {ten.label}
                  </button>
                ))}
              </div>
            </div>

            <div className="fd-projection-box">
              <div className="proj-col">
                <span className="proj-label">MATURITY AMOUNT</span>
                <span className="proj-value">
                  {formatINR(Number(fdAmount || 0) * (1 + (fdTenure === '24' ? 0.076 * 2 : fdTenure === '12' ? 0.072 : 0.034)))}
                </span>
              </div>
              <div className="proj-col">
                <span className="proj-label">INTEREST EARNED</span>
                <span className="proj-value green">
                  {formatINR(Number(fdAmount || 0) * (fdTenure === '24' ? 0.076 * 2 : fdTenure === '12' ? 0.072 : 0.034))}
                </span>
              </div>
            </div>

            <button
              type="submit"
              className="primary-btn full-width-btn"
              disabled={submittingFd}
            >
              {submittingFd ? 'Opening Fixed Deposit…' : 'Open Fixed Deposit Now →'}
            </button>
          </form>
        </div>
      )}

      {/* ── 2. SUBTAB: RECURRING DEPOSIT ── */}
      {subTab === 'rd' && (
        <div className="dash-form-card">
          <span className="card-top-tag">DISCIPLINED MONTHLY WEALTH CREATION</span>
          <h2 className="dash-form-title">Recurring Deposit (RD) Account</h2>
          <p className="dash-form-sub">Save a fixed amount every month at 6.80% p.a. and build a substantial corpus.</p>

          <form onSubmit={handleOpenRd}>
            <div className="dash-field-group">
              <label className="field-label">Monthly Deposit Amount (₹)</label>
              <input
                type="number"
                className="dash-input amount-input"
                value={rdAmount}
                onChange={(e) => setRdAmount(e.target.value)}
                placeholder="e.g. 2000"
                min="500"
                step="500"
                required
              />
              <div className="quick-amount-pills" style={{ marginTop: 8, display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                {['1000', '2000', '5000', '10000', '25000'].map((amt) => (
                  <button
                    key={amt}
                    type="button"
                    className={`quick-amt-chip ${rdAmount === amt ? 'selected' : ''}`}
                    onClick={() => setRdAmount(amt)}
                  >
                    {formatINR(amt)}/mo
                  </button>
                ))}
              </div>
            </div>

            <div className="dash-field-group">
              <label className="field-label">Tenure Duration</label>
              <div className="channel-options-row">
                {[
                  { label: '6 Months', val: '6' },
                  { label: '12 Months (1 Year)', val: '12' },
                  { label: '24 Months (2 Years)', val: '24' },
                  { label: '36 Months (3 Years)', val: '36' },
                ].map((ten) => (
                  <button
                    key={ten.val}
                    type="button"
                    className={`channel-opt-btn ${rdTenure === ten.val ? 'selected' : ''}`}
                    onClick={() => setRdTenure(ten.val)}
                  >
                    {ten.label}
                  </button>
                ))}
              </div>
            </div>

            <div className="fd-projection-box">
              <div className="proj-col">
                <span className="proj-label">TOTAL INVESTED ({rdTenure} MOS)</span>
                <span className="proj-value">{formatINR(rdTotalDeposit)}</span>
              </div>
              <div className="proj-col">
                <span className="proj-label">ESTIMATED MATURITY (6.80%)</span>
                <span className="proj-value green">{formatINR(rdMaturity)}</span>
              </div>
            </div>

            <button
              type="submit"
              className="primary-btn full-width-btn"
              disabled={submittingRd}
            >
              {submittingRd ? 'Opening Recurring Deposit…' : `Open Recurring Deposit (₹${rdAmount}/mo) →`}
            </button>
          </form>
        </div>
      )}

      {/* ── 3. SUBTAB: SAFETY LOCKERS ── */}
      {subTab === 'locker' && (
        <div className="dash-form-card">
          <span className="card-top-tag">SECURE PHYSICAL VAULTS</span>
          <h2 className="dash-form-title">Safety Locker Allocation</h2>
          <p className="dash-form-sub">Dual-key biometric access vaults with ₹10 Lakh insurance protection.</p>

          <div className="locker-sizes-grid">
            {[
              { size: 'SMALL', price: '₹ 1,500/yr', desc: 'Documents, deeds & small jewelry' },
              { size: 'MEDIUM', price: '₹ 3,000/yr', desc: 'Standard vault compartment for heirlooms' },
              { size: 'LARGE', price: '₹ 5,000/yr', desc: 'Family valuables, gold bullion & legal deeds' },
            ].map((l) => (
              <div key={l.size} className="locker-card-option">
                <span className="locker-size-name">{l.size} VAULT</span>
                <span className="locker-price-tag">{l.price}</span>
                <p className="locker-desc">{l.desc}</p>
                <button
                  type="button"
                  className="secondary-btn"
                  style={{ width: '100%', marginTop: 12 }}
                  onClick={() => handleBookLocker(l.size)}
                >
                  Book {l.size} Locker →
                </button>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* ── 4. SUBTAB: MY HOLDINGS OVERVIEW ── */}
      {subTab === 'holdings' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 24 }}>
          {/* Active Locker Overview */}
          {holdings.locker && (
            <div className="dash-form-card" style={{
              background: 'linear-gradient(135deg, #0F172A 0%, #1E293B 100%)',
              color: '#FFFFFF',
              border: 'none',
            }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
                <div>
                  <span style={{ fontSize: 11, letterSpacing: '1px', textTransform: 'uppercase', color: '#38BDF8', fontWeight: 700 }}>
                    ALLOCATED SAFETY VAULT
                  </span>
                  <h3 style={{ fontSize: 22, fontWeight: 700, margin: '4px 0', color: '#FFFFFF' }}>
                    Locker #{holdings.locker.lockerNumber} ({holdings.locker.lockerType} Vault)
                  </h3>
                  <span style={{ fontSize: 13, color: '#94A3B8' }}>
                    Annual Maintenance Fee: ₹{holdings.locker.annualFee}/year · Biometric Key Access Enabled
                  </span>
                </div>
                <span className="status-pill active" style={{ fontSize: 12, padding: '6px 14px' }}>
                  {holdings.locker.status || 'ACTIVE'}
                </span>
              </div>
            </div>
          )}

          {/* Active FDs Table */}
          <div className="dash-form-card" style={{ width: '100%' }}>
            <h3 style={{ fontSize: 16, fontWeight: 700, margin: '0 0 12px 0', color: 'var(--dark-primary)' }}>
              Active Fixed Deposits ({holdings.fds?.length || 0})
            </h3>
            <div className="admin-table-container">
              <table className="admin-data-table">
                <thead>
                  <tr>
                    <th>FD ID</th>
                    <th>PRINCIPAL AMOUNT</th>
                    <th>INTEREST RATE</th>
                    <th>TENURE</th>
                    <th>MATURITY AMOUNT</th>
                    <th>STATUS</th>
                    <th>DATE OPENED</th>
                  </tr>
                </thead>
                <tbody>
                  {(!holdings.fds || holdings.fds.length === 0) ? (
                    <tr>
                      <td colSpan="7" style={{ textAlign: 'center', padding: '24px', color: 'var(--text-secondary)' }}>
                        No active Fixed Deposits found. Open one in the Fixed Deposit tab.
                      </td>
                    </tr>
                  ) : (
                    holdings.fds.map((f) => (
                      <tr key={f.id}>
                        <td style={{ fontWeight: 700, fontFamily: 'monospace' }}>#{f.id}</td>
                        <td style={{ fontWeight: 600 }}>{formatINR(f.amount)}</td>
                        <td>{f.rate}% p.a.</td>
                        <td>{f.tenureMonths} Months</td>
                        <td style={{ fontWeight: 700, color: '#059669' }}>{formatINR(f.maturityAmount)}</td>
                        <td><span className="status-pill active">{f.status}</span></td>
                        <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{f.createdAt || '—'}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>

          {/* Active RDs Table */}
          <div className="dash-form-card" style={{ width: '100%' }}>
            <h3 style={{ fontSize: 16, fontWeight: 700, margin: '0 0 12px 0', color: 'var(--dark-primary)' }}>
              Active Recurring Deposits ({holdings.rds?.length || 0})
            </h3>
            <div className="admin-table-container">
              <table className="admin-data-table">
                <thead>
                  <tr>
                    <th>RD ID</th>
                    <th>MONTHLY INSTALLMENT</th>
                    <th>INTEREST RATE</th>
                    <th>TENURE</th>
                    <th>PROJECTED MATURITY</th>
                    <th>STATUS</th>
                    <th>DATE REGISTERED</th>
                  </tr>
                </thead>
                <tbody>
                  {(!holdings.rds || holdings.rds.length === 0) ? (
                    <tr>
                      <td colSpan="7" style={{ textAlign: 'center', padding: '24px', color: 'var(--text-secondary)' }}>
                        No active Recurring Deposits found. Open one in the Recurring Deposit tab.
                      </td>
                    </tr>
                  ) : (
                    holdings.rds.map((r) => (
                      <tr key={r.id}>
                        <td style={{ fontWeight: 700, fontFamily: 'monospace' }}>#{r.id}</td>
                        <td style={{ fontWeight: 600 }}>{formatINR(r.monthlyDeposit)}/mo</td>
                        <td>{r.rate}% p.a.</td>
                        <td>{r.tenureMonths} Months</td>
                        <td style={{ fontWeight: 700, color: '#059669' }}>{formatINR(r.estimatedMaturity)}</td>
                        <td><span className="status-pill active">{r.status}</span></td>
                        <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{r.openedAt || '—'}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

