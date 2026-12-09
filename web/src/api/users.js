import { request } from './client';

export async function getUserDashboard(userId) {
  return request(`/api/dashboard?userId=${encodeURIComponent(userId)}`);
}

export async function getAdminData() {
  return request('/api/admin');
}

export async function performAdminAction(action, payload = {}) {
  return request('/api/admin/action', {
    method: 'POST',
    body: JSON.stringify({ action, ...payload }),
  });
}

export async function createCustomerAccount(customerData) {
  return performAdminAction('CREATE_CUSTOMER', customerData);
}

export async function addMoneyToAccount(userId, amount, remarks) {
  return performAdminAction('ADD_MONEY', { userId, amount, remarks });
}

export async function restrictUser(userId, shouldRestrict) {
  return performAdminAction('RESTRICT_USER', { userId, restricted: String(shouldRestrict) });
}

export async function unrestrictUser(userId) {
  return performAdminAction('UNRESTRICT_USER', { userId, restricted: 'false' });
}

export async function uploadCustomerDocument({ userId, documentType, fileName, fileBase64 }) {
  return request('/api/customer/document/upload', {
    method: 'POST',
    body: JSON.stringify({ userId, documentType, fileName, fileBase64 }),
  });
}

export async function getCustomerDocuments(userId) {
  return request(`/api/customer/documents?userId=${encodeURIComponent(userId)}`);
}

