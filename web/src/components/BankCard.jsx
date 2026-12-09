import React from 'react';

export default function BankCard({ showCvv = false, customerName = 'SOUND USER' }) {
  return (
    <div className="bank-card-wrapper">
      <div className="card-details-rail">
        <div className="card-detail-chip">
          <span className="card-detail-label">CVV</span>
          <span className="card-detail-value">{showCvv ? '842' : '•••'}</span>
        </div>
        <div className="card-detail-chip">
          <span className="card-detail-label">CARD NO.</span>
          <span className="card-detail-value">•••• 2048</span>
        </div>
      </div>

      <div className="bank-card">
        <div className="card-top-row">
          <div className="card-brand-badge">
            <span className="card-brand-name">SOUND</span>
            <span className="card-tier-label">PLATINUM</span>
          </div>
          <div className="card-contactless-icon" aria-hidden="true">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor">
              <path
                d="M8.5 16.5C9.5 15.5 10 14 10 12C10 10 9.5 8.5 8.5 7.5"
                strokeWidth="1.8"
                strokeLinecap="round"
              />
              <path
                d="M12 19C13.5 17.5 14.5 15 14.5 12C14.5 9 13.5 6.5 12 5"
                strokeWidth="1.8"
                strokeLinecap="round"
              />
              <path
                d="M15.5 21.5C17.8 19.2 19 15.8 19 12C19 8.2 17.8 4.8 15.5 2.5"
                strokeWidth="1.8"
                strokeLinecap="round"
              />
            </svg>
          </div>
        </div>

        <div className="card-chip-container">
          <div className="card-chip">
            <div className="card-chip-line-h" />
            <div className="card-chip-line-v" />
            <div className="card-chip-center" />
          </div>
        </div>

        <div className="card-number-row">
          <span className="card-masked-group">••••</span>
          <span className="card-masked-group">••••</span>
          <span className="card-masked-group">••••</span>
          <span className="card-digits-group">2048</span>
        </div>

        <div className="card-bottom-row">
          <div className="card-field-col">
            <span className="card-field-label">CARD HOLDER</span>
            <span className="card-field-value">{customerName}</span>
          </div>
          <div className="card-field-col">
            <span className="card-field-label">VALID THRU</span>
            <span className="card-field-value">12/30</span>
          </div>
          <div className="card-field-col card-network-logo">
            <span className="card-network-pill">DEBIT</span>
          </div>
        </div>

        {showCvv && (
          <div className="card-cvv-overlay">
            <span className="card-field-label">CVV</span>
            <span className="card-field-value">842</span>
          </div>
        )}
      </div>
    </div>
  );
}
