import React, { useState, useEffect } from 'react';
import { api } from '../api';

export default function PersonalizedServicesTab({ user, triggerToast, onNavigateTab }) {
  const [loading, setLoading] = useState(true);
  const [healthData, setHealthData] = useState(null);
  const [personalizedOffers, setPersonalizedOffers] = useState([]);

  // Goal simulator
  const [goalName, setGoalName] = useState('Emergency Fund');
  const [targetAmount, setTargetAmount] = useState('100000');
  const [targetMonths, setTargetMonths] = useState('12');

  const loadData = async () => {
    if (!user?.userId) return;
    setLoading(true);
    try {
      const res = await api.getServices(user.userId);
      if (res) {
        if (res.financialHealth) setHealthData(res.financialHealth);
        if (res.personalizedOffers) setPersonalizedOffers(res.personalizedOffers);
      }
    } catch (e) {
      console.warn('Failed to load personalized services:', e);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [user?.userId]);

  const formatINR = (val) => {
    const num = Number(val) || 0;
    return '₹ ' + num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  };

  const monthlyRequired = Math.ceil(
    (Number(targetAmount) || 0) / Math.max(1, Number(targetMonths) || 1)
  );

  const handleApplyOffer = async (offer) => {
    // If the offer is an RD or related to savings, route directly to opening the RD with tailored parameters
    if (offer.targetServiceCode === 'RD_ACCOUNT' || offer.id?.includes('RD') || offer.title?.toLowerCase().includes('recurring deposit')) {
      if (onNavigateTab) {
        onNavigateTab('save', { subTab: 'rd', rdAmount: '2000', rdTenure: '12' });
      }
      triggerToast(`Opening Recurring Deposit (RD) setup for ${offer.title}...`);
      return;
    }

    try {
      const details = `Personalized Offer: ${offer.title} | ${offer.benefit}`;
      const res = await api.requestService(user.userId, offer.targetServiceCode, details);
      triggerToast(res?.message || `Your request for '${offer.title}' has been submitted successfully!`);
    } catch (err) {
      triggerToast(err.message || 'Failed to submit service request.');
    }
  };

  if (loading) {
    return (
      <div className="dash-form-card" style={{ textAlign: 'center', padding: '60px 20px', color: '#64748B' }}>
        Analyzing financial holdings &amp; preparing your personalized financial services…
      </div>
    );
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 24 }}>
      {/* Header Banner */}
      <div className="dash-form-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 16 }}>
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 6 }}>
              <span className="channel-badge" style={{ background: '#E2E8F0', color: '#1E293B' }}>
                AI WEALTH ADVISORY
              </span>
              <span style={{ fontSize: 12, color: '#10B981', fontWeight: 600 }}>
                ● Real-time Portfolio Assessment
              </span>
            </div>
            <h2 className="dash-form-title" style={{ margin: 0 }}>Personalized Financial Services</h2>
            <p className="dash-form-sub" style={{ margin: '4px 0 0 0' }}>
              Custom financial health analytics, savings goals, and pre-approved offers based on your account activity.
            </p>
          </div>

          <button type="button" className="secondary-btn" onClick={loadData}>
            ↻ Refresh Analysis
          </button>
        </div>
      </div>

      {/* Financial Health Metrics Grid */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 16 }}>
        <div className="dash-form-card">
          <span style={{ fontSize: 11, fontWeight: 700, color: '#64748B', textTransform: 'uppercase' }}>
            FINANCIAL HEALTH SCORE
          </span>
          <div style={{ fontSize: 28, fontWeight: 800, color: '#0F766E', margin: '6px 0' }}>
            {healthData?.healthScore || 75} / 100
          </div>
          <span style={{ fontSize: 12, color: '#334155', fontWeight: 600 }}>
            {healthData?.healthTier || 'Good (Balanced Accumulator)'}
          </span>
        </div>

        <div className="dash-form-card">
          <span style={{ fontSize: 11, fontWeight: 700, color: '#64748B', textTransform: 'uppercase' }}>
            TOTAL NET WORTH
          </span>
          <div style={{ fontSize: 24, fontWeight: 800, color: '#1E293B', margin: '6px 0' }}>
            {formatINR(healthData?.totalNetWorth ?? user?.balance)}
          </div>
          <span style={{ fontSize: 12, color: '#64748B' }}>
            Liquid Savings: {formatINR(healthData?.savingsBalance ?? user?.balance)}
          </span>
        </div>

        <div className="dash-form-card">
          <span style={{ fontSize: 11, fontWeight: 700, color: '#64748B', textTransform: 'uppercase' }}>
            TERM DEPOSITS (FD + RD)
          </span>
          <div style={{ fontSize: 24, fontWeight: 800, color: '#1E293B', margin: '6px 0' }}>
            {formatINR((healthData?.fdHoldings || 0) + (healthData?.rdHoldings || 0))}
          </div>
          <span style={{ fontSize: 12, color: '#64748B' }}>
            Fixed Deposits: {formatINR(healthData?.fdHoldings || 0)}
          </span>
        </div>

        <div className="dash-form-card">
          <span style={{ fontSize: 11, fontWeight: 700, color: '#64748B', textTransform: 'uppercase' }}>
            MONTHLY SAVINGS CAPACITY
          </span>
          <div style={{ fontSize: 24, fontWeight: 800, color: '#0F766E', margin: '6px 0' }}>
            {formatINR(healthData?.monthlySavingsCapacity || 5000)}
          </div>
          <span style={{ fontSize: 12, color: '#64748B' }}>
            Recommended RD / SIP allocation
          </span>
        </div>
      </div>

      {/* Strategic Recommendation */}
      <div style={{ background: '#F0FDF4', border: '1px solid #BBF7D0', borderRadius: 10, padding: '20px 24px' }}>
        <h4 style={{ margin: '0 0 8px 0', fontSize: 15, fontWeight: 700, color: '#14532D' }}>
          Personalized Wealth Recommendation
        </h4>
        <p style={{ margin: 0, fontSize: 13, color: '#166534', lineHeight: 1.6 }}>
          {healthData?.recommendedAction || 'Optimize your portfolio by automating monthly wealth creation via high-yield deposits.'}
        </p>
        {healthData?.financialTips && healthData.financialTips.length > 0 && (
          <ul style={{ margin: '12px 0 0 0', paddingLeft: 18, fontSize: 13, color: '#166534', lineHeight: 1.7 }}>
            {healthData.financialTips.map((tip, idx) => (
              <li key={idx}>{tip}</li>
            ))}
          </ul>
        )}
      </div>

      {/* Goal-Based Savings Simulator */}
      <div className="dash-form-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
          <div>
            <h3 style={{ margin: 0, fontSize: 16, fontWeight: 700, color: '#1E293B' }}>
              Goal-Based Savings Simulator
            </h3>
            <p style={{ margin: '4px 0 0 0', fontSize: 13, color: '#64748B' }}>
              Calculate the required monthly automated deposit to reach your milestone.
            </p>
          </div>
          <span style={{ fontSize: 11, color: '#0F766E', fontWeight: 600 }}>
            ● Compounded Yield
          </span>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 16 }}>
          <div className="dash-field-group">
            <label className="field-label">Select Milestone Goal</label>
            <select
              className="dash-input"
              value={goalName}
              onChange={(e) => setGoalName(e.target.value)}
            >
              <option value="Emergency Fund">Emergency Fund (6-Mo Reserve)</option>
              <option value="Home Downpayment">Home Purchase Downpayment</option>
              <option value="Vehicle Purchase">New Vehicle Purchase</option>
              <option value="Child Higher Education">Child Higher Education Fund</option>
              <option value="Annual Family Vacation">Annual Family Vacation Fund</option>
            </select>
          </div>

          <div className="dash-field-group">
            <label className="field-label">Target Milestone (₹)</label>
            <input
              type="number"
              className="dash-input"
              value={targetAmount}
              onChange={(e) => setTargetAmount(e.target.value)}
            />
          </div>

          <div className="dash-field-group">
            <label className="field-label">Target Timeframe</label>
            <select
              className="dash-input"
              value={targetMonths}
              onChange={(e) => setTargetMonths(e.target.value)}
            >
              <option value="6">6 Months (Short-term)</option>
              <option value="12">12 Months (1 Year)</option>
              <option value="24">24 Months (2 Years)</option>
              <option value="36">36 Months (3 Years)</option>
              <option value="60">60 Months (5 Years)</option>
            </select>
          </div>
        </div>

        <div
          style={{
            marginTop: 18,
            background: '#F8FAFC',
            border: '1px solid #E2E8F0',
            borderRadius: 8,
            padding: '16px 20px',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: 12,
          }}
        >
          <div>
            <span style={{ fontSize: 11, color: '#64748B', fontWeight: 600 }}>
              RECOMMENDED MONTHLY RECURRING DEPOSIT
            </span>
            <div style={{ fontSize: 20, fontWeight: 800, color: '#0F766E' }}>
              {formatINR(monthlyRequired)} / month
            </div>
          </div>

          <button
            type="button"
            className="primary-btn"
            onClick={() => {
              if (onNavigateTab) {
                onNavigateTab('save', {
                  subTab: 'rd',
                  rdAmount: String(monthlyRequired),
                  rdTenure: String(targetMonths),
                });
              }
              triggerToast(`Opening Recurring Deposit (RD): ₹${monthlyRequired}/mo for ${targetMonths} months (${goalName})`);
            }}
          >
            Open Recurring Deposit (RD) →
          </button>
        </div>
      </div>

      {/* Pre-Approved Personalized Offers */}
      <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
        <div>
          <h3 style={{ margin: 0, fontSize: 17, fontWeight: 700, color: '#1E293B' }}>
            Exclusive Pre-Approved Financial Services
          </h3>
          <p style={{ margin: '4px 0 0 0', fontSize: 13, color: '#64748B' }}>
            Privileges curated specifically for your account profile.
          </p>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(320px, 1fr))', gap: 18 }}>
          {personalizedOffers.length > 0 ? (
            personalizedOffers.map((offer) => (
              <div
                key={offer.id}
                className="dash-form-card"
                style={{
                  display: 'flex',
                  flexDirection: 'column',
                  justifyContent: 'space-between',
                  border: '1px solid #E2E8F0',
                  background: '#FFFFFF',
                  borderRadius: 12,
                  padding: 20,
                }}
              >
                <div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: 12 }}>
                    <span
                      style={{
                        display: 'inline-block',
                        fontSize: 11,
                        fontWeight: 700,
                        textTransform: 'uppercase',
                        padding: '4px 8px',
                        borderRadius: 4,
                        background: '#EEF4F0',
                        color: '#1B4D3E',
                      }}
                    >
                      {offer.badge || 'OFFER'}
                    </span>
                    <span style={{ fontSize: 11, color: '#10B981', fontWeight: 600 }}>● Instant Activation</span>
                  </div>

                  <h3 style={{ fontSize: 16, fontWeight: 700, margin: '0 0 8px 0', color: '#1E293B' }}>
                    {offer.title}
                  </h3>
                  <p style={{ fontSize: 13, color: '#475569', lineHeight: 1.5, margin: '0 0 12px 0' }}>
                    {offer.description}
                  </p>

                  <div
                    style={{
                      background: '#F8FAFC',
                      border: '1px solid #E2E8F0',
                      borderRadius: 6,
                      padding: '8px 12px',
                      fontSize: 12,
                      fontWeight: 600,
                      color: '#0F766E',
                    }}
                  >
                    Benefit: {offer.benefit}
                  </div>
                </div>

                <div
                  style={{
                    marginTop: 20,
                    paddingTop: 14,
                    borderTop: '1px solid #E2E8F0',
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                  }}
                >
                  <span style={{ fontSize: 11, color: '#64748B' }}>
                    Ref: {offer.targetServiceCode}
                  </span>
                  <button
                    type="button"
                    className="primary-btn"
                    style={{ padding: '7px 16px', fontSize: 12 }}
                    onClick={() => handleApplyOffer(offer)}
                  >
                    {offer.recommendedAction || 'Apply Now'} →
                  </button>
                </div>
              </div>
            ))
          ) : (
            <div className="dash-form-card" style={{ gridColumn: '1 / -1', textAlign: 'center', padding: 36, color: '#64748B' }}>
              No personalized offers currently available for your account tier.
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

