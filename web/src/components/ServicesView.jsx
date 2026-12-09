import React, { useState, useEffect } from 'react';
import { api } from '../api';

export default function ServicesView({ user, triggerToast }) {
  const [servicesData, setServicesData] = useState({ catalog: [], requests: [], activeServices: [], personalizedOffers: [] });
  const [loading, setLoading] = useState(false);
  const [subTab, setSubTab] = useState('personalized'); // 'personalized' | 'catalog' | 'requests' | 'active'

  // Service Request Modal / Inline State
  const [selectedService, setSelectedService] = useState(null);
  const [requestDetails, setRequestDetails] = useState('');
  const [submittingReq, setSubmittingReq] = useState(false);

  const loadServices = async () => {
    if (!user?.userId) return;
    setLoading(true);
    try {
      const res = await api.getServices(user.userId);
      if (res && res.success) {
        setServicesData(res);
      }
    } catch (e) {
      console.warn('Failed to load services:', e);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadServices();
  }, [user?.userId]);

  const handleOpenRequest = (service) => {
    setSelectedService(service);
    setRequestDetails('');
  };

  const handleSubmitRequest = async (e) => {
    e.preventDefault();
    if (!selectedService) return;
    setSubmittingReq(true);
    try {
      const res = await api.requestService(
        user.userId,
        selectedService.code || selectedService.name,
        requestDetails || `Request for ${selectedService.name} via Online Banking Web Portal`
      );
      triggerToast(res?.message || `Service request for '${selectedService.name}' submitted successfully!`);
      setSelectedService(null);
      setRequestDetails('');
      setSubTab('requests');
      await loadServices();
    } catch (err) {
      triggerToast(err.message || 'Failed to submit service request.');
    } finally {
      setSubmittingReq(false);
    }
  };

  const defaultCatalog = [
    { code: 'CHEQUE_BOOK', name: 'Cheque Book Request', description: 'Order a personalized 25-leaf or 50-leaf cheque book delivered securely to your registered communication address.' },
    { code: 'DEBIT_CARD_REISSUE', name: 'Debit Card Re-issuance & PIN Reset', description: 'Request replacement of damaged or expired debit cards and reset green ATM PIN online.' },
    { code: 'NET_BANKING', name: 'Full Internet Banking Transaction Rights', description: 'Upgrade online portal credentials with high-limit RTGS/NEFT and biometric approval workflows.' },
    { code: 'SMS_ALERTS', name: 'Instant SMS & Email Transaction Alerts', description: 'Real-time push alerts for debits, credits, OTPs, and high-value security updates.' },
    { code: 'LOCKER', name: 'Safety Vault Locker Allocation', description: 'Apply for a secure, fireproof, biometric safety locker in your nearest bank branch.' },
    { code: 'DEMAT_ACCOUNT', name: 'Integrated 3-in-1 Demat Account', description: 'Activate NSE/BSE equity trading linked directly to your savings account.' },
    { code: 'INTL_TXN', name: 'International Forex & Card Usage', description: 'Enable global contactless POS, ATM withdrawals, and overseas e-commerce transactions.' },
    { code: 'STATEMENT', name: 'Consolidated Account Statement', description: 'Generate certified PDF statements with digital stamp for visa, loan, and income tax filing.' },
    { code: 'MUTUAL_FUND_SIP', name: 'Systematic Investment Plan (SIP)', description: 'Register auto-debit mandates for wealth building in top-rated equity index funds.' },
    { code: 'STANDING_INSTRUCTION', name: 'Standing Instructions (Auto-Pay)', description: 'Schedule recurring payments for utility bills, rent, and loan repayments automatically.' },
  ];

  const catalogList = (servicesData.catalog && servicesData.catalog.length > 0)
    ? servicesData.catalog
    : defaultCatalog;

  return (
    <div className="services-tab-view" style={{ display: 'flex', flexDirection: 'column', gap: 24 }}>
      {/* Top Controls & Navigation Sub-Tabs */}
      <div className="dash-form-card" style={{ width: '100%' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 16 }}>
          <div>
            <h2 className="dash-form-title" style={{ margin: 0 }}>Digital Banking Services Portal</h2>
            <p className="dash-form-sub" style={{ margin: '4px 0 0 0' }}>Explore available banking services, track submitted requests, and manage active features.</p>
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
                { id: 'personalized', label: `Personalized (${servicesData.personalizedOffers?.length || 0})` },
                { id: 'catalog', label: `Catalog (${catalogList.length})` },
                { id: 'requests', label: `My Requests (${servicesData.requests?.length || 0})` },
                { id: 'active', label: `Active (${servicesData.activeServices?.length || 0})` },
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
              onClick={loadServices}
              disabled={loading}
            >
              {loading ? 'Refreshing…' : '↻ Refresh'}
            </button>
          </div>
        </div>
      </div>

      {/* SUBTAB 0: PERSONALIZED OFFERS */}
      {subTab === 'personalized' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
          <div style={{
            background: '#F0F4F2',
            border: '1px solid #D1DFD8',
            borderRadius: 10,
            padding: '16px 20px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            flexWrap: 'wrap',
            gap: 12
          }}>
            <div>
              <h4 style={{ margin: 0, fontSize: 15, fontWeight: 700, color: '#1B3B2B' }}>
                Tailored Banking Privileges
              </h4>
              <p style={{ margin: '4px 0 0 0', fontSize: 13, color: '#3E5C4E' }}>
                Based on your current balance, portfolio activity, and transaction history.
              </p>
            </div>
            <span style={{
              fontSize: 12,
              fontWeight: 600,
              color: '#1B3B2B',
              background: '#FFFFFF',
              border: '1px solid #D1DFD8',
              padding: '6px 12px',
              borderRadius: 6
            }}>
              Pre-Approved & Verified
            </span>
          </div>

          <div style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fill, minmax(320px, 1fr))',
            gap: 20,
          }}>
            {(servicesData.personalizedOffers && servicesData.personalizedOffers.length > 0) ? (
              servicesData.personalizedOffers.map((offer) => (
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
                      <span style={{
                        display: 'inline-block',
                        fontSize: 11,
                        fontWeight: 700,
                        textTransform: 'uppercase',
                        padding: '4px 8px',
                        borderRadius: 4,
                        background: '#EEF4F0',
                        color: '#1B4D3E',
                        letterSpacing: '0.04em'
                      }}>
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

                    <div style={{
                      background: '#F8FAFC',
                      border: '1px solid #E2E8F0',
                      borderRadius: 6,
                      padding: '8px 12px',
                      fontSize: 12,
                      fontWeight: 600,
                      color: '#0F766E'
                    }}>
                      Benefit: {offer.benefit}
                    </div>
                  </div>

                  <div style={{ marginTop: 20, paddingTop: 14, borderTop: '1px solid #E2E8F0', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <span style={{ fontSize: 11, color: '#64748B' }}>
                      Ref: {offer.targetServiceCode}
                    </span>
                    <button
                      type="button"
                      className="primary-btn"
                      style={{ padding: '7px 16px', fontSize: 12 }}
                      onClick={() => {
                        const matched = catalogList.find(c => c.code === offer.targetServiceCode) || {
                          code: offer.targetServiceCode,
                          name: offer.title,
                          description: offer.description
                        };
                        handleOpenRequest(matched);
                        setRequestDetails(`Applying for personalized offer: ${offer.title} (${offer.benefit})`);
                      }}
                    >
                      {offer.recommendedAction || 'Apply Now'} →
                    </button>
                  </div>
                </div>
              ))
            ) : (
              <div className="dash-form-card" style={{ gridColumn: '1 / -1', textAlign: 'center', padding: 36, color: '#64748B' }}>
                No active personalized offers at this time. Maintain healthy account activity to unlock exclusive privileges.
              </div>
            )}
          </div>
        </div>
      )}

      {/* SUBTAB 1: CATALOG GRID */}
      {subTab === 'catalog' && (
        <div style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))',
          gap: 20,
        }}>
          {catalogList.map((service) => (
            <div
              key={service.code || service.name}
              className="dash-form-card"
              style={{
                display: 'flex',
                flexDirection: 'column',
                justifyContent: 'space-between',
                transition: 'transform 0.2s ease, box-shadow 0.2s ease',
              }}
            >
              <div>
                <span className="channel-badge" style={{ marginBottom: 10, display: 'inline-block' }}>
                  {service.code || 'SERVICE'}
                </span>
                <h3 style={{ fontSize: 16, fontWeight: 700, margin: '0 0 8px 0', color: 'var(--dark-primary)' }}>
                  {service.name}
                </h3>
                <p style={{ fontSize: 13, color: 'var(--text-secondary)', lineHeight: 1.5, margin: 0 }}>
                  {service.description}
                </p>
              </div>

              <div style={{ marginTop: 20, paddingTop: 14, borderTop: '1px solid var(--border-color)', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <span style={{ fontSize: 11, color: '#10B981', fontWeight: 700 }}>● Instant Submission</span>
                <button
                  type="button"
                  className="primary-btn"
                  style={{ padding: '8px 16px', fontSize: 12 }}
                  onClick={() => handleOpenRequest(service)}
                >
                  Request Service →
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* SUBTAB 2: MY SUBMITTED REQUESTS */}
      {subTab === 'requests' && (
        <div className="dash-form-card" style={{ width: '100%' }}>
          <h2 className="dash-form-title" style={{ margin: '0 0 4px 0' }}>Submitted Service Requests</h2>
          <p className="dash-form-sub" style={{ margin: '0 0 16px 0' }}>Real-time audit tracking and admin action updates for all requested services.</p>

          <div className="admin-table-container">
            <table className="admin-data-table">
              <thead>
                <tr>
                  <th>REQ ID</th>
                  <th>SERVICE</th>
                  <th>DETAILS / REASON</th>
                  <th>STATUS</th>
                  <th>ADMIN REMARKS</th>
                  <th>REQUESTED AT</th>
                  <th>PROCESSED AT</th>
                </tr>
              </thead>
              <tbody>
                {(!servicesData.requests || servicesData.requests.length === 0) ? (
                  <tr>
                    <td colSpan="7" style={{ textAlign: 'center', padding: '32px', color: 'var(--text-secondary)' }}>
                      No service requests submitted yet. Select a service from the Catalog tab to submit a request.
                    </td>
                  </tr>
                ) : (
                  servicesData.requests.map((req) => {
                    let badgeClass = 'pending';
                    if (req.status === 'APPROVED') badgeClass = 'active';
                    else if (req.status === 'REJECTED') badgeClass = 'inactive';

                    return (
                      <tr key={req.requestId}>
                        <td style={{ fontWeight: 700, fontFamily: 'monospace' }}>#{req.requestId}</td>
                        <td style={{ fontWeight: 600 }}>{req.serviceName || req.serviceCode}</td>
                        <td style={{ fontSize: 12, color: 'var(--text-secondary)', maxWidth: 260 }}>{req.requestDetails || 'Standard Request'}</td>
                        <td>
                          <span className={`status-pill ${badgeClass}`}>{req.status}</span>
                        </td>
                        <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{req.adminRemarks || 'Under Processing'}</td>
                        <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{req.requestedAt || '—'}</td>
                        <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{req.processedAt || '—'}</td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* SUBTAB 3: ACTIVE SERVICES */}
      {subTab === 'active' && (
        <div className="dash-form-card" style={{ width: '100%' }}>
          <h2 className="dash-form-title" style={{ margin: '0 0 4px 0' }}>Active Digital Banking Features</h2>
          <p className="dash-form-sub" style={{ margin: '0 0 16px 0' }}>Services and entitlements currently provisioned and active on your account.</p>

          <div className="admin-table-container">
            <table className="admin-data-table">
              <thead>
                <tr>
                  <th>SERVICE CODE</th>
                  <th>SERVICE NAME</th>
                  <th>PROVISION DETAILS</th>
                  <th>STATUS</th>
                  <th>ACTIVATED AT</th>
                </tr>
              </thead>
              <tbody>
                {(!servicesData.activeServices || servicesData.activeServices.length === 0) ? (
                  <tr>
                    <td colSpan="5" style={{ textAlign: 'center', padding: '32px', color: 'var(--text-secondary)' }}>
                      No standalone digital services activated yet. Submit requests from the catalog to activate features.
                    </td>
                  </tr>
                ) : (
                  servicesData.activeServices.map((act, idx) => (
                    <tr key={idx}>
                      <td>
                        <span className="channel-badge">{act.serviceCode}</span>
                      </td>
                      <td style={{ fontWeight: 600 }}>{act.serviceName}</td>
                      <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{act.metadata || 'Standard Digital Privileges'}</td>
                      <td>
                        <span className="status-pill active">{act.status || 'ACTIVE'}</span>
                      </td>
                      <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{act.activatedAt || 'Active'}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Request Modal */}
      {selectedService && (
        <div className="modal-backdrop" onClick={() => setSelectedService(null)}>
          <div className="login-modal-card" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 480 }}>
            <button
              type="button"
              className="modal-close-btn"
              onClick={() => setSelectedService(null)}
            >
              ×
            </button>

            <span className="modal-pretitle">SERVICE ACTIVATION REQUEST</span>
            <h2 className="modal-title" style={{ marginBottom: 4 }}>{selectedService.name}</h2>
            <p className="modal-description">{selectedService.description}</p>

            <form onSubmit={handleSubmitRequest} style={{ marginTop: 18 }}>
              <div className="dash-field-group">
                <label className="field-label">Additional Instructions / Account Notes</label>
                <textarea
                  className="dash-input"
                  rows="3"
                  placeholder="e.g. Deliver to registered office address; urgent issuance required; nominee details..."
                  value={requestDetails}
                  onChange={(e) => setRequestDetails(e.target.value)}
                  style={{ resize: 'vertical' }}
                />
              </div>

              <div style={{ marginTop: 20, display: 'flex', gap: 12 }}>
                <button
                  type="submit"
                  className="primary-btn full-width-btn"
                  disabled={submittingReq}
                >
                  {submittingReq ? 'Submitting Service Request…' : 'Submit Request →'}
                </button>
                <button
                  type="button"
                  className="secondary-btn"
                  onClick={() => setSelectedService(null)}
                >
                  Cancel
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

