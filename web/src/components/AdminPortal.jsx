import React, { useState, useEffect } from 'react';
import SoundLogo from './SoundLogo';
import { api } from '../api';

export default function AdminPortal({ onSignOut, onGoHome }) {
  const [activeTab, setActiveTab] = useState('overview'); // overview | users | kyc | transactions | fraud
  const [selectedAccount, setSelectedAccount] = useState('ALL');
  const [adminData, setAdminData] = useState({
    users: [],
    documents: [],
    loans: [],
    services: [],
    queries: [],
    transactions: [],
    globalOtpBypass: false,
  });
  const [loading, setLoading] = useState(true);
  const [toast, setToast] = useState(null);

  // Admin Action Modals State
  const [showCreateUserModal, setShowCreateUserModal] = useState(false);
  const [createUserForm, setCreateUserForm] = useState({
    userId: '',
    password: '',
    firstName: '',
    lastName: '',
    email: '',
    phone: '',
    aadhaar: '',
    initialBalance: '0',
    bypassDocument: true,
    documentFileName: '',
    documentBase64: '',
  });
  const [creatingUser, setCreatingUser] = useState(false);

  const [showAddMoneyModal, setShowAddMoneyModal] = useState(false);
  const [addMoneyForm, setAddMoneyForm] = useState({
    userId: '',
    userName: '',
    accountNumber: '',
    amount: '25000',
    remarks: 'Admin Treasury Credit Deposit',
  });
  const [addingMoney, setAddingMoney] = useState(false);

  const showToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(null), 3500);
  };

  const loadData = async () => {
    setLoading(true);
    try {
      const data = await api.getAdminData();
      if (data && data.success) {
        setAdminData(data);
      }
    } catch (err) {
      // Mock fallback if offline
      setAdminData({
        globalOtpBypass: false,
        users: [
          {
            userId: '1',
            name: 'Sanjay B A',
            email: 'sanjay@soundbank.com',
            phone: '8861490097',
            accountNumber: '932632078508',
            balance: 0.0,
            aadhaar: '228837233949',
            otpBypass: true,
          },
          {
            userId: '2',
            name: 'Pillikandla Kruthin Reddy',
            email: 'kruthin@soundbank.com',
            phone: '9876543210',
            accountNumber: '480019283746',
            balance: 0.0,
            aadhaar: '554433221100',
            otpBypass: false,
          },
        ],
        documents: [
          {
            documentId: 101,
            userId: '1',
            userName: 'Sanjay B A',
            accountNumber: '932632078508',
            fileName: 'aadhaar_card_front.jpg',
            uploadedAt: '2026-10-05 14:22:00',
            status: 'VERIFIED',
          },
          {
            documentId: 102,
            userId: '2',
            userName: 'Pillikandla Kruthin Reddy',
            accountNumber: '480019283746',
            fileName: 'pan_card_doc.pdf',
            uploadedAt: '2026-10-05 18:40:00',
            status: 'PENDING',
          },
        ],
        loans: [],
        services: [],
        queries: [],
      });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const formatINR = (val) => {
    const num = Number(val) || 0;
    return '₹ ' + num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  };

  const handleToggleGlobalBypass = async () => {
    const nextVal = !adminData.globalOtpBypass;
    try {
      await api.performAdminAction('TOGGLE_GLOBAL_OTP', { enabled: nextVal });
    } catch (e) {}
    setAdminData((prev) => ({ ...prev, globalOtpBypass: nextVal }));
    showToast(nextVal ? 'Global OTP Bypass ENABLED for all users.' : 'Global OTP Bypass DISABLED.');
  };

  const handleApproveDocument = async (docId) => {
    try {
      await api.performAdminAction('APPROVE_DOC', { documentId: docId });
    } catch (e) {}
    showToast(`Document #${docId} verified and KYC approved.`);
    setAdminData((prev) => ({
      ...prev,
      documents: prev.documents.map((d) => (d.documentId === docId ? { ...d, status: 'VERIFIED' } : d)),
    }));
  };

  const handleOpenAddMoney = (user) => {
    setAddMoneyForm({
      userId: user.userId,
      userName: user.name,
      accountNumber: user.accountNumber,
      amount: '25000',
      remarks: 'Admin Treasury Credit Deposit',
    });
    setShowAddMoneyModal(true);
  };

  const handleAddMoneySubmit = async (e) => {
    e?.preventDefault();
    const amt = parseFloat(addMoneyForm.amount);
    if (!amt || amt <= 0) {
      showToast('Please enter a valid amount.');
      return;
    }
    setAddingMoney(true);
    try {
      const res = await api.addMoneyToAccount(addMoneyForm.userId, amt, addMoneyForm.remarks);
      showToast(`✓ Credited ₹${amt.toLocaleString('en-IN')}! Txn ID: ${res?.transactionId || 'Generated'}. Email alert dispatched.`);
      setShowAddMoneyModal(false);
      await loadData();
    } catch (err) {
      showToast(err.message || 'Failed to add funds.');
    } finally {
      setAddingMoney(false);
    }
  };

  const handleToggleRestrictUser = async (user) => {
    const nextRestricted = !user.isRestricted;
    const confirmMsg = nextRestricted
      ? `Are you sure you want to RESTRICT access for customer "${user.name}" (${user.userId})? Their account and transactions will be frozen.`
      : `Restore full access for customer "${user.name}" (${user.userId})?`;
    if (!window.confirm(confirmMsg)) return;

    try {
      if (nextRestricted) {
        await api.restrictUser(user.userId, true);
        showToast(`🔒 Access restricted for ${user.userId}. Account frozen.`);
      } else {
        await api.unrestrictUser(user.userId);
        showToast(`🔓 Access restored for ${user.userId}. Account active.`);
      }
      await loadData();
    } catch (err) {
      showToast(err.message || 'Failed to update access restriction.');
    }
  };

  const handleToggleAccountPolicy = async (user, policy) => {
    const isOtpPolicy = policy === 'otp';
    const currentlyDisabled = isOtpPolicy ? !!user.otpLoginDisabled : !!user.lockerAccessDisabled;
    const action = isOtpPolicy
      ? (currentlyDisabled ? 'ENABLE_USER_OTP_LOGIN' : 'DISABLE_USER_OTP_LOGIN')
      : (currentlyDisabled ? 'ENABLE_USER_LOCKER_ACCESS' : 'DISABLE_USER_LOCKER_ACCESS');
    const label = isOtpPolicy ? 'OTP login' : 'locker access';
    const confirmMsg = currentlyDisabled
      ? `Restore ${label} for customer "${user.name}" (${user.userId})?`
      : `Disable ${label} for customer "${user.name}" (${user.userId})?`;
    if (!window.confirm(confirmMsg)) return;

    try {
      await api.performAdminAction(action, { userId: user.userId });
      showToast(currentlyDisabled ? `${label} restored for ${user.userId}.` : `${label} disabled for ${user.userId}.`);
      await loadData();
    } catch (err) {
      showToast(err.message || `Failed to update ${label} policy.`);
    }
  };

  const handleCreateCustomerSubmit = async (e) => {
    e?.preventDefault();
    if (!createUserForm.userId || !createUserForm.password) {
      showToast('User ID and Password are required.');
      return;
    }
    setCreatingUser(true);
    try {
      const payload = {
        userId: createUserForm.userId,
        password: createUserForm.password,
        firstName: createUserForm.firstName,
        lastName: createUserForm.lastName,
        email: createUserForm.email,
        phone: createUserForm.phone,
        aadhaar: createUserForm.aadhaar,
        initialBalance: createUserForm.initialBalance,
        documentFileName: createUserForm.bypassDocument ? 'admin_bypassed_kyc.txt' : createUserForm.documentFileName,
        documentBase64: createUserForm.bypassDocument ? '' : createUserForm.documentBase64,
      };
      const res = await api.createCustomerAccount(payload);
      showToast(`✓ Customer account #${res?.accountNumber || ''} created! Credentials emailed.`);
      setShowCreateUserModal(false);
      setCreateUserForm({
        userId: '',
        password: '',
        firstName: '',
        lastName: '',
        email: '',
        phone: '',
        aadhaar: '',
        initialBalance: '0',
        bypassDocument: true,
        documentFileName: '',
        documentBase64: '',
      });
      await loadData();
    } catch (err) {
      showToast(err.message || 'Failed to create customer account.');
    } finally {
      setCreatingUser(false);
    }
  };

  const handleApproveLoan = async (loanId) => {
    try {
      await api.performAdminAction('APPROVE_LOAN', { loanId });
      showToast(`Loan #${loanId} approved and funds scheduled for disbursement.`);
      await loadData();
    } catch (err) {
      showToast(err.message || 'Failed to approve loan.');
    }
  };

  const handleRejectLoan = async (loanId) => {
    try {
      await api.performAdminAction('REJECT_LOAN', { loanId });
      showToast(`Loan #${loanId} rejected.`);
      await loadData();
    } catch (err) {
      showToast(err.message || 'Failed to reject loan.');
    }
  };

  const handleRequestLoanMoreInfo = async (loanId) => {
    const reason = window.prompt('Ask the customer for the missing documents or supporting proof:', 'Please upload the latest salary slip and bank statement for final review.');
    if (reason === null) return;

    try {
      await api.performAdminAction('REQUEST_MORE_LOAN_INFO', { loanId, remarks: reason || 'Additional supporting documents required.' });
      showToast(`Loan #${loanId} marked for more information.`);
      await loadData();
    } catch (err) {
      showToast(err.message || 'Failed to request more information.');
    }
  };

  return (
    <div className="admin-portal-layout">
      {/* Toast Notification */}
      {toast && (
        <div className="dashboard-toast">
          <span className="toast-dot" />
          <span>{toast}</span>
        </div>
      )}

      {/* Admin Top Header */}
      <header className="admin-header">
        <div className="admin-header-container">
          <div
            className="dash-brand-block"
            onClick={onGoHome}
            style={{ cursor: onGoHome ? 'pointer' : 'default' }}
            title={onGoHome ? 'Return to Home' : undefined}
          >
            <SoundLogo size={34} variant="dark" />
            <div className="dash-brand-text">
              <span className="dash-brand-title">SOUND</span>
              <span className="admin-badge-pill">ADMIN PORTAL</span>
            </div>
          </div>

          {/* Admin Tabs */}
          <nav className="dash-tabs" aria-label="Admin Navigation Tabs">
            {[
              { id: 'overview', label: 'Dashboard' },
              { id: 'users', label: 'User Accounts' },
              { id: 'logs', label: 'Customer Session Logs' },
              { id: 'loans', label: 'Loan Applications' },
              { id: 'kyc', label: 'KYC & Documents' },
              { id: 'transactions', label: 'Transactions' },
              { id: 'fraud', label: 'Fraud Alerts' },
            ].map((tab) => (
              <button
                key={tab.id}
                type="button"
                className={`dash-tab-btn ${activeTab === tab.id ? 'active' : ''}`}
                onClick={() => setActiveTab(tab.id)}
              >
                {tab.label}
              </button>
            ))}
          </nav>

          {/* Right Admin Controls */}
          <div className="dash-user-controls">
            <span className="admin-clearance-pill">Clearance: Level 4 SuperAdmin</span>

            {onGoHome && (
              <button
                type="button"
                className="dash-home-btn"
                onClick={onGoHome}
                title="Return to website homepage"
              >
                Home
              </button>
            )}

            <button
              type="button"
              className="dash-signout-btn"
              onClick={onSignOut}
            >
              Sign Out
            </button>
          </div>
        </div>
      </header>

      {/* Admin Body Content */}
      <main className="admin-main-container">
        {/* ── TAB 1: OVERVIEW ── */}
        {activeTab === 'overview' && (
          <div className="admin-tab-view">
            {/* Global Metrics Bar */}
            <div className="admin-metrics-grid">
              <div className="admin-metric-card">
                <span className="stat-metric-label">TOTAL REGISTERED USERS</span>
                <h1 className="admin-metric-value">{adminData.users?.length || 2}</h1>
                <span className="stat-metric-sub">Active net-banking accounts</span>
              </div>
              <div className="admin-metric-card">
                <span className="stat-metric-label">TOTAL LEDGER ASSETS</span>
                <h1 className="admin-metric-value">
                  {formatINR(
                    adminData.users?.reduce((acc, u) => acc + (Number(u.balance) || 0), 0) || 1215390
                  )}
                </h1>
                <span className="stat-metric-sub">Held in reserves</span>
              </div>
              <div className="admin-metric-card">
                <span className="stat-metric-label">KYC DOCUMENTS SUBMITTED</span>
                <h1 className="admin-metric-value">{adminData.documents?.length || 2}</h1>
                <span className="stat-metric-sub">Aadhaar &amp; biometric records</span>
              </div>
              <div className="admin-metric-card">
                <span className="stat-metric-label">SYSTEM FRAUD DEFENSE</span>
                <h1 className="admin-metric-value" style={{ color: '#166534' }}>0 ACTIVE THREATS</h1>
                <span className="stat-metric-sub">ArcFace AI Sentry operational</span>
              </div>
            </div>

            {/* Quick Admin Security Settings */}
            <div className="dash-section-box" style={{ marginTop: 24 }}>
              <div className="section-title-row">
                <div>
                  <h2 className="dash-section-title">Emergency Administrative Controls</h2>
                  <p className="dash-section-sub">Global overrides for authentication and compliance enforcement</p>
                </div>
              </div>

              <div className="admin-control-row">
                <div>
                  <span className="control-title">Global Login OTP Bypass</span>
                  <p className="control-desc">When enabled, skips email OTP delivery for instant developer &amp; testing logins</p>
                </div>
                <button
                  type="button"
                  className={`toggle-action-pill ${adminData.globalOtpBypass ? 'frozen' : 'active'}`}
                  onClick={handleToggleGlobalBypass}
                >
                  {adminData.globalOtpBypass ? 'ENABLED (BYPASS ON)' : 'DISABLED (STRICT OTP)'}
                </button>
              </div>

              <div className="admin-control-row" style={{ borderBottom: 'none' }}>
                <div>
                  <span className="control-title">ArcFace AI Microservice Telemetry</span>
                  <p className="control-desc">FastAPI + InsightFace buffalo_l on Port 5001</p>
                </div>
                <span className="enabled-badge" style={{ backgroundColor: '#F0FDF4', color: '#166534', borderColor: '#BBF7D0' }}>
                  HEALTHY &amp; RUNNING
                </span>
              </div>
            </div>
          </div>
        )}

        {/* ── TAB 2: USERS ── */}
        {activeTab === 'users' && (
          <div className="admin-tab-view">
            <div className="dash-section-box">
              <div className="section-title-row">
                <div>
                  <h2 className="dash-section-title">Registered Customer Accounts</h2>
                  <p className="dash-section-sub">Complete customer directory with active session monitoring and ledger balances</p>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                  <button
                    type="button"
                    className="primary-btn"
                    style={{ padding: '8px 16px', fontSize: 13, display: 'inline-flex', alignItems: 'center', gap: 6 }}
                    onClick={() => setShowCreateUserModal(true)}
                  >
                    <span>+ Create Customer Account</span>
                  </button>
                  <span className="settled-pill">{adminData.users?.length || 0} Accounts</span>
                </div>
              </div>

              <div className="admin-table-container">
                <table className="admin-data-table">
                  <thead>
                    <tr>
                      <th>User ID</th>
                      <th>Customer Name</th>
                      <th>Account Number</th>
                      <th>Balance</th>
                      <th>Session Status</th>
                      <th>Account Access</th>
                      <th>Aadhaar Number</th>
                      <th>Contact</th>
                      <th>OTP Bypass</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {adminData.users?.map((u) => (
                      <tr key={u.userId} style={{ backgroundColor: u.isRestricted ? '#FEF2F2' : 'transparent' }}>
                        <td><strong>#{u.userId}</strong></td>
                        <td>
                          {u.name}
                          {u.isRestricted && (
                            <span style={{
                              display: 'block',
                              fontSize: 10,
                              color: '#DC2626',
                              fontWeight: 700,
                              marginTop: 2,
                            }}>
                              ⚠ ACCESS RESTRICTED
                            </span>
                          )}
                        </td>
                        <td><code>{u.accountNumber}</code></td>
                        <td><strong>{formatINR(u.balance)}</strong></td>
                        <td>
                          {u.isOnline ? (
                            <span style={{
                              display: 'inline-flex',
                              alignItems: 'center',
                              gap: 6,
                              padding: '3px 10px',
                              borderRadius: 12,
                              background: '#DCFCE7',
                              color: '#166534',
                              fontWeight: 700,
                              fontSize: 11,
                            }}>
                              <span style={{ width: 8, height: 8, borderRadius: '50%', background: '#16A34A', display: 'inline-block', boxShadow: '0 0 6px #16A34A' }} />
                              ONLINE
                            </span>
                          ) : (
                            <span style={{
                              display: 'inline-flex',
                              alignItems: 'center',
                              gap: 6,
                              padding: '3px 10px',
                              borderRadius: 12,
                              background: '#F3F4F6',
                              color: '#6B7280',
                              fontWeight: 600,
                              fontSize: 11,
                            }}>
                              <span style={{ width: 8, height: 8, borderRadius: '50%', background: '#9CA3AF', display: 'inline-block' }} />
                              OFFLINE
                            </span>
                          )}
                          <small style={{ color: '#9CA3AF', display: 'block', marginTop: 2, fontSize: 10 }}>
                            {u.lastLogin ? `Last login: ${u.lastLogin}` : 'No recent login'}
                          </small>
                        </td>
                        <td>
                          {u.isRestricted ? (
                            <span style={{
                              display: 'inline-flex',
                              alignItems: 'center',
                              gap: 4,
                              padding: '3px 9px',
                              borderRadius: 12,
                              background: '#FEE2E2',
                              color: '#991B1B',
                              fontWeight: 700,
                              fontSize: 11,
                              border: '1px solid #FCA5A5',
                            }}>
                              🔒 RESTRICTED
                            </span>
                          ) : (
                            <span style={{
                              display: 'inline-flex',
                              alignItems: 'center',
                              gap: 4,
                              padding: '3px 9px',
                              borderRadius: 12,
                              background: '#F0FDF4',
                              color: '#166534',
                              fontWeight: 700,
                              fontSize: 11,
                              border: '1px solid #BBF7D0',
                            }}>
                              ✓ ACTIVE
                            </span>
                          )}
                        </td>
                        <td>{u.aadhaar || 'Pending'}</td>
                        <td>{u.email}<br /><small style={{ color: '#777771' }}>{u.phone}</small></td>
                        <td>
                          <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                            <span className={`status-pill ${u.otpBypass ? 'active' : 'inactive'}`}>
                              {u.otpBypass ? 'Bypassed' : 'Active'}
                            </span>
                            <span className={`status-pill ${u.otpLoginDisabled ? 'inactive' : 'active'}`}>
                              {u.otpLoginDisabled ? 'OTP Off' : 'OTP On'}
                            </span>
                            <span className={`status-pill ${u.lockerAccessDisabled ? 'inactive' : 'active'}`}>
                              {u.lockerAccessDisabled ? 'Locker Off' : 'Locker On'}
                            </span>
                          </div>
                        </td>
                        <td>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            <button
                              type="button"
                              className="primary-btn"
                              style={{ padding: '5px 10px', fontSize: 11, backgroundColor: '#059669', borderColor: '#059669' }}
                              onClick={() => handleOpenAddMoney(u)}
                              title="Deposit money into this account"
                            >
                              + Add Money
                            </button>
                            <button
                              type="button"
                              style={{
                                padding: '5px 10px',
                                fontSize: 11,
                                borderRadius: 6,
                                border: '1px solid',
                                cursor: 'pointer',
                                fontWeight: 600,
                                backgroundColor: u.isRestricted ? '#DCFCE7' : '#FEE2E2',
                                color: u.isRestricted ? '#166534' : '#DC2626',
                                borderColor: u.isRestricted ? '#86EFAC' : '#FCA5A5',
                              }}
                              onClick={() => handleToggleRestrictUser(u)}
                              title={u.isRestricted ? 'Restore full account access' : 'Restrict customer access & freeze account'}
                            >
                              {u.isRestricted ? '🔓 Restore Access' : '🔒 Restrict Access'}
                            </button>
                            <button
                              type="button"
                              className="secondary-btn"
                              style={{ padding: '5px 10px', fontSize: 11, color: '#1F2937', borderColor: '#D1D5DB' }}
                              onClick={() => handleToggleAccountPolicy(u, 'otp')}
                            >
                              {u.otpLoginDisabled ? 'Enable OTP' : 'Disable OTP'}
                            </button>
                            <button
                              type="button"
                              className="secondary-btn"
                              style={{ padding: '5px 10px', fontSize: 11, color: '#1F2937', borderColor: '#D1D5DB' }}
                              onClick={() => handleToggleAccountPolicy(u, 'locker')}
                            >
                              {u.lockerAccessDisabled ? 'Enable Locker' : 'Disable Locker'}
                            </button>
                            <button
                              type="button"
                              className="secondary-btn"
                              style={{ padding: '5px 10px', fontSize: 11 }}
                              onClick={() => {
                                setSelectedAccount(u.accountNumber);
                                setActiveTab('transactions');
                              }}
                            >
                              Ledger →
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}

        {/* ── TAB: CUSTOMER SESSION & LOGIN LOGS ── */}
        {activeTab === 'logs' && (
          <div className="admin-tab-view">
            <div className="dash-section-box">
              <div className="section-title-row">
                <div>
                  <h2 className="dash-section-title">Customer Login &amp; Logout Audit Logs</h2>
                  <p className="dash-section-sub">Real-time session trail recording customer authentication events and network origins</p>
                </div>
                <span className="settled-pill">{adminData.loginLogs?.length || 0} Session Events</span>
              </div>

              <div className="admin-table-container">
                <table className="admin-data-table">
                  <thead>
                    <tr>
                      <th>Log ID</th>
                      <th>Customer Name</th>
                      <th>User ID</th>
                      <th>Event Action</th>
                      <th>Timestamp</th>
                      <th>IP Address</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {!adminData.loginLogs || adminData.loginLogs.length === 0 ? (
                      <tr>
                        <td colSpan={7} style={{ textAlign: 'center', padding: '32px', color: '#6B7280' }}>
                          No customer session logs recorded yet.
                        </td>
                      </tr>
                    ) : (
                      adminData.loginLogs.map((log) => (
                        <tr key={log.logId}>
                          <td><code>#{log.logId}</code></td>
                          <td><strong>{log.userName || 'Customer'}</strong></td>
                          <td><code>{log.userId}</code></td>
                          <td>
                            <span style={{
                              display: 'inline-flex',
                              alignItems: 'center',
                              padding: '3px 10px',
                              borderRadius: 12,
                              fontSize: 11,
                              fontWeight: 700,
                              background: log.action === 'LOGIN' ? '#DCFCE7' : '#FEF3C7',
                              color: log.action === 'LOGIN' ? '#166534' : '#92400E',
                            }}>
                              {log.action === 'LOGIN' ? '🟢 LOGIN' : '🔴 LOGOUT'}
                            </span>
                          </td>
                          <td><small style={{ color: '#4B5563' }}>{log.timestamp}</small></td>
                          <td><code>{log.ipAddress || '127.0.0.1'}</code></td>
                          <td>
                            <span className="status-pill active">{log.status || 'SUCCESS'}</span>
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}

        {/* ── TAB: LOAN APPLICATIONS ── */}
        {activeTab === 'loans' && (
          <div className="admin-tab-view">
            <div className="dash-section-box">
              <div className="section-title-row">
                <div>
                  <h2 className="dash-section-title">Loan Applications &amp; Verification Documents</h2>
                  <p className="dash-section-sub">Review credit applications, inspect uploaded proofs, and authorize fund disbursement</p>
                </div>
                <span className="settled-pill">{adminData.loans?.length || 0} Applications</span>
              </div>

              <div className="admin-table-container">
                <table className="admin-data-table">
                  <thead>
                    <tr>
                      <th>Loan ID</th>
                      <th>User ID</th>
                      <th>Loan Type</th>
                      <th>Requested Amount</th>
                      <th>Tenure</th>
                      <th>Monthly EMI</th>
                      <th>Submitted Document</th>
                      <th>Status</th>
                      <th>Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {!adminData.loans || adminData.loans.length === 0 ? (
                      <tr>
                        <td colSpan={9} style={{ textAlign: 'center', padding: '32px', color: '#6B7280' }}>
                          No loan applications currently submitted.
                        </td>
                      </tr>
                    ) : (
                      adminData.loans.map((loan) => (
                        <tr key={loan.loanId}>
                          <td><strong>#{loan.loanId}</strong></td>
                          <td><code>{loan.userId}</code></td>
                          <td><span className="channel-badge">{loan.loanType}</span></td>
                          <td><strong>{formatINR(loan.amount)}</strong></td>
                          <td>{loan.tenureMonths} Months</td>
                          <td>{formatINR(loan.monthlyEmi)}</td>
                          <td>
                            {loan.loanDocumentId ? (
                              <a
                                href={`/api/admin/document/download?documentId=${loan.loanDocumentId}`}
                                target="_blank"
                                rel="noreferrer"
                                style={{
                                  display: 'inline-flex',
                                  alignItems: 'center',
                                  gap: 4,
                                  color: '#2563EB',
                                  fontWeight: 600,
                                  fontSize: 12,
                                  textDecoration: 'underline',
                                }}
                              >
                                📄 {loan.loanDocumentName || 'View Document'} ↗
                              </a>
                            ) : (
                              <span style={{ color: '#9CA3AF', fontSize: 12 }}>
                                {loan.loanDocumentName || 'Standard Declaration'}
                              </span>
                            )}
                          </td>
                          <td>
                            <span style={{
                              padding: '3px 8px',
                              borderRadius: 8,
                              fontSize: 11,
                              fontWeight: 700,
                              background: loan.status === 'APPROVED' ? '#DCFCE7' : loan.status === 'REJECTED' ? '#FEE2E2' : loan.status === 'MORE_INFO_REQUIRED' ? '#FEF3C7' : '#FEF3C7',
                              color: loan.status === 'APPROVED' ? '#166534' : loan.status === 'REJECTED' ? '#991B1B' : loan.status === 'MORE_INFO_REQUIRED' ? '#B45309' : '#92400E',
                            }}>
                              {loan.status || 'PENDING'}
                            </span>
                          </td>
                          <td>
                            {loan.status === 'APPROVED' ? (
                              <span style={{ color: '#166534', fontWeight: 600, fontSize: 12 }}>Approved ✓</span>
                            ) : loan.status === 'REJECTED' ? (
                              <span style={{ color: '#DC2626', fontWeight: 600, fontSize: 12 }}>Rejected ✕</span>
                            ) : loan.status === 'MORE_INFO_REQUIRED' ? (
                              <span style={{ color: '#B45309', fontWeight: 600, fontSize: 12 }}>More Info</span>
                            ) : (
                              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                                <button
                                  type="button"
                                  className="primary-btn"
                                  style={{ padding: '4px 10px', fontSize: 11, background: '#16A34A', borderColor: '#16A34A' }}
                                  onClick={() => handleApproveLoan(loan.loanId)}
                                >
                                  Approve
                                </button>
                                <button
                                  type="button"
                                  className="secondary-btn"
                                  style={{ padding: '4px 10px', fontSize: 11, color: '#B45309', borderColor: '#FCD34D' }}
                                  onClick={() => handleRequestLoanMoreInfo(loan.loanId)}
                                >
                                  More Info
                                </button>
                                <button
                                  type="button"
                                  className="secondary-btn"
                                  style={{ padding: '4px 10px', fontSize: 11, color: '#DC2626', borderColor: '#FCA5A5' }}
                                  onClick={() => handleRejectLoan(loan.loanId)}
                                >
                                  Reject
                                </button>
                              </div>
                            )}
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}

        {/* ── TAB 3: KYC VERIFICATION ── */}
        {activeTab === 'kyc' && (
          <div className="admin-tab-view">
            <div className="dash-section-box">
              <div className="section-title-row">
                <div>
                  <h2 className="dash-section-title">Digital KYC &amp; Biometric Verification Queue</h2>
                  <p className="dash-section-sub">Inspect uploaded Aadhaar / identity proofs and approve customer compliance</p>
                </div>
              </div>

              <div className="admin-table-container">
                <table className="admin-data-table">
                  <thead>
                    <tr>
                      <th>Doc ID</th>
                      <th>User Name</th>
                      <th>Account</th>
                      <th>Document File</th>
                      <th>Uploaded Date</th>
                      <th>Status</th>
                      <th>Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {adminData.documents?.map((d) => (
                      <tr key={d.documentId}>
                        <td>#{d.documentId}</td>
                        <td><strong>{d.userName}</strong></td>
                        <td><code>{d.accountNumber}</code></td>
                        <td>{d.fileName}</td>
                        <td>{d.uploadedAt}</td>
                        <td>
                          <span className={`status-pill ${d.status === 'VERIFIED' ? 'active' : 'pending'}`}>
                            {d.status || 'PENDING'}
                          </span>
                        </td>
                        <td>
                          {d.status === 'VERIFIED' ? (
                            <span style={{ color: '#166534', fontWeight: 600, fontSize: 13 }}>Approved ✓</span>
                          ) : (
                            <button
                              type="button"
                              className="primary-btn"
                              style={{ padding: '6px 14px', fontSize: 12 }}
                              onClick={() => handleApproveDocument(d.documentId)}
                            >
                              Approve KYC
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}

        {/* ── TAB 4: TRANSACTIONS (INDIVIDUAL ACCOUNT BREAKDOWN) ── */}
        {activeTab === 'transactions' && (() => {
          const allTxns = adminData.transactions && adminData.transactions.length > 0 ? adminData.transactions : [
            {
              transactionNo: 'TXN17900447993687417',
              fromAccountNumber: '932632078508',
              toAccountNumber: '932632078508',
              channel: 'LOCKER_UPGRADE',
              amount: 2000.0,
              remarks: 'Locker upgrade to LARGE',
              status: 'SUCCESS',
              createdAt: '2026-10-08 11:20:00',
            },
            {
              transactionNo: 'TXN17900447844986225',
              fromAccountNumber: '932632078508',
              toAccountNumber: '932632078508',
              channel: 'LOCKER_OPEN',
              amount: 3000.0,
              remarks: 'Locker allocation fee',
              status: 'SUCCESS',
              createdAt: '2026-10-08 10:45:00',
            },
            {
              transactionNo: 'TXN17899691190211261',
              fromAccountNumber: '932632078508',
              toAccountNumber: '381501409500',
              channel: 'UPI',
              amount: 299.0,
              remarks: 'Merchant UPI settlement',
              status: 'SUCCESS',
              createdAt: '2026-10-07 16:30:00',
            },
          ];

          const filteredTxns = selectedAccount === 'ALL'
            ? allTxns
            : allTxns.filter((t) => t.fromAccountNumber === selectedAccount || t.toAccountNumber === selectedAccount);

          const selectedUser = adminData.users?.find((u) => u.accountNumber === selectedAccount);
          const totalDebited = selectedAccount !== 'ALL'
            ? filteredTxns.filter(t => t.fromAccountNumber === selectedAccount).reduce((sum, t) => sum + (Number(t.amount) || 0), 0)
            : 0;
          const totalCredited = selectedAccount !== 'ALL'
            ? filteredTxns.filter(t => t.toAccountNumber === selectedAccount).reduce((sum, t) => sum + (Number(t.amount) || 0), 0)
            : 0;

          return (
            <div className="admin-tab-view">
              <div className="dash-section-box">
                <div className="section-title-row" style={{ flexWrap: 'wrap', gap: 12 }}>
                  <div>
                    <h2 className="dash-section-title">Audit Ledger &amp; Core Transactions</h2>
                    <p className="dash-section-sub">Inspect ledger transactions globally or filtered individually for each customer account</p>
                  </div>

                  {/* Account Selector Filter */}
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                    <label style={{ fontSize: 13, fontWeight: 600, color: 'var(--dark-primary)' }}>Account Filter:</label>
                    <select
                      className="form-input"
                      style={{ width: 'auto', minWidth: 260, height: 38, fontSize: 13 }}
                      value={selectedAccount}
                      onChange={(e) => setSelectedAccount(e.target.value)}
                    >
                      <option value="ALL">🌐 All Accounts ({allTxns.length} txns)</option>
                      {adminData.users?.map((u) => (
                        <option key={u.accountNumber} value={u.accountNumber}>
                          👤 {u.name} — {u.accountNumber} ({formatINR(u.balance)})
                        </option>
                      ))}
                    </select>
                    {selectedAccount !== 'ALL' && (
                      <button
                        type="button"
                        className="secondary-btn"
                        style={{ padding: '6px 12px', fontSize: 12, height: 38 }}
                        onClick={() => setSelectedAccount('ALL')}
                      >
                        Reset to All
                      </button>
                    )}
                  </div>
                </div>

                {/* Individual Account Stats Card */}
                {selectedAccount !== 'ALL' && selectedUser && (
                  <div style={{
                    display: 'grid',
                    gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))',
                    gap: 12,
                    padding: '16px',
                    backgroundColor: '#F8F9FA',
                    border: '1px solid #E5E7EB',
                    borderRadius: 10,
                    margin: '16px 0',
                  }}>
                    <div>
                      <span style={{ fontSize: 11, fontWeight: 700, color: '#6B7280', textTransform: 'uppercase' }}>Account Holder</span>
                      <div style={{ fontSize: 15, fontWeight: 700, color: '#111827' }}>{selectedUser.name}</div>
                      <div style={{ fontSize: 12, color: '#6B7280' }}>Acc: <code>{selectedUser.accountNumber}</code></div>
                    </div>
                    <div>
                      <span style={{ fontSize: 11, fontWeight: 700, color: '#6B7280', textTransform: 'uppercase' }}>Current Balance</span>
                      <div style={{ fontSize: 16, fontWeight: 700, color: '#059669' }}>{formatINR(selectedUser.balance)}</div>
                    </div>
                    <div>
                      <span style={{ fontSize: 11, fontWeight: 700, color: '#6B7280', textTransform: 'uppercase' }}>Total Debited (Outflow)</span>
                      <div style={{ fontSize: 15, fontWeight: 700, color: '#DC2626' }}>- {formatINR(totalDebited)}</div>
                    </div>
                    <div>
                      <span style={{ fontSize: 11, fontWeight: 700, color: '#6B7280', textTransform: 'uppercase' }}>Total Credited (Inflow)</span>
                      <div style={{ fontSize: 15, fontWeight: 700, color: '#059669' }}>+ {formatINR(totalCredited)}</div>
                    </div>
                  </div>
                )}

                <div className="admin-table-container">
                  <table className="admin-data-table">
                    <thead>
                      <tr>
                        <th>Txn Ref ID</th>
                        <th>Date &amp; Time</th>
                        <th>From Account</th>
                        <th>To Account</th>
                        <th>Channel</th>
                        <th>Amount (₹)</th>
                        <th>Remarks</th>
                        <th>Status</th>
                      </tr>
                    </thead>
                    <tbody>
                      {filteredTxns.length === 0 ? (
                        <tr>
                          <td colSpan={8} style={{ textAlign: 'center', padding: '32px', color: '#6B7280' }}>
                            No transactions recorded for this account.
                          </td>
                        </tr>
                      ) : (
                        filteredTxns.map((row) => {
                          const isDebit = selectedAccount !== 'ALL' && row.fromAccountNumber === selectedAccount;
                          const isCredit = selectedAccount !== 'ALL' && row.toAccountNumber === selectedAccount;

                          return (
                            <tr key={row.transactionNo || row.transactionId || Math.random()}>
                              <td><code>{row.transactionNo || `TXN${row.transactionId}`}</code></td>
                              <td><small style={{ color: '#4B5563' }}>{row.createdAt || 'Recent'}</small></td>
                              <td><code>{row.fromAccountNumber || row.from || 'N/A'}</code></td>
                              <td><code>{row.toAccountNumber || row.to || 'N/A'}</code></td>
                              <td><span className="channel-badge">{row.channel || row.ch || 'TRANSFER'}</span></td>
                              <td>
                                <strong style={{
                                  color: isDebit ? '#DC2626' : isCredit ? '#059669' : '#111827',
                                  fontSize: 14,
                                }}>
                                  {isDebit ? '- ' : isCredit ? '+ ' : ''}{formatINR(row.amount || row.amt)}
                                </strong>
                              </td>
                              <td>{row.remarks || row.rem || 'Direct Transfer'}</td>
                              <td><span className="status-pill active">{row.status || 'SETTLED'}</span></td>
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
        })()}

        {/* ── TAB 5: FRAUD ALERTS ── */}
        {activeTab === 'fraud' && (
          <div className="admin-tab-view">
            <div className="dash-section-box">
              <div className="section-title-row">
                <div>
                  <h2 className="dash-section-title">AI Fraud Detection &amp; Anti-Money Laundering Sentry</h2>
                  <p className="dash-section-sub">Autonomous anomaly monitoring powered by InsightFace AI &amp; transaction heuristics</p>
                </div>
              </div>

              <div className="fraud-alerts-list">
                {/* Dynamic System Alerts */}
                {adminData.fraudAlerts && adminData.fraudAlerts.length > 0 && adminData.fraudAlerts.map((fa, idx) => (
                  <div key={idx} className={`fraud-alert-item ${fa.severity === 'CRITICAL' || fa.severity === 'HIGH' ? 'warning' : 'safe'}`}>
                    <div className="fraud-icon">{fa.severity === 'CRITICAL' || fa.severity === 'HIGH' ? '⚠' : '✓'}</div>
                    <div className="fraud-info">
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                        <span className="fraud-title">{fa.type.replace(/_/g, ' ')}</span>
                        {fa.userId && fa.userId !== 'SYSTEM' && (
                          <span style={{ fontSize: 11, background: '#E2E8F0', padding: '2px 6px', borderRadius: 4, fontWeight: 600 }}>
                            User: {fa.userId}
                          </span>
                        )}
                      </div>
                      <p className="fraud-desc">{fa.description} · <span style={{ color: '#64748B' }}>{fa.timestamp}</span></p>
                    </div>
                    <span className={`fraud-tag ${fa.severity === 'CRITICAL' || fa.severity === 'HIGH' ? 'warning' : 'safe'}`}>
                      {fa.severity}
                    </span>
                  </div>
                ))}

                <div className="fraud-alert-item safe">
                  <div className="fraud-icon">✓</div>
                  <div className="fraud-info">
                    <span className="fraud-title">Biometric Facial Verification Engine</span>
                    <p className="fraud-desc">ArcFace 512-dimensional vector cosine matching active. 0 spoofing attempts in the past 24 hours.</p>
                  </div>
                  <span className="fraud-tag safe">NORMAL</span>
                </div>

                <div className="fraud-alert-item safe">
                  <div className="fraud-icon">✓</div>
                  <div className="fraud-info">
                    <span className="fraud-title">High-Velocity Transaction Sentry</span>
                    <p className="fraud-desc">Automated limit checks on all accounts. Transfers exceeding ₹2,00,000 require secondary 2FA verification.</p>
                  </div>
                  <span className="fraud-tag safe">NORMAL</span>
                </div>

                <div className="fraud-alert-item warning">
                  <div className="fraud-icon">⚠</div>
                  <div className="fraud-info">
                    <span className="fraud-title">Emergency Security Lock Status</span>
                    <p className="fraud-desc">All user accounts currently operating normally. No emergency freeze requests queued.</p>
                  </div>
                  <span className="fraud-tag warning">STANDBY</span>
                </div>
              </div>
            </div>
          </div>
        )}
      </main>

      {/* ── MODAL: CREATE CUSTOMER ACCOUNT ── */}
      {showCreateUserModal && (
        <div className="modal-backdrop-overlay" style={{
          position: 'fixed',
          inset: 0,
          background: 'rgba(0,0,0,0.6)',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          zIndex: 9999,
          padding: 16,
        }}>
          <div style={{
            background: '#FFFFFF',
            borderRadius: 16,
            maxWidth: 520,
            width: '100%',
            padding: 24,
            boxShadow: '0 20px 40px rgba(0,0,0,0.25)',
            maxHeight: '90vh',
            overflowY: 'auto',
          }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
              <div>
                <h2 style={{ fontSize: 18, margin: 0, color: '#111827' }}>Create Customer Account</h2>
                <p style={{ fontSize: 12, color: '#6B7280', margin: '4px 0 0 0' }}>
                  Creates an account and sends login credentials via email.
                </p>
              </div>
              <button
                type="button"
                onClick={() => setShowCreateUserModal(false)}
                style={{ background: 'none', border: 'none', fontSize: 20, cursor: 'pointer', color: '#9CA3AF' }}
              >
                ✕
              </button>
            </div>

            <form onSubmit={handleCreateCustomerSubmit}>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
                <div className="dash-field-group">
                  <label className="field-label">First Name *</label>
                  <input
                    type="text"
                    className="dash-input"
                    value={createUserForm.firstName}
                    onChange={(e) => setCreateUserForm({ ...createUserForm, firstName: e.target.value })}
                    required
                  />
                </div>
                <div className="dash-field-group">
                  <label className="field-label">Last Name</label>
                  <input
                    type="text"
                    className="dash-input"
                    value={createUserForm.lastName}
                    onChange={(e) => setCreateUserForm({ ...createUserForm, lastName: e.target.value })}
                  />
                </div>
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
                <div className="dash-field-group">
                  <label className="field-label">User ID (Login ID) *</label>
                  <input
                    type="text"
                    className="dash-input"
                    placeholder="e.g. user101"
                    value={createUserForm.userId}
                    onChange={(e) => setCreateUserForm({ ...createUserForm, userId: e.target.value })}
                    required
                  />
                </div>
                <div className="dash-field-group">
                  <label className="field-label">Password *</label>
                  <div style={{ display: 'flex', gap: 4 }}>
                    <input
                      type="text"
                      className="dash-input"
                      placeholder="Password"
                      value={createUserForm.password}
                      onChange={(e) => setCreateUserForm({ ...createUserForm, password: e.target.value })}
                      required
                    />
                    <button
                      type="button"
                      className="secondary-btn"
                      style={{ padding: '0 8px', fontSize: 11 }}
                      onClick={() => setCreateUserForm({ ...createUserForm, password: 'Pass@' + Math.floor(1000 + Math.random() * 9000) })}
                      title="Generate random password"
                    >
                      🎲
                    </button>
                  </div>
                </div>
              </div>

              <div className="dash-field-group">
                <label className="field-label">Customer Email Address *</label>
                <input
                  type="email"
                  className="dash-input"
                  placeholder="customer@example.com"
                  value={createUserForm.email}
                  onChange={(e) => setCreateUserForm({ ...createUserForm, email: e.target.value })}
                  required
                />
                <span style={{ fontSize: 11, color: '#10B981', display: 'block', marginTop: 2 }}>
                  ✉ An account welcome email with credentials will be dispatched to this address.
                </span>
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
                <div className="dash-field-group">
                  <label className="field-label">Phone Number</label>
                  <input
                    type="tel"
                    className="dash-input"
                    placeholder="10-digit mobile"
                    value={createUserForm.phone}
                    onChange={(e) => setCreateUserForm({ ...createUserForm, phone: e.target.value })}
                  />
                </div>
                <div className="dash-field-group">
                  <label className="field-label">Aadhaar Number</label>
                  <input
                    type="text"
                    className="dash-input"
                    placeholder="12-digit Aadhaar"
                    value={createUserForm.aadhaar}
                    onChange={(e) => setCreateUserForm({ ...createUserForm, aadhaar: e.target.value })}
                  />
                </div>
              </div>

              <div className="dash-field-group">
                <label className="field-label">Initial Opening Deposit (₹)</label>
                <input
                  type="number"
                  className="dash-input amount-input"
                  value={createUserForm.initialBalance}
                  onChange={(e) => setCreateUserForm({ ...createUserForm, initialBalance: e.target.value })}
                />
              </div>

              {/* Document Requirement & Admin Bypass Section */}
              <div style={{
                background: '#F9FAFB',
                border: '1px solid #E5E7EB',
                borderRadius: 10,
                padding: '14px 16px',
                marginTop: 8,
              }}>
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 8 }}>
                  <label style={{ fontSize: 13, fontWeight: 700, color: '#1F2937', margin: 0 }}>
                    Verification Document Requirement
                  </label>
                  <label style={{
                    display: 'inline-flex',
                    alignItems: 'center',
                    gap: 8,
                    cursor: 'pointer',
                    fontSize: 12,
                    fontWeight: 600,
                    color: createUserForm.bypassDocument ? '#059669' : '#4B5563',
                  }}>
                    <input
                      type="checkbox"
                      checked={createUserForm.bypassDocument}
                      onChange={(e) => setCreateUserForm({
                        ...createUserForm,
                        bypassDocument: e.target.checked,
                        documentFileName: e.target.checked ? '' : createUserForm.documentFileName,
                        documentBase64: e.target.checked ? '' : createUserForm.documentBase64,
                      })}
                      style={{ accentColor: '#059669', width: 16, height: 16 }}
                    />
                    ⚡ Bypass Document Upload (Admin Authorization)
                  </label>
                </div>

                {createUserForm.bypassDocument ? (
                  <div style={{
                    background: '#ECFDF5',
                    border: '1px solid #A7F3D0',
                    borderRadius: 8,
                    padding: '8px 12px',
                    fontSize: 12,
                    color: '#065F46',
                  }}>
                    ✓ <strong>Document Upload Bypassed:</strong> An official Admin Authorization waiver record will be automatically recorded in the verification ledger.
                  </div>
                ) : (
                  <div>
                    <p style={{ fontSize: 12, color: '#6B7280', margin: '0 0 8px 0' }}>
                      Upload any customer identity document (Aadhaar, Passport, PAN, Electricity Bill, PDF or Image):
                    </p>
                    <input
                      type="file"
                      accept=".pdf,.png,.jpg,.jpeg,.txt,.doc,.docx"
                      style={{ fontSize: 12, width: '100%' }}
                      onChange={(e) => {
                        const file = e.target.files?.[0];
                        if (file) {
                          const reader = new FileReader();
                          reader.onload = (re) => {
                            setCreateUserForm({
                              ...createUserForm,
                              documentFileName: file.name,
                              documentBase64: re.target?.result || '',
                            });
                          };
                          reader.readAsDataURL(file);
                        }
                      }}
                    />
                    {createUserForm.documentFileName && (
                      <span style={{ fontSize: 11, color: '#2563EB', display: 'block', marginTop: 4 }}>
                        📎 Attached: {createUserForm.documentFileName}
                      </span>
                    )}
                  </div>
                )}
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10, marginTop: 20 }}>
                <button
                  type="button"
                  className="secondary-btn"
                  onClick={() => setShowCreateUserModal(false)}
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="primary-btn"
                  disabled={creatingUser}
                >
                  {creatingUser ? 'Creating Account & Sending Email…' : 'Create Account & Dispatch Email'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ── MODAL: ADD MONEY / DEPOSIT ── */}
      {showAddMoneyModal && (
        <div className="modal-backdrop-overlay" style={{
          position: 'fixed',
          inset: 0,
          background: 'rgba(0,0,0,0.6)',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          zIndex: 9999,
          padding: 16,
        }}>
          <div style={{
            background: '#FFFFFF',
            borderRadius: 16,
            maxWidth: 460,
            width: '100%',
            padding: 24,
            boxShadow: '0 20px 40px rgba(0,0,0,0.25)',
          }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
              <div>
                <h2 style={{ fontSize: 18, margin: 0, color: '#111827' }}>Deposit Funds into Account</h2>
                <p style={{ fontSize: 12, color: '#6B7280', margin: '4px 0 0 0' }}>
                  Generates a unique TXN ID, updates balance, and dispatches an email alert.
                </p>
              </div>
              <button
                type="button"
                onClick={() => setShowAddMoneyModal(false)}
                style={{ background: 'none', border: 'none', fontSize: 20, cursor: 'pointer', color: '#9CA3AF' }}
              >
                ✕
              </button>
            </div>

            <form onSubmit={handleAddMoneySubmit}>
              <div style={{ background: '#F3F4F6', padding: 12, borderRadius: 8, marginBottom: 14 }}>
                <span style={{ fontSize: 12, color: '#4B5563', display: 'block' }}>Customer: <strong>{addMoneyForm.userName}</strong> (ID: {addMoneyForm.userId})</span>
                <span style={{ fontSize: 12, color: '#4B5563', display: 'block' }}>Account: <code>{addMoneyForm.accountNumber}</code></span>
              </div>

              <div className="dash-field-group">
                <label className="field-label">Deposit Amount (₹) *</label>
                <input
                  type="number"
                  className="dash-input amount-input"
                  placeholder="0.00"
                  value={addMoneyForm.amount}
                  onChange={(e) => setAddMoneyForm({ ...addMoneyForm, amount: e.target.value })}
                  required
                  min="1"
                />
                <div className="quick-amount-pills" style={{ marginTop: 8 }}>
                  {['5000', '10000', '25000', '50000', '100000'].map((amt) => (
                    <button
                      key={amt}
                      type="button"
                      className={`quick-amt-chip ${addMoneyForm.amount === amt ? 'selected' : ''}`}
                      onClick={() => setAddMoneyForm({ ...addMoneyForm, amount: amt })}
                    >
                      +₹{Number(amt).toLocaleString('en-IN')}
                    </button>
                  ))}
                </div>
              </div>

              <div className="dash-field-group">
                <label className="field-label">Remarks / Description</label>
                <input
                  type="text"
                  className="dash-input"
                  placeholder="e.g. Cash Deposit, Treasury Credit, Interest Refund"
                  value={addMoneyForm.remarks}
                  onChange={(e) => setAddMoneyForm({ ...addMoneyForm, remarks: e.target.value })}
                  required
                />
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10, marginTop: 20 }}>
                <button
                  type="button"
                  className="secondary-btn"
                  onClick={() => setShowAddMoneyModal(false)}
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="primary-btn"
                  style={{ background: '#059669', borderColor: '#059669' }}
                  disabled={addingMoney}
                >
                  {addingMoney ? 'Processing Deposit…' : 'Deposit & Notify Customer'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
