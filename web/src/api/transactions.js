import { request } from './client';

export async function pay({ userId, recipient, channel, amount, remarks }) {
  return request('/api/pay', {
    method: 'POST',
    body: JSON.stringify({ userId, recipient, channel, amount, remarks }),
  });
}

// ── Save & Deposits ──
export async function save(userId, action, payload = {}) {
  return request('/api/save', {
    method: 'POST',
    body: JSON.stringify({ userId, action, ...payload }),
  });
}

export async function getSaveHoldings(userId) {
  return request(`/api/save?userId=${encodeURIComponent(userId)}`, {
    method: 'GET',
  });
}

// ── Borrow & Loans ──
export async function applyLoan({ userId, loanType, amount, tenureMonths, purpose, fileName, fileBase64 }) {
  return request('/api/borrow', {
    method: 'POST',
    body: JSON.stringify({ userId, loanType, amount, tenureMonths, purpose, fileName, fileBase64 }),
  });
}

export async function getLoans(userId) {
  return request(`/api/borrow?userId=${encodeURIComponent(userId)}`, {
    method: 'GET',
  });
}

// ── Invest & Demat ──
export async function getInvestData(userId) {
  return request(`/api/invest?userId=${encodeURIComponent(userId)}`, {
    method: 'GET',
  });
}

export async function tradeStock({ userId, symbol, type, quantity, price }) {
  return request('/api/invest', {
    method: 'POST',
    body: JSON.stringify({ userId, action: 'TRADE', symbol, type, quantity, price }),
  });
}

export async function activateDemat({ userId, nominee, experienceYears }) {
  return request('/api/invest', {
    method: 'POST',
    body: JSON.stringify({ userId, action: 'ACTIVATE_DEMAT', nominee, experienceYears }),
  });
}

export async function activateSip({ userId, fundName, monthlyAmount }) {
  return request('/api/invest', {
    method: 'POST',
    body: JSON.stringify({ userId, action: 'SIP', fundName, monthlyAmount }),
  });
}

// ── Digital Services Catalog ──
export async function getServices(userId) {
  return request(`/api/services?userId=${encodeURIComponent(userId)}`, {
    method: 'GET',
  });
}

export async function requestService(userId, serviceName, details = 'Online service request via Web Portal') {
  return request('/api/services', {
    method: 'POST',
    body: JSON.stringify({ userId, serviceName, details }),
  });
}

// ── Customer Support Queries ──
export async function getSupport(userId) {
  return request(`/api/support?userId=${encodeURIComponent(userId)}`, {
    method: 'GET',
  });
}

export async function submitSupportTicket({ userId, subject, category, message }) {
  return request('/api/support', {
    method: 'POST',
    body: JSON.stringify({ userId, subject, category, message }),
  });
}

// ── AI Financial Assistant ──
export async function askAiAssistant(query, userId = '1') {
  return request('/api/ai', {
    method: 'POST',
    body: JSON.stringify({ query, userId }),
  });
}
