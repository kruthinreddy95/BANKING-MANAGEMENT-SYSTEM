import React, { useState, useEffect } from 'react';
import { api } from '../api';

export default function SupportView({ user, triggerToast, onSwitchToAi }) {
  const [queriesList, setQueriesList] = useState([]);
  const [loading, setLoading] = useState(false);

  // Form State
  const [subject, setSubject] = useState('');
  const [category, setCategory] = useState('Account & Balance');
  const [message, setMessage] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const loadQueries = async () => {
    if (!user?.userId) return;
    setLoading(true);
    try {
      const res = await api.getSupport(user.userId);
      if (res && res.success && res.queries) {
        setQueriesList(res.queries);
      }
    } catch (e) {
      console.warn('Failed to load support queries:', e);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadQueries();
  }, [user?.userId]);

  const handleSubmitTicket = async (e) => {
    e.preventDefault();
    if (!subject.trim() || !message.trim()) {
      triggerToast('Please provide both a subject and detailed message.');
      return;
    }
    setSubmitting(true);
    try {
      const res = await api.submitSupportTicket({
        userId: user.userId,
        subject,
        category,
        message,
      });
      triggerToast(res?.message || 'Support ticket submitted successfully!');
      setSubject('');
      setMessage('');
      await loadQueries();
    } catch (err) {
      triggerToast(err.message || 'Failed to submit support ticket.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="support-tab-view" style={{ display: 'flex', flexDirection: 'column', gap: 24 }}>
      {/* Top Split: Raise Ticket Form & AI Assistant Promo */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(340px, 1fr))', gap: 24 }}>
        {/* Ticket Submission Card */}
        <div className="dash-form-card">
          <span className="card-top-tag">24/7 CUSTOMER ADVOCACY &amp; HELP DESK</span>
          <h2 className="dash-form-title">Raise Support Query &amp; Grievance</h2>
          <p className="dash-form-sub">Submit your query directly to our operations team with guaranteed SLA response times.</p>

          <form onSubmit={handleSubmitTicket} style={{ marginTop: 14 }}>
            <div className="dash-field-group">
              <label className="field-label">Query Subject *</label>
              <input
                type="text"
                className="dash-input"
                placeholder="e.g. UPI payment debited but not credited; Card replacement status..."
                value={subject}
                onChange={(e) => setSubject(e.target.value)}
                required
              />
            </div>

            <div className="dash-field-group">
              <label className="field-label">Issue Category</label>
              <select
                className="dash-input"
                value={category}
                onChange={(e) => setCategory(e.target.value)}
              >
                <option value="Account & Balance">Account &amp; Balance Verification</option>
                <option value="Transfers & UPI">Transfers, IMPS &amp; UPI Settlement</option>
                <option value="Cards & ATM">Debit Card, ATM &amp; PIN Issues</option>
                <option value="Savings & Fixed Deposits">Savings, FD &amp; Safety Lockers</option>
                <option value="Loans & Credit">Loans, EMI &amp; Credit Application</option>
                <option value="Demat & Trading">Demat, Stock Trading &amp; Portfolio</option>
                <option value="Technical & Security">Login, Biometrics &amp; Security</option>
                <option value="General Banking">General Inquiries &amp; Feedback</option>
              </select>
            </div>

            <div className="dash-field-group">
              <label className="field-label">Detailed Description *</label>
              <textarea
                className="dash-input"
                rows="4"
                placeholder="Please describe the issue in detail, including dates, transaction references, or error messages encountered..."
                value={message}
                onChange={(e) => setMessage(e.target.value)}
                required
                style={{ resize: 'vertical' }}
              />
            </div>

            <button
              type="submit"
              className="primary-btn full-width-btn"
              disabled={submitting}
              style={{ marginTop: 8 }}
            >
              {submitting ? 'Submitting Support Ticket…' : 'Submit Support Ticket →'}
            </button>
          </form>
        </div>

        {/* Right Info & AI Assistant Instant Resolution Card */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
          <div className="dash-form-card" style={{
            background: 'linear-gradient(135deg, #111110 0%, #2A2A28 100%)',
            color: '#FFFFFF',
            border: 'none',
          }}>
            <span style={{ fontSize: 11, letterSpacing: '1px', textTransform: 'uppercase', color: '#34D399', fontWeight: 700 }}>
              INSTANT RESOLUTION
            </span>
            <h3 style={{ fontSize: 20, fontWeight: 700, margin: '8px 0', color: '#FFFFFF' }}>
              Prefer Instant Automated Help?
            </h3>
            <p style={{ fontSize: 13, color: '#D1D5DB', lineHeight: 1.5, margin: '0 0 16px 0' }}>
              Our 24/7 SOUND AI Banking Assistant can answer questions about your balance, interest rates, daily UPI limits, and transaction statuses instantly without waiting in queue.
            </p>

            <button
              type="button"
              className="primary-btn"
              style={{
                backgroundColor: '#34D399',
                color: '#064E3B',
                borderColor: '#34D399',
                fontWeight: 700,
                width: '100%',
              }}
              onClick={onSwitchToAi}
            >
              Ask SOUND AI Assistant Now →
            </button>
          </div>

          <div className="dash-form-card">
            <span className="card-top-tag">SOUND ASSURANCE</span>
            <h3 style={{ fontSize: 16, fontWeight: 700, margin: '0 0 10px 0', color: 'var(--dark-primary)' }}>
              Support Commitments &amp; Escalation
            </h3>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <div style={{ display: 'flex', gap: 10 }}>
                <span style={{ color: '#10B981', fontWeight: 700 }}>✓</span>
                <div>
                  <strong style={{ fontSize: 13, color: 'var(--dark-primary)', display: 'block' }}>24-Hour Resolution Target</strong>
                  <span style={{ fontSize: 12, color: 'var(--text-secondary)' }}>Standard queries are reviewed and addressed within 1 business day.</span>
                </div>
              </div>
              <div style={{ display: 'flex', gap: 10 }}>
                <span style={{ color: '#10B981', fontWeight: 700 }}>✓</span>
                <div>
                  <strong style={{ fontSize: 13, color: 'var(--dark-primary)', display: 'block' }}>Direct Admin Portal Link</strong>
                  <span style={{ fontSize: 12, color: 'var(--text-secondary)' }}>Bank managers review tickets directly on the internal administrative console.</span>
                </div>
              </div>
              <div style={{ display: 'flex', gap: 10 }}>
                <span style={{ color: '#10B981', fontWeight: 700 }}>✓</span>
                <div>
                  <strong style={{ fontSize: 13, color: 'var(--dark-primary)', display: 'block' }}>Audit Trail &amp; Status Logs</strong>
                  <span style={{ fontSize: 12, color: 'var(--text-secondary)' }}>All resolution notes and timestamps are preserved in your customer account history.</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Ticket History Table */}
      <div className="dash-form-card" style={{ width: '100%' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
          <div>
            <h2 className="dash-form-title" style={{ margin: 0 }}>My Support Tickets &amp; Query History</h2>
            <p className="dash-form-sub" style={{ margin: '4px 0 0 0' }}>Track ticket progress, staff assignments, and written resolution responses.</p>
          </div>
          <button
            type="button"
            className="secondary-btn"
            onClick={loadQueries}
            disabled={loading}
          >
            {loading ? 'Refreshing…' : '↻ Refresh Tickets'}
          </button>
        </div>

        <div className="admin-table-container">
          <table className="admin-data-table">
            <thead>
              <tr>
                <th>TICKET ID</th>
                <th>SUBJECT</th>
                <th>QUERY CONTENT</th>
                <th>STATUS</th>
                <th>ADMIN RESOLUTION REMARKS</th>
                <th>DATE RAISED</th>
                <th>DATE RESOLVED</th>
              </tr>
            </thead>
            <tbody>
              {queriesList.length === 0 ? (
                <tr>
                  <td colSpan="7" style={{ textAlign: 'center', padding: '32px', color: 'var(--text-secondary)' }}>
                    {loading ? 'Loading support tickets…' : 'No queries raised yet. Fill in the form above if you have any questions or require assistance.'}
                  </td>
                </tr>
              ) : (
                queriesList.map((q) => {
                  const isResolved = q.status === 'RESOLVED';
                  return (
                    <tr key={q.queryId}>
                      <td style={{ fontWeight: 700, fontFamily: 'monospace' }}>#{q.queryId}</td>
                      <td style={{ fontWeight: 600 }}>{q.subject}</td>
                      <td style={{ fontSize: 12, color: 'var(--text-secondary)', maxWidth: 260 }}>{q.queryText}</td>
                      <td>
                        <span className={`status-pill ${isResolved ? 'active' : 'pending'}`}>
                          {q.status}
                        </span>
                      </td>
                      <td style={{ fontSize: 12, color: isResolved ? '#15803D' : 'var(--text-secondary)', fontWeight: isResolved ? 600 : 400 }}>
                        {q.resolutionText || 'Assigned to Support Representative'}
                      </td>
                      <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{q.requestedAt || '—'}</td>
                      <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{q.resolvedAt || '—'}</td>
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

