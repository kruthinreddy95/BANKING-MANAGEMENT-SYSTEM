import React, { useState, useEffect } from 'react';
import { api } from '../api';

export default function LoansView({ user, triggerToast, formatINR }) {
  const [loanType, setLoanType] = useState('PERSONAL');
  const [loanAmount, setLoanAmount] = useState('100000');
  const [loanTenure, setLoanTenure] = useState('12');
  const [loanPurpose, setLoanPurpose] = useState('');
  const [loanDocType, setLoanDocType] = useState('Salary Slip / Income Proof');
  const [loanDocFileName, setLoanDocFileName] = useState('');
  const [loanDocBase64, setLoanDocBase64] = useState('');
  const [loanDocSize, setLoanDocSize] = useState('');
  const [loanSubmitting, setLoanSubmitting] = useState(false);
  const [loanSuccessNotice, setLoanSuccessNotice] = useState(null);

  const [loansList, setLoansList] = useState([]);
  const [loadingLoans, setLoadingLoans] = useState(false);

  const loadLoans = async () => {
    if (!user?.userId) return;
    setLoadingLoans(true);
    try {
      const res = await api.getLoans(user.userId);
      if (res && res.success && res.loans) {
        setLoansList(res.loans);
      }
    } catch (e) {
      console.warn('Failed to load loans:', e);
    } finally {
      setLoadingLoans(false);
    }
  };

  useEffect(() => {
    loadLoans();
  }, [user?.userId]);

  const calculateEmi = () => {
    const P = Number(loanAmount) || 0;
    const N = Number(loanTenure) || 12;
    let annualRate = 10.5;
    if (loanType === 'HOME') annualRate = 8.5;
    else if (loanType === 'VEHICLE') annualRate = 9.2;
    else if (loanType === 'EDUCATION') annualRate = 9.0;
    else if (loanType === 'BUSINESS') annualRate = 11.5;

    const r = annualRate / (12 * 100);
    let emi = 0;
    if (r > 0 && N > 0 && P > 0) {
      emi = (P * r * Math.pow(1 + r, N)) / (Math.pow(1 + r, N) - 1);
    }
    const totalPayable = emi * N;
    const totalInterest = totalPayable - P;
    return {
      rate: annualRate,
      monthlyEmi: Math.round(emi),
      totalPayable: Math.round(totalPayable),
      totalInterest: Math.max(0, Math.round(totalInterest)),
    };
  };

  const handleLoanFileUpload = (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 10 * 1024 * 1024) {
      triggerToast('File size must be under 10MB');
      return;
    }
    setLoanDocFileName(file.name);
    setLoanDocSize((file.size / 1024).toFixed(0) + ' KB');
    const reader = new FileReader();
    reader.onload = (ev) => {
      setLoanDocBase64(ev.target?.result || '');
    };
    reader.readAsDataURL(file);
  };

  const handleApplyLoan = async (e) => {
    e.preventDefault();
    if (!loanAmount || Number(loanAmount) < 10000) {
      triggerToast('Minimum loan amount is ₹10,000');
      return;
    }
    if (!loanDocBase64) {
      triggerToast('Please upload a required verification document.');
      return;
    }
    setLoanSubmitting(true);
    try {
      const emiInfo = calculateEmi();
      const res = await api.applyLoan({
        userId: user.userId,
        loanType,
        amount: loanAmount,
        tenureMonths: loanTenure,
        purpose: loanPurpose || `${loanType} loan financing`,
        fileName: loanDocFileName || 'loan_verification_doc.pdf',
        fileBase64: loanDocBase64,
      });

      triggerToast(res?.message || 'Loan application submitted successfully!');
      setLoanSuccessNotice({
        loanId: 'LN-' + Date.now().toString(36).toUpperCase(),
        message: 'Application Submitted & Moved to Underwriting Verification',
        emi: emiInfo.monthlyEmi,
      });
      setLoanPurpose('');
      setLoanDocFileName('');
      setLoanDocBase64('');
      setLoanDocSize('');
      await loadLoans();
    } catch (err) {
      triggerToast(err.message || 'Failed to submit loan application.');
    } finally {
      setLoanSubmitting(false);
    }
  };

  const emiInfo = calculateEmi();

  return (
    <div className="loans-tab-view" style={{ display: 'flex', flexDirection: 'column', gap: 28 }}>
      <div className="loans-grid-container" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(340px, 1fr))', gap: 24 }}>
        {/* Loan Application Form */}
        <div className="dash-form-card">
          <span className="card-top-tag">INSTANT APPROVAL &amp; PAPERLESS CREDIT</span>
          <h2 className="dash-form-title">Apply for Personal &amp; Business Loan</h2>
          <p className="dash-form-sub">Low interest rates from 8.5% p.a. with fast disbursement directly to your account.</p>

          {loanSuccessNotice && (
            <div className="loan-success-banner" style={{
              padding: 16,
              borderRadius: 12,
              background: '#F0FDF4',
              border: '1px solid #BBF7D0',
              marginBottom: 20,
            }}>
              <strong style={{ color: '#166534', display: 'block', fontSize: 15 }}>✓ {loanSuccessNotice.message}</strong>
              <span style={{ fontSize: 13, color: '#15803D', marginTop: 4, display: 'block' }}>
                Application ID: <strong>{loanSuccessNotice.loanId}</strong> · Estimated Monthly EMI: <strong>₹{loanSuccessNotice.emi.toLocaleString('en-IN')}</strong>
              </span>
            </div>
          )}

          <form onSubmit={handleApplyLoan}>
            <div className="dash-field-group">
              <label className="field-label">Loan Type</label>
              <select
                className="dash-input"
                value={loanType}
                onChange={(e) => setLoanType(e.target.value)}
              >
                <option value="PERSONAL">Personal Loan (10.5% p.a.)</option>
                <option value="HOME">Home Loan (8.5% p.a.)</option>
                <option value="VEHICLE">Vehicle / Auto Loan (9.2% p.a.)</option>
                <option value="BUSINESS">Business Expansion Loan (11.5% p.a.)</option>
                <option value="EDUCATION">Education Loan (9.0% p.a.)</option>
              </select>
            </div>

            <div className="dash-field-group">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <label className="field-label">Loan Amount (₹)</label>
                <span style={{ fontSize: 12, color: 'var(--text-secondary)' }}>Min ₹10,000 · Max ₹50,00,000</span>
              </div>
              <input
                type="number"
                className="dash-input amount-input"
                placeholder="Enter loan amount"
                value={loanAmount}
                onChange={(e) => setLoanAmount(e.target.value)}
                min="10000"
                max="50000000"
                step="5000"
                required
              />
              <div className="quick-amount-pills" style={{ marginTop: 8, display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                {['100000', '250000', '500000', '1000000', '2500000'].map((amt) => (
                  <button
                    key={amt}
                    type="button"
                    className={`quick-amt-chip ${loanAmount === amt ? 'selected' : ''}`}
                    onClick={() => setLoanAmount(amt)}
                  >
                    ₹{(Number(amt) / 100000).toFixed(Number(amt) >= 100000 ? 1 : 0)}L
                  </button>
                ))}
              </div>
            </div>

            <div className="dash-field-group">
              <label className="field-label">Repayment Tenure (Months)</label>
              <select
                className="dash-input"
                value={loanTenure}
                onChange={(e) => setLoanTenure(e.target.value)}
              >
                <option value="6">6 Months (Half Year)</option>
                <option value="12">12 Months (1 Year)</option>
                <option value="24">24 Months (2 Years)</option>
                <option value="36">36 Months (3 Years)</option>
                <option value="48">48 Months (4 Years)</option>
                <option value="60">60 Months (5 Years)</option>
                <option value="120">120 Months (10 Years)</option>
              </select>
            </div>

            <div className="dash-field-group">
              <label className="field-label">Purpose of Loan</label>
              <input
                type="text"
                className="dash-input"
                placeholder="e.g. Higher studies, medical emergency, home renovation"
                value={loanPurpose}
                onChange={(e) => setLoanPurpose(e.target.value)}
                required
              />
            </div>

            {/* Document Upload Box */}
            <div className="dash-field-group" style={{
              border: '1px dashed var(--border-color)',
              borderRadius: 12,
              padding: 16,
              background: '#FAFAF8',
              marginTop: 12,
            }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                <label className="field-label" style={{ fontWeight: 600, margin: 0 }}>
                  Verification Document *
                </label>
                <span style={{ fontSize: 11, background: '#E0F2FE', color: '#0369A1', padding: '2px 8px', borderRadius: 10, fontWeight: 600 }}>
                  Mandatory
                </span>
              </div>

              <p style={{ fontSize: 12, color: 'var(--text-secondary)', margin: '0 0 12px 0' }}>
                Upload Salary Slip, Bank Statement, or ID proof (PDF, JPG, PNG up to 10MB)
              </p>

              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10, marginBottom: 12 }}>
                <select
                  className="dash-input"
                  value={loanDocType}
                  onChange={(e) => setLoanDocType(e.target.value)}
                  style={{ fontSize: 13 }}
                >
                  <option value="Salary Slip / Income Proof">Salary Slip (Last 3 Mos)</option>
                  <option value="Bank Statement">Bank Statement (Last 6 Mos)</option>
                  <option value="Aadhaar / ID Card">Aadhaar / Identity Proof</option>
                  <option value="ITR / Form 16">ITR / Form 16 (Tax Filing)</option>
                </select>

                <label className="secondary-btn" style={{
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  gap: 6,
                  cursor: 'pointer',
                  padding: '8px 12px',
                  fontSize: 13,
                  margin: 0,
                }}>
                  <span>📁 Select File</span>
                  <input
                    type="file"
                    accept=".pdf,image/png,image/jpeg,image/jpg"
                    onChange={handleLoanFileUpload}
                    style={{ display: 'none' }}
                  />
                </label>
              </div>

              {loanDocFileName ? (
                <div style={{
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  padding: '10px 14px',
                  borderRadius: 8,
                  background: '#FFFFFF',
                  border: '1px solid #10B981',
                }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <span style={{ fontSize: 18 }}>📄</span>
                    <div>
                      <span style={{ fontSize: 13, fontWeight: 600, color: '#111827', display: 'block' }}>
                        {loanDocFileName}
                      </span>
                      <span style={{ fontSize: 11, color: '#6B7280' }}>
                        {loanDocType} · {loanDocSize}
                      </span>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      setLoanDocFileName('');
                      setLoanDocBase64('');
                      setLoanDocSize('');
                    }}
                    style={{
                      background: 'none',
                      border: 'none',
                      color: '#DC2626',
                      fontSize: 12,
                      fontWeight: 600,
                      cursor: 'pointer',
                    }}
                  >
                    Remove
                  </button>
                </div>
              ) : (
                <div style={{
                  textAlign: 'center',
                  padding: '14px',
                  background: '#FFFFFF',
                  borderRadius: 8,
                  border: '1px dashed #E5E7EB',
                  color: '#9CA3AF',
                  fontSize: 12,
                }}>
                  No document attached. Please choose a file.
                </div>
              )}
            </div>

            <button
              type="submit"
              className="primary-btn full-width-btn"
              style={{ marginTop: 20 }}
              disabled={loanSubmitting}
            >
              {loanSubmitting ? 'Submitting Application & Verifying…' : 'Submit Loan Application →'}
            </button>
          </form>
        </div>

        {/* Live Interactive EMI Calculator */}
        <div className="dash-form-card" style={{ height: 'fit-content' }}>
          <span className="card-top-tag">REAL-TIME ESTIMATOR</span>
          <h2 className="dash-form-title">Live EMI Calculator</h2>
          <p className="dash-form-sub">Transparent breakdown of monthly repayment and interest charges.</p>

          <div style={{
            padding: '24px',
            background: 'var(--dark-primary, #111110)',
            borderRadius: 16,
            color: '#FFFFFF',
            marginTop: 16,
          }}>
            <span style={{ fontSize: 12, letterSpacing: '1px', opacity: 0.8, textTransform: 'uppercase', display: 'block' }}>
              Estimated Monthly Installment (EMI)
            </span>
            <div style={{ fontSize: 36, fontWeight: 700, margin: '8px 0 4px', fontFamily: 'var(--font-heading)' }}>
              ₹{emiInfo.monthlyEmi.toLocaleString('en-IN')}
              <span style={{ fontSize: 14, fontWeight: 400, opacity: 0.7 }}> / month</span>
            </div>
            <span style={{ fontSize: 12, opacity: 0.75 }}>
              at {emiInfo.rate}% p.a. for {loanTenure} months
            </span>

            <div style={{
              display: 'grid',
              gridTemplateColumns: '1fr 1fr',
              gap: 16,
              marginTop: 20,
              paddingTop: 16,
              borderTop: '1px solid rgba(255,255,255,0.15)',
            }}>
              <div>
                <span style={{ fontSize: 11, opacity: 0.7, textTransform: 'uppercase', display: 'block' }}>PRINCIPAL</span>
                <span style={{ fontSize: 16, fontWeight: 600 }}>₹{Number(loanAmount || 0).toLocaleString('en-IN')}</span>
              </div>
              <div>
                <span style={{ fontSize: 11, opacity: 0.7, textTransform: 'uppercase', display: 'block' }}>TOTAL INTEREST</span>
                <span style={{ fontSize: 16, fontWeight: 600, color: '#34D399' }}>₹{emiInfo.totalInterest.toLocaleString('en-IN')}</span>
              </div>
            </div>

            <div style={{
              marginTop: 16,
              paddingTop: 14,
              borderTop: '1px solid rgba(255,255,255,0.15)',
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
            }}>
              <span style={{ fontSize: 12, opacity: 0.8 }}>TOTAL PAYABLE AMOUNT</span>
              <strong style={{ fontSize: 18 }}>₹{emiInfo.totalPayable.toLocaleString('en-IN')}</strong>
            </div>
          </div>

          <div style={{ marginTop: 24, padding: 16, background: '#F8FAFC', borderRadius: 12, border: '1px solid #E2E8F0' }}>
            <strong style={{ fontSize: 13, color: '#0F172A', display: 'block', marginBottom: 4 }}>⚡ Direct Savings Disbursement</strong>
            <p style={{ fontSize: 12, color: '#64748B', margin: 0 }}>
              Once approved by admin, funds are credited instantly into your account <strong>{user?.accountNumber}</strong> with real-time SMS &amp; email advice.
            </p>
          </div>
        </div>
      </div>

      {/* Loan History Table */}
      <div className="dash-form-card" style={{ width: '100%' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
          <div>
            <h2 className="dash-form-title" style={{ margin: 0 }}>My Loan Applications &amp; History</h2>
            <p className="dash-form-sub" style={{ margin: '4px 0 0 0' }}>Track verification status, admin approvals, and disbursement timestamps.</p>
          </div>
          <button
            type="button"
            className="secondary-btn"
            onClick={loadLoans}
            disabled={loadingLoans}
          >
            {loadingLoans ? 'Refreshing…' : '↻ Refresh History'}
          </button>
        </div>

        <div className="admin-table-container">
          <table className="admin-data-table">
            <thead>
              <tr>
                <th>LOAN ID</th>
                <th>TYPE</th>
                <th>AMOUNT</th>
                <th>TENURE</th>
                <th>INTEREST</th>
                <th>DOCUMENT</th>
                <th>STATUS</th>
                <th>DATE REQUESTED</th>
                <th>REMARKS</th>
              </tr>
            </thead>
            <tbody>
              {loansList.length === 0 ? (
                <tr>
                  <td colSpan="9" style={{ textAlign: 'center', padding: '32px', color: 'var(--text-secondary)' }}>
                    {loadingLoans ? 'Loading loan history…' : 'No past loan applications found. Submit the application above to request funding.'}
                  </td>
                </tr>
              ) : (
                loansList.map((loan) => {
                  let badgeClass = 'pending';
                  if (loan.status === 'APPROVED') badgeClass = 'active';
                  else if (loan.status === 'REJECTED') badgeClass = 'inactive';

                  return (
                    <tr key={loan.loanId}>
                      <td style={{ fontWeight: 700, fontFamily: 'monospace' }}>#{loan.loanId}</td>
                      <td>
                        <span className="channel-badge">{loan.loanType}</span>
                      </td>
                      <td style={{ fontWeight: 600 }}>{formatINR(loan.amount)}</td>
                      <td>{loan.tenureMonths} Months</td>
                      <td>{loan.interestRate}% p.a.</td>
                      <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{loan.documentName || 'Declaration'}</td>
                      <td>
                        <span className={`status-pill ${badgeClass}`}>{loan.status}</span>
                      </td>
                      <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{loan.requestedAt || '—'}</td>
                      <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{loan.adminRemarks || 'Under Review'}</td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
