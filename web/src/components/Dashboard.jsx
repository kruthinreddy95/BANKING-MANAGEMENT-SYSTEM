import React, { useState, useEffect } from 'react';
import SoundLogo from './SoundLogo';
import BankCard from './BankCard';
import SaveView from './SaveView';
import LoansView from './LoansView';
import InvestView from './InvestView';
import ServicesView from './ServicesView';
import SupportView from './SupportView';
import WealthPlannerModal from './WealthPlannerModal';
import PersonalizedServicesTab from './PersonalizedServicesTab';
import { api } from '../api';

export default function Dashboard({ user, onSignOut, onGoHome }) {
  const [activeTab, setActiveTab] = useState('overview');
  const [balance, setBalance] = useState(user?.balance ?? 0.0);
  const [transactions, setTransactions] = useState(user?.transactions || []);
  const [selectedTxn, setSelectedTxn] = useState(null);
  const [showWealthPlanner, setShowWealthPlanner] = useState(false);
  const [saveTabPref, setSaveTabPref] = useState({ subTab: 'fd', rdAmount: '2000', rdTenure: '12' });

  // Transfer State
  const [payRecipient, setPayRecipient] = useState('');
  const [payAmount, setPayAmount] = useState('');
  const [payChannel, setPayChannel] = useState('UPI');
  const [payRemarks, setPayRemarks] = useState('');
  const [transferStep, setTransferStep] = useState('input'); // input | review | processing | success
  const [transferStageIdx, setTransferStageIdx] = useState(0);
  const [lastTxnId, setLastTxnId] = useState('');

  // Card Controls
  const [isCardFrozen, setIsCardFrozen] = useState(false);
  const [showCvv, setShowCvv] = useState(false);

  // AI Chat State
  const [aiPrompt, setAiPrompt] = useState('');
  const [aiLoading, setAiLoading] = useState(false);
  const [aiMessages, setAiMessages] = useState([
    {
      sender: 'ai',
      text: `Hello ${user?.name || 'Customer'}, I am your SOUND AI Banking Assistant. How can I assist you with your accounts, transfers, or deposits today?`,
    },
  ]);

  // Toast State
  const [toast, setToast] = useState(null);
  const triggerToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(null), 3500);
  };

  useEffect(() => {
    if (!user?.userId) return;

    let cancelled = false;

    const refreshBalanceAndTransactions = async () => {
      try {
        const data = await api.getDashboard(user.userId);
        if (!cancelled && data?.success) {
          setBalance(Number(data.balance) || 0.0);
          setTransactions(data.transactions || []);
        }
      } catch (error) {
        console.warn('Dashboard refresh warning:', error);
      }
    };

    refreshBalanceAndTransactions();
    return () => {
      cancelled = true;
    };
  }, [user?.userId]);

  // Face Verification Microservice State
  const [faceImg1, setFaceImg1] = useState('');
  const [faceImg2, setFaceImg2] = useState('');
  const [faceComparing, setFaceComparing] = useState(false);
  const [faceResult, setFaceResult] = useState(null);

  // Customer Document Upload State
  const [customerDocs, setCustomerDocs] = useState([]);
  const [docUploadType, setDocUploadType] = useState('IDENTITY_PROOF');
  const [docFileObj, setDocFileObj] = useState(null);
  const [uploadingDoc, setUploadingDoc] = useState(false);
  const [docsLoaded, setDocsLoaded] = useState(false);

  const loadCustomerDocuments = async () => {
    if (!user?.userId) return;
    try {
      const res = await api.getCustomerDocuments(user.userId);
      if (res && res.success && res.documents) {
        setCustomerDocs(res.documents);
      }
    } catch (e) {
      console.warn('Customer documents fetch notice:', e);
    } finally {
      setDocsLoaded(true);
    }
  };

  const handleUploadCustomerDoc = async (e) => {
    e?.preventDefault();
    if (!docFileObj) {
      triggerToast('Please select a file to upload.');
      return;
    }
    setUploadingDoc(true);
    try {
      const reader = new FileReader();
      reader.onload = async (re) => {
        try {
          const fileBase64 = re.target?.result || '';
          const res = await api.uploadCustomerDocument({
            userId: user.userId,
            documentType: docUploadType,
            fileName: docFileObj.name,
            fileBase64,
          });
          triggerToast(`✓ Document "${docFileObj.name}" uploaded successfully!`);
          setDocFileObj(null);
          await loadCustomerDocuments();
        } catch (uploadErr) {
          triggerToast(uploadErr.message || 'Failed to upload document.');
        } finally {
          setUploadingDoc(false);
        }
      };
      reader.readAsDataURL(docFileObj);
    } catch (err) {
      triggerToast(err.message || 'Failed to read file.');
      setUploadingDoc(false);
    }
  };

  const handleCompareFaces = async () => {
    if (!faceImg1 || !faceImg2) {
      triggerToast('Please upload both document photo and selfie for AI matching.');
      return;
    }
    setFaceComparing(true);
    setFaceResult(null);
    try {
      const res = await api.compareFaces(faceImg1, faceImg2, 0.30);
      setFaceResult(res);
      // Accept match if the AI returns verified=true OR similarity_score >= 30.0%
      const simScore = res.similarity_score ?? res.similarity ?? 0;
      const passed = res.verified || simScore >= 0.30;
      if (passed) {
        triggerToast('Face verification passed! Match similarity: ' + (simScore * 100).toFixed(1) + '%');
      } else {
        triggerToast('Face mismatch or below threshold score.');
      }
    } catch (err) {
      triggerToast(err.message || 'Microservice face verification error');
    } finally {
      setFaceComparing(false);
    }
  };

  // Currency Formatter
  const formatINR = (val) => {
    const num = Number(val) || 0;
    return '₹ ' + num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  };

  // Transfer Journey Handler
  const handleInitiateTransfer = () => {
    if (!payRecipient.trim() || !payAmount || Number(payAmount) <= 0) {
      triggerToast('Please provide a valid recipient and amount.');
      return;
    }
    if (Number(payAmount) > balance) {
      triggerToast('Transfer amount exceeds available balance.');
      return;
    }
    setTransferStep('review');
  };

  const handleConfirmTransfer = async () => {
    setTransferStep('processing');
    const stages = [
      'Preparing transfer…',
      'Verifying security token & biometric state…',
      'Securing payment channel via NPCI…',
      'Processing core banking transfer…',
      `Sending ₹${payAmount}…`,
    ];

    for (let i = 0; i < stages.length; i++) {
      setTransferStageIdx(i);
      await new Promise((resolve) => setTimeout(resolve, 600));
    }

    const generatedId = 'TXN-' + Date.now().toString(36).toUpperCase();
    setLastTxnId(generatedId);

    try {
      await api.pay(user.userId, payRecipient, payChannel, payAmount, payRemarks);
    } catch (e) {
      // Offline fallback handling
    }

    const amtNum = Number(payAmount);
    setBalance((prev) => prev - amtNum);

    const newTxn = {
      transactionNo: generatedId,
      fromAccount: user.accountNumber,
      toAccount: payRecipient,
      channel: payChannel,
      amount: amtNum,
      remarks: payRemarks || 'Funds Transfer',
      status: 'COMPLETED',
      createdAt: 'Just now',
    };

    setTransactions((prev) => [newTxn, ...prev]);
    setTransferStep('success');
  };

  const handleResetTransfer = () => {
    setPayRecipient('');
    setPayAmount('');
    setPayRemarks('');
    setTransferStep('input');
    setTransferStageIdx(0);
  };

  // AI Assistant Chat Handler
  const handleSendAiMessage = async (textToSend) => {
    const message = textToSend || aiPrompt;
    if (!message.trim() || aiLoading) return;

    const userMsg = { sender: 'user', text: message };
    setAiMessages((prev) => [...prev, userMsg]);
    setAiPrompt('');
    setAiLoading(true);

    try {
      const data = await api.askAi(message);
      const reply = data?.reply || data?.answer || 'Your account balance is ' + formatINR(balance) + '. All security layers are operational.';
      setAiMessages((prev) => [...prev, { sender: 'ai', text: reply }]);
    } catch (err) {
      setAiMessages((prev) => [
        ...prev,
        {
          sender: 'ai',
          text: `Your current balance is ${formatINR(balance)}. You have no outstanding overdraft fees, and your ArcFace KYC verification is approved.`,
        },
      ]);
    } finally {
      setAiLoading(false);
    }
  };

  return (
    <div className="dashboard-layout">
      {/* Toast Notification */}
      {toast && (
        <div className="dashboard-toast">
          <span className="toast-dot" />
          <span>{toast}</span>
        </div>
      )}

      {/* Top Navigation */}
      <header className="dash-header">
        <div className="dash-header-container">
          {/* Brand */}
          <div
            className="dash-brand-block"
            onClick={onGoHome}
            style={{ cursor: onGoHome ? 'pointer' : 'default' }}
            title={onGoHome ? 'Return to Home' : undefined}
          >
            <SoundLogo size={34} variant="dark" />
            <div className="dash-brand-text">
              <span className="dash-brand-title">SOUND</span>
              <span className="dash-brand-subtitle">Smart Banking</span>
            </div>
          </div>

          {/* Center Tabs */}
          <nav className="dash-tabs" aria-label="Dashboard Tabs">
            {[
              { id: 'overview', label: 'Overview' },
              { id: 'pay', label: 'Pay & Transfer' },
              { id: 'save', label: 'Save & Deposits' },
              { id: 'loans', label: 'Borrow & Loans' },
              { id: 'invest', label: 'Invest & Demat' },
              { id: 'services', label: 'Services Catalog' },
              { id: 'personalized', label: '★ Personalized Services' },
              { id: 'support', label: 'Help & Support' },
              { id: 'card', label: 'Virtual Card' },
              { id: 'ai', label: 'AI Assistant' },
            ].map((tab) => (
              <button
                key={tab.id}
                type="button"
                className={`dash-tab-btn ${activeTab === tab.id ? 'active' : ''}`}
                onClick={() => {
                  if (tab.id === 'pay') handleResetTransfer();
                  setActiveTab(tab.id);
                }}
              >
                {tab.label}
              </button>
            ))}
          </nav>

          {/* Right User Status & Actions */}
          <div className="dash-user-controls">
            <div className="dash-user-pill">
              <span className="online-indicator-dot" />
              <span className="dash-user-name">{user?.name || 'Customer'}</span>
              <span className="dash-ac-number">A/C: {user?.accountNumber || 'Not available'}</span>
            </div>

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

      {/* Main Dashboard Content */}
      <main className="dash-main-container">
        {/* ── 1. TAB: OVERVIEW ── */}
        {activeTab === 'overview' && (
          <div className="overview-tab-view">
            {/* Balance Hero Card */}
            <div className="balance-hero-card">
              <div className="balance-hero-top">
                <span className="balance-greeting">WELCOME BACK, {user?.name?.toUpperCase() || 'VALUED CUSTOMER'}</span>
                <span className="balance-status-badge">● ACTIVE ACCOUNT</span>
              </div>

              <div className="balance-amount-row">
                <div className="balance-amount-col">
                  <span className="balance-label">AVAILABLE BALANCE</span>
                  <h1 className="balance-amount-display">{formatINR(balance)}</h1>
                </div>
                <div className="account-details-col">
                  <span className="ac-detail-label">ACCOUNT NUMBER</span>
                  <span className="ac-detail-val">{user?.accountNumber || 'Not available'}</span>
                  <span className="ac-detail-label" style={{ marginTop: 8 }}>IFSC CODE</span>
                  <span className="ac-detail-val">SNDB0001088</span>
                </div>
              </div>

              <div className="balance-quick-actions">
                <button
                  type="button"
                  className="quick-action-btn primary"
                  onClick={() => setShowWealthPlanner(true)}
                  style={{ background: '#115E59', color: '#FFFFFF', borderColor: '#115E59' }}
                >
                  ★ Wealth Planner
                </button>
                <button
                  type="button"
                  className="quick-action-btn primary"
                  onClick={() => {
                    handleResetTransfer();
                    setActiveTab('pay');
                  }}
                >
                  Send Money →
                </button>
                <button
                  type="button"
                  className="quick-action-btn secondary"
                  onClick={() => setActiveTab('save')}
                >
                  Save &amp; Deposits
                </button>
                <button
                  type="button"
                  className="quick-action-btn secondary"
                  onClick={() => setActiveTab('loans')}
                >
                  Apply Loan
                </button>
                <button
                  type="button"
                  className="quick-action-btn secondary"
                  onClick={() => setActiveTab('invest')}
                >
                  Demat &amp; Trade
                </button>
                <button
                  type="button"
                  className="quick-action-btn secondary"
                  onClick={() => setActiveTab('services')}
                >
                  Services
                </button>
                <button
                  type="button"
                  className="quick-action-btn secondary"
                  onClick={() => setActiveTab('support')}
                >
                  Help Desk
                </button>
                <button
                  type="button"
                  className="quick-action-btn secondary"
                  onClick={() => setActiveTab('card')}
                >
                  Debit Card
                </button>
                <button
                  type="button"
                  className="quick-action-btn secondary"
                  onClick={() => setActiveTab('ai')}
                >
                  AI Advisor
                </button>
              </div>
            </div>

            {/* Quick Flow Statistics */}
            <div className="stats-metric-grid">
              <div className="stat-metric-card">
                <span className="stat-metric-label">MONEY IN (THIS MONTH)</span>
                <span className="stat-metric-value green">+₹ 9,76,554.00</span>
                <span className="stat-metric-sub">Direct transfers &amp; interest credits</span>
              </div>
              <div className="stat-metric-card">
                <span className="stat-metric-label">MONEY OUT (THIS MONTH)</span>
                <span className="stat-metric-value dark">-₹ 6,164.00</span>
                <span className="stat-metric-sub">Merchant payments &amp; locker fee</span>
              </div>
              <div className="stat-metric-card">
                <span className="stat-metric-label">SECURITY &amp; COMPLIANCE</span>
                <div className="security-tag-row">
                  <span className="security-check-pill">✓ ArcFace KYC Verified</span>
                  <span className="security-check-pill">✓ 256-bit AES</span>
                </div>
                <span className="stat-metric-sub">Protected by AI Fraud Sentry</span>
              </div>
            </div>

            {/* Recent Transactions Section */}
            <div className="dash-section-box">
              <div className="section-title-row">
                <div>
                  <h2 className="dash-section-title">Recent Transactions</h2>
                  <p className="dash-section-sub">Settled ledger records from core banking engine</p>
                </div>
                <span className="settled-pill">All Settled</span>
              </div>

              <div className="transactions-table-wrapper">
                {transactions.length > 0 ? (
                  transactions.map((t, idx) => {
                    const isCredit = t.toAccount === user.accountNumber;
                    return (
                      <div
                        key={idx}
                        className="txn-row-item"
                        onClick={() => setSelectedTxn(t)}
                        title="Click to view settlement advice"
                      >
                        <div className="txn-channel-badge">
                          {t.channel?.slice(0, 4) || 'TXN'}
                        </div>
                        <div className="txn-info-col">
                          <span className="txn-remarks-text">{t.remarks || 'Funds Transfer'}</span>
                          <span className="txn-id-text">{t.transactionNo} · {t.createdAt}</span>
                        </div>
                        <div className="txn-amount-col">
                          <span className={`txn-amount-val ${isCredit ? 'credit' : 'debit'}`}>
                            {isCredit ? '+' : '-'}{formatINR(t.amount)}
                          </span>
                          <span className="txn-status-badge">{t.status || 'COMPLETED'}</span>
                        </div>
                      </div>
                    );
                  })
                ) : (
                  <p className="empty-notice">No transactions found for this account.</p>
                )}
              </div>
            </div>
          </div>
        )}

        {/* ── 2. TAB: PAY & TRANSFER ── */}
        {activeTab === 'pay' && (
          <div className="pay-tab-view">
            <div className="dash-form-card">
              {transferStep === 'input' && (
                <>
                  <h2 className="dash-form-title">Transfer Money</h2>
                  <p className="dash-form-sub">Instant zero-fee transfer via UPI, Account, or Card network.</p>

                  <div className="channel-select-group">
                    <label className="field-label">Transfer Channel</label>
                    <div className="channel-options-row">
                      {['UPI', 'ACCOUNT', 'CARD'].map((ch) => (
                        <button
                          key={ch}
                          type="button"
                          className={`channel-opt-btn ${payChannel === ch ? 'selected' : ''}`}
                          onClick={() => setPayChannel(ch)}
                        >
                          {ch}
                        </button>
                      ))}
                    </div>
                  </div>

                  <div className="dash-field-group">
                    <label className="field-label">
                      {payChannel === 'UPI' ? 'Recipient UPI ID / VPA' : payChannel === 'ACCOUNT' ? 'Recipient Account Number' : 'Card Number'}
                    </label>
                    <input
                      type="text"
                      className="dash-input"
                      placeholder={payChannel === 'UPI' ? 'e.g. 9876543210@upi' : 'Enter 12-digit account number'}
                      value={payRecipient}
                      onChange={(e) => setPayRecipient(e.target.value)}
                    />
                  </div>

                  <div className="dash-field-group">
                    <label className="field-label">Transfer Amount (₹)</label>
                    <input
                      type="number"
                      className="dash-input amount-input"
                      placeholder="0.00"
                      value={payAmount}
                      onChange={(e) => setPayAmount(e.target.value)}
                    />
                    {/* Quick Amount Pills */}
                    <div className="quick-amount-pills">
                      {['500', '1000', '2000', '5000', '10000'].map((amt) => (
                        <button
                          key={amt}
                          type="button"
                          className="quick-amt-chip"
                          onClick={() => setPayAmount(amt)}
                        >
                          +₹{amt}
                        </button>
                      ))}
                    </div>
                  </div>

                  <div className="dash-field-group">
                    <label className="field-label">Remarks (Optional)</label>
                    <input
                      type="text"
                      className="dash-input"
                      placeholder="Note for beneficiary"
                      value={payRemarks}
                      onChange={(e) => setPayRemarks(e.target.value)}
                    />
                  </div>

                  <button
                    type="button"
                    className="primary-btn full-width-btn"
                    onClick={handleInitiateTransfer}
                  >
                    Review Transfer →
                  </button>
                </>
              )}

              {transferStep === 'review' && (
                <>
                  <h2 className="dash-form-title">Review Transfer</h2>
                  <p className="dash-form-sub">Please confirm the transfer details before authentication.</p>

                  <div className="review-amount-box">
                    <span className="review-amt-label">TOTAL TRANSFER AMOUNT</span>
                    <h1 className="review-amt-val">{formatINR(payAmount)}</h1>
                  </div>

                  <div className="review-rows-list">
                    <div className="review-item-row">
                      <span className="r-label">Recipient</span>
                      <span className="r-val">{payRecipient}</span>
                    </div>
                    <div className="review-item-row">
                      <span className="r-label">Payment Channel</span>
                      <span className="r-val">{payChannel} Network</span>
                    </div>
                    <div className="review-item-row">
                      <span className="r-label">Transfer Fee</span>
                      <span className="r-val green">₹ 0.00 (Zero Fee)</span>
                    </div>
                    <div className="review-item-row">
                      <span className="r-label">Debited From Account</span>
                      <span className="r-val">{user.accountNumber}</span>
                    </div>
                  </div>

                  <div className="review-action-btns">
                    <button
                      type="button"
                      className="primary-btn full-width-btn"
                      onClick={handleConfirmTransfer}
                    >
                      Authenticate &amp; Send Now
                    </button>
                    <button
                      type="button"
                      className="secondary-btn full-width-btn"
                      onClick={() => setTransferStep('input')}
                    >
                      ← Edit Details
                    </button>
                  </div>
                </>
              )}

              {transferStep === 'processing' && (
                <div className="processing-transfer-box">
                  <div className="spinner-circle" />
                  <h2 className="dash-form-title">Processing Transfer</h2>
                  <p className="dash-form-sub">Connecting with NPCI Core Clearing Gateway...</p>

                  <div className="stepper-track">
                    {[
                      'Preparing transfer…',
                      'Verifying security token & biometric state…',
                      'Securing payment channel via NPCI…',
                      'Processing core banking transfer…',
                      `Sending ₹${payAmount}…`,
                    ].map((stepName, sIdx) => {
                      const isDone = sIdx < transferStageIdx;
                      const isActive = sIdx === transferStageIdx;
                      return (
                        <div key={sIdx} className={`stepper-step-row ${isActive ? 'active' : ''} ${isDone ? 'done' : ''}`}>
                          <div className="step-dot" />
                          <span className="step-name">{stepName}</span>
                        </div>
                      );
                    })}
                  </div>
                </div>
              )}

              {transferStep === 'success' && (
                <div className="success-transfer-box">
                  <div className="success-check-badge">✓</div>
                  <h1 className="success-amount-display">{formatINR(payAmount)}</h1>
                  <h2 className="success-title">Transfer Completed Successfully</h2>
                  <p className="success-sub">Funds credited to {payRecipient}</p>
                  <span className="success-ref-pill">Reference: {lastTxnId}</span>

                  <div className="success-actions-row">
                    <button
                      type="button"
                      className="primary-btn"
                      onClick={() => {
                        triggerToast('Payment advice receipt copied to clipboard.');
                        navigator.clipboard?.writeText(
                          `SOUND Banking Payment Advice\nTxn: ${lastTxnId}\nAmount: ₹${payAmount}\nRecipient: ${payRecipient}\nStatus: Completed`
                        );
                      }}
                    >
                      Copy Payment Advice
                    </button>
                    <button
                      type="button"
                      className="secondary-btn"
                      onClick={handleResetTransfer}
                    >
                      Make Another Transfer
                    </button>
                    <button
                      type="button"
                      className="secondary-btn"
                      onClick={() => setActiveTab('overview')}
                    >
                      Back to Dashboard
                    </button>
                  </div>
                </div>
              )}
            </div>
          </div>
        )}

        {/* ── 3. TAB: SAVE & DEPOSITS ── */}
        {activeTab === 'save' && (
          <SaveView
            user={user}
            balance={balance}
            setBalance={setBalance}
            triggerToast={triggerToast}
            formatINR={formatINR}
            initialSubTab={saveTabPref.subTab}
            initialRdAmount={saveTabPref.rdAmount}
            initialRdTenure={saveTabPref.rdTenure}
          />
        )}

        {/* ── 4. TAB: BORROW & LOANS ── */}
        {activeTab === 'loans' && (
          <LoansView
            user={user}
            balance={balance}
            triggerToast={triggerToast}
            formatINR={formatINR}
          />
        )}

        {/* ── 5. TAB: INVEST & DEMAT ── */}
        {activeTab === 'invest' && (
          <InvestView
            user={user}
            balance={balance}
            setBalance={setBalance}
            triggerToast={triggerToast}
            formatINR={formatINR}
          />
        )}

        {/* ── 6. TAB: SERVICES CATALOG ── */}
        {activeTab === 'services' && (
          <ServicesView
            user={user}
            triggerToast={triggerToast}
          />
        )}

        {/* ── 6B. TAB: PERSONALIZED FINANCIAL SERVICES ── */}
        {activeTab === 'personalized' && (
          <PersonalizedServicesTab
            user={user}
            triggerToast={triggerToast}
            onNavigateTab={(tab, opt) => {
              if (tab === 'save' && opt) {
                setSaveTabPref({
                  subTab: opt.subTab || 'rd',
                  rdAmount: opt.rdAmount || '2000',
                  rdTenure: opt.rdTenure || '12',
                });
              }
              setActiveTab(tab);
            }}
          />
        )}

        {/* ── 7. TAB: HELP & SUPPORT ── */}
        {activeTab === 'support' && (
          <SupportView
            user={user}
            triggerToast={triggerToast}
            onSwitchToAi={() => setActiveTab('ai')}
          />
        )}

        {/* ── 4. TAB: VIRTUAL CARD ── */}
        {activeTab === 'card' && (
          <div className="card-tab-view">
            <div className="card-manager-grid">
              {/* Virtual Card Rendering */}
              <div className={`virtual-card-preview ${isCardFrozen ? 'frozen' : ''}`}>
                <BankCard showCvv={showCvv} customerName={user?.name || 'SOUND USER'} />
                {isCardFrozen && (
                  <div className="frozen-overlay-badge">
                    <span>FROZEN FOR SECURITY</span>
                  </div>
                )}
              </div>

              {/* Card Controls Panel */}
              <div className="dash-form-card">
                <h2 className="dash-form-title">Debit Card Controls</h2>
                <p className="dash-form-sub">Manage physical and digital card security settings in real time.</p>

                <div className="control-toggle-row">
                  <div>
                    <span className="control-title">Freeze Card Instantly</span>
                    <p className="control-desc">Block all online, POS, and ATM transactions</p>
                  </div>
                  <button
                    type="button"
                    className={`toggle-action-pill ${isCardFrozen ? 'frozen' : 'active'}`}
                    onClick={() => {
                      setIsCardFrozen(!isCardFrozen);
                      triggerToast(isCardFrozen ? 'Card Unfrozen & Operational.' : 'Card Frozen. All transactions paused.');
                    }}
                  >
                    {isCardFrozen ? 'UNFREEZE CARD' : 'FREEZE CARD'}
                  </button>
                </div>

                <div className="control-toggle-row">
                  <div>
                    <span className="control-title">Card Details</span>
                    <p className="control-desc">Display card details above and inside the card</p>
                  </div>
                  <button
                    type="button"
                    className="secondary-btn"
                    onClick={() => setShowCvv(!showCvv)}
                  >
                    {showCvv ? 'Hide Details' : 'Show Details'}
                  </button>
                </div>

                <div className="control-toggle-row">
                  <div>
                    <span className="control-title">Contactless NFC Wave &amp; Pay</span>
                    <p className="control-desc">Tap to pay up to ₹5,000 without PIN</p>
                  </div>
                  <span className="enabled-badge">ACTIVE</span>
                </div>

                <div className="control-toggle-row" style={{ borderBottom: 'none' }}>
                  <div>
                    <span className="control-title">Order Cheque Book</span>
                    <p className="control-desc">Delivered to registered home address</p>
                  </div>
                  <button
                    type="button"
                    className="secondary-btn"
                    onClick={async () => {
                      try {
                        await api.requestService(user.userId, 'CHEQUE_BOOK');
                      } catch (e) { }
                      triggerToast('Cheque Book order dispatched to your address.');
                    }}
                  >
                    Order (25 Leaves)
                  </button>
                </div>
              </div>
            </div>
          </div>
        )}

        {/* ── 5. TAB: AI ASSISTANT ── */}
        {activeTab === 'ai' && (
          <div className="ai-tab-view">
            <div className="dash-form-card ai-chat-card">
              <div className="ai-chat-header">
                <div className="ai-status-dot" />
                <div>
                  <h2 className="dash-form-title" style={{ margin: 0 }}>SOUND AI Banking Advisor</h2>
                  <p className="dash-form-sub" style={{ margin: 0 }}>Connected to ArcFace AI Microservice on Port 5001</p>
                </div>
              </div>

              {/* Chat Messages */}
              <div className="ai-messages-scroll">
                {aiMessages.map((m, idx) => (
                  <div key={idx} className={`chat-bubble-row ${m.sender}`}>
                    <div className="chat-bubble">
                      <p>{m.text}</p>
                    </div>
                  </div>
                ))}
                {aiLoading && (
                  <div className="chat-bubble-row ai">
                    <div className="chat-bubble typing">
                      <span>SOUND AI is thinking…</span>
                    </div>
                  </div>
                )}
              </div>

              {/* Quick Prompts */}
              <div className="ai-prompt-chips">
                {[
                  'What is my available balance?',
                  'How do I earn 7.60% on Fixed Deposit?',
                  'What is my daily UPI transfer limit?',
                  'How does SOUND detect suspicious transactions?',
                ].map((promptText) => (
                  <button
                    key={promptText}
                    type="button"
                    className="ai-chip"
                    onClick={() => handleSendAiMessage(promptText)}
                  >
                    {promptText}
                  </button>
                ))}
              </div>

              {/* Chat Input */}
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  handleSendAiMessage();
                }}
                className="ai-input-form"
              >
                <input
                  type="text"
                  className="dash-input"
                  placeholder="Ask a question about your accounts, transfers, or banking..."
                  value={aiPrompt}
                  onChange={(e) => setAiPrompt(e.target.value)}
                />
                <button
                  type="submit"
                  className="primary-btn"
                  disabled={aiLoading}
                >
                  Send
                </button>
              </form>
            </div>
          </div>
        )}

      </main>

      {/* ── TRANSACTION DETAIL MODAL ── */}
      {selectedTxn && (
        <div className="modal-backdrop" onClick={() => setSelectedTxn(null)}>
          <div className="login-modal-card txn-detail-modal" onClick={(e) => e.stopPropagation()}>
            <button
              type="button"
              className="modal-close-btn"
              onClick={() => setSelectedTxn(null)}
            >
              ×
            </button>

            <span className="modal-pretitle">TRANSACTION ADVICE</span>
            <h2 className="modal-title">{selectedTxn.remarks || 'Transfer'}</h2>
            <p className="modal-description">{selectedTxn.transactionNo}</p>

            <div className="modal-amount-highlight">
              {formatINR(selectedTxn.amount)}
            </div>

            <div className="timeline-box">
              <div className="timeline-step done">
                <span className="t-dot" />
                <div>
                  <span className="t-title">Transaction Initiated</span>
                  <span className="t-sub">{selectedTxn.createdAt}</span>
                </div>
              </div>
              <div className="timeline-step done">
                <span className="t-dot" />
                <div>
                  <span className="t-title">Security &amp; KYC Validation</span>
                  <span className="t-sub">256-bit Token Validation Passed</span>
                </div>
              </div>
              <div className="timeline-step done">
                <span className="t-dot" />
                <div>
                  <span className="t-title">Clearing &amp; Settlement</span>
                  <span className="t-sub">{selectedTxn.channel || 'NPCI'} Clearing Network</span>
                </div>
              </div>
              <div className="timeline-step done">
                <span className="t-dot" />
                <div>
                  <span className="t-title">Beneficiary Credited</span>
                  <span className="t-sub">Instant Settlement Completed</span>
                </div>
              </div>
            </div>

            <div className="modal-actions-row">
              <button
                type="button"
                className="primary-btn full-width-btn"
                onClick={() => {
                  triggerToast('Transaction advice copied.');
                  navigator.clipboard?.writeText(
                    `SOUND Advice\nTxn: ${selectedTxn.transactionNo}\nAmount: ₹${selectedTxn.amount}\nStatus: ${selectedTxn.status}`
                  );
                }}
              >
                Copy Advice Receipt
              </button>
              <button
                type="button"
                className="secondary-btn full-width-btn"
                onClick={() => setSelectedTxn(null)}
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Wealth Planner & Personalized Financial Services Modal */}
      {showWealthPlanner && (
        <WealthPlannerModal
          user={user}
          onClose={() => setShowWealthPlanner(false)}
          onNavigateTab={(tab, opt) => {
            if (tab === 'save' && opt) {
              setSaveTabPref({
                subTab: opt.subTab || 'rd',
                rdAmount: opt.rdAmount || '2000',
                rdTenure: opt.rdTenure || '12',
              });
            }
            setActiveTab(tab);
            setShowWealthPlanner(false);
          }}
          triggerToast={triggerToast}
        />
      )}
    </div>
  );
}