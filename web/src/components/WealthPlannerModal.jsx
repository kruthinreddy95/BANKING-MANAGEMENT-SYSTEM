import React, { useState, useEffect } from 'react';
import { api } from '../api';

export default function WealthPlannerModal({ user, onClose, onNavigateTab, triggerToast }) {
  const [loading, setLoading] = useState(true);
  const [healthData, setHealthData] = useState(null);

  // Goal simulator state
  const [goalName, setGoalName] = useState('Emergency Fund');
  const [targetAmount, setTargetAmount] = useState('100000');
  const [targetMonths, setTargetMonths] = useState('12');

  const fetchHealth = async () => {
    if (!user?.userId) return;
    setLoading(true);
    try {
      const res = await api.getServices(user.userId);
      if (res && res.financialHealth) {
        setHealthData(res.financialHealth);
      }
    } catch (e) {
      console.warn('Failed to load financial health data:', e);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchHealth();
  }, [user?.userId]);

  const formatINR = (val) => {
    const num = Number(val) || 0;
    return '₹ ' + num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  };

  const monthlyRequired = Math.ceil(
    (Number(targetAmount) || 0) / Math.max(1, Number(targetMonths) || 1)
  );

  return (
    <div className="modal-backdrop" onClick={onClose} style={{ zIndex: 1100 }}>
      <div
        className="login-modal-card"
        onClick={(e) => e.stopPropagation()}
        style={{ maxWidth: 760, width: '92%', maxHeight: '90vh', overflowY: 'auto' }}
      >
        <button type="button" className="modal-close-btn" onClick={onClose}>
          ×
        </button>

        <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 4 }}>
          <span className="channel-badge" style={{ background: '#E2E8F0', color: '#1E293B' }}>
            PERSONALIZED FINANCIAL SERVICES
          </span>
          <span style={{ fontSize: 12, color: '#10B981', fontWeight: 600 }}>
            ● Dynamic Portfolio Assessment
          </span>
        </div>

        <h2 className="modal-title" style={{ margin: '4px 0 6px 0' }}>
          AI Financial Health &amp; Wealth Planner
        </h2>
        <p className="modal-description" style={{ marginBottom: 20 }}>
          Personalized analysis of your assets, liquid reserves, debt exposure, and actionable wealth recommendations.
        </p>

        {loading ? (
          <div style={{ textAlign: 'center', padding: '40px 0', color: '#64748B' }}>
            Analyzing financial holdings &amp; computing personalized metrics…
          </div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
            {/* Top Metrics Grid */}
            <div
              style={{
                display: 'grid',
                gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))',
                gap: 12,
              }}
            >
              <div
                style={{
                  background: '#F8FAFC',
                  border: '1px solid #E2E8F0',
                  borderRadius: 10,
                  padding: '14px 16px',
                }}
              >
                <span style={{ fontSize: 11, fontWeight: 700, color: '#64748B', textTransform: 'uppercase' }}>
                  Financial Health
                </span>
                <div style={{ fontSize: 24, fontWeight: 800, color: '#0F766E', margin: '4px 0' }}>
                  {healthData?.healthScore || 75} / 100
                </div>
                <span style={{ fontSize: 12, color: '#334155', fontWeight: 600 }}>
                  {healthData?.healthTier || 'Good (Balanced)'}
                </span>
              </div>

              <div
                style={{
                  background: '#F8FAFC',
                  border: '1px solid #E2E8F0',
                  borderRadius: 10,
                  padding: '14px 16px',
                }}
              >
                <span style={{ fontSize: 11, fontWeight: 700, color: '#64748B', textTransform: 'uppercase' }}>
                  Net Worth (Liquid + Term)
                </span>
                <div style={{ fontSize: 18, fontWeight: 800, color: '#1E293B', margin: '4px 0' }}>
                  {formatINR(healthData?.totalNetWorth ?? user?.balance)}
                </div>
                <span style={{ fontSize: 12, color: '#64748B' }}>
                  Savings: {formatINR(healthData?.savingsBalance ?? user?.balance)}
                </span>
              </div>

              <div
                style={{
                  background: '#F8FAFC',
                  border: '1px solid #E2E8F0',
                  borderRadius: 10,
                  padding: '14px 16px',
                }}
              >
                <span style={{ fontSize: 11, fontWeight: 700, color: '#64748B', textTransform: 'uppercase' }}>
                  Term Deposits (FD/RD)
                </span>
                <div style={{ fontSize: 18, fontWeight: 800, color: '#1E293B', margin: '4px 0' }}>
                  {formatINR((healthData?.fdHoldings || 0) + (healthData?.rdHoldings || 0))}
                </div>
                <span style={{ fontSize: 12, color: '#64748B' }}>
                  Active FDs: {formatINR(healthData?.fdHoldings || 0)}
                </span>
              </div>

              <div
                style={{
                  background: '#F8FAFC',
                  border: '1px solid #E2E8F0',
                  borderRadius: 10,
                  padding: '14px 16px',
                }}
              >
                <span style={{ fontSize: 11, fontWeight: 700, color: '#64748B', textTransform: 'uppercase' }}>
                  Active Loan Liabilities
                </span>
                <div style={{ fontSize: 18, fontWeight: 800, color: healthData?.activeLoanDebt > 0 ? '#B91C1C' : '#10B981', margin: '4px 0' }}>
                  {formatINR(healthData?.activeLoanDebt || 0)}
                </div>
                <span style={{ fontSize: 12, color: '#64748B' }}>
                  {healthData?.activeLoanDebt > 0 ? 'Managed debt' : 'Zero debt load'}
                </span>
              </div>
            </div>

            {/* Personalized Strategy Box */}
            <div
              style={{
                background: '#F0FDF4',
                border: '1px solid #BBF7D0',
                borderRadius: 10,
                padding: '16px 20px',
              }}
            >
              <h4 style={{ margin: '0 0 6px 0', fontSize: 14, fontWeight: 700, color: '#14532D' }}>
                Key Strategic Recommendation
              </h4>
              <p style={{ margin: 0, fontSize: 13, color: '#166534', lineHeight: 1.5 }}>
                {healthData?.recommendedAction || 'Maintain regular monthly investments into tax-saving instruments.'}
              </p>
              {healthData?.financialTips && healthData.financialTips.length > 0 && (
                <ul style={{ margin: '10px 0 0 0', paddingLeft: 18, fontSize: 12, color: '#166534', lineHeight: 1.6 }}>
                  {healthData.financialTips.map((tip, idx) => (
                    <li key={idx}>{tip}</li>
                  ))}
                </ul>
              )}
            </div>

            {/* Interactive Goal-Based Savings Simulator */}
            <div
              style={{
                background: '#FFFFFF',
                border: '1px solid #E2E8F0',
                borderRadius: 10,
                padding: '18px 20px',
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
                <h4 style={{ margin: 0, fontSize: 14, fontWeight: 700, color: '#1E293B' }}>
                  Personalized Goal Savings Calculator
                </h4>
                <span style={{ fontSize: 11, color: '#64748B' }}>Simulate tailored RD / SIP</span>
              </div>

              <div
                style={{
                  display: 'grid',
                  gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
                  gap: 12,
                }}
              >
                <div className="dash-field-group">
                  <label className="field-label">Goal Target</label>
                  <select
                    className="dash-input"
                    value={goalName}
                    onChange={(e) => setGoalName(e.target.value)}
                  >
                    <option value="Emergency Fund">Emergency Fund (6-Mo Reserve)</option>
                    <option value="Home Downpayment">Home Purchase Downpayment</option>
                    <option value="Vehicle Purchase">New Vehicle Purchase</option>
                    <option value="Child Higher Education">Higher Education Fund</option>
                    <option value="Vacation & Travel">Annual Vacation Fund</option>
                  </select>
                </div>

                <div className="dash-field-group">
                  <label className="field-label">Target Amount (₹)</label>
                  <input
                    type="number"
                    className="dash-input"
                    value={targetAmount}
                    onChange={(e) => setTargetAmount(e.target.value)}
                  />
                </div>

                <div className="dash-field-group">
                  <label className="field-label">Timeframe (Months)</label>
                  <select
                    className="dash-input"
                    value={targetMonths}
                    onChange={(e) => setTargetMonths(e.target.value)}
                  >
                    <option value="6">6 Months</option>
                    <option value="12">12 Months (1 Year)</option>
                    <option value="24">24 Months (2 Years)</option>
                    <option value="36">36 Months (3 Years)</option>
                    <option value="60">60 Months (5 Years)</option>
                  </select>
                </div>
              </div>

              <div
                style={{
                  marginTop: 14,
                  background: '#F8FAFC',
                  border: '1px solid #E2E8F0',
                  borderRadius: 8,
                  padding: '12px 16px',
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  flexWrap: 'wrap',
                  gap: 10,
                }}
              >
                <div>
                  <span style={{ fontSize: 11, color: '#64748B', fontWeight: 600 }}>
                    RECOMMENDED MONTHLY CONTRIBUTION
                  </span>
                  <div style={{ fontSize: 18, fontWeight: 800, color: '#0F766E' }}>
                    {formatINR(monthlyRequired)} / month
                  </div>
                </div>

                <button
                  type="button"
                  className="primary-btn"
                  onClick={() => {
                    onClose();
                    if (onNavigateTab) {
                      onNavigateTab('save', {
                        subTab: 'rd',
                        rdAmount: String(monthlyRequired),
                        rdTenure: String(targetMonths),
                      });
                    }
                    if (triggerToast) {
                      triggerToast(`Opening Recurring Deposit: ₹${monthlyRequired}/mo for ${goalName}`);
                    }
                  }}
                >
                  Start Automated Recurring Deposit →
                </button>
              </div>
            </div>

            {/* Quick Action Links to Specialized Modules */}
            <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end', marginTop: 10 }}>
              <button
                type="button"
                className="secondary-btn"
                onClick={() => {
                  onClose();
                  if (onNavigateTab) onNavigateTab('services');
                }}
              >
                View Pre-Approved Offers
              </button>
              <button
                type="button"
                className="secondary-btn"
                onClick={onClose}
              >
                Close Planner
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}

