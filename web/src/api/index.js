import { request, BASE_URL } from './client';
import * as auth from './auth';
import * as users from './users';
import * as transactions from './transactions';
import * as kyc from './kyc';

export const api = {
  // Auth
  login: auth.login,
  register: auth.register,
  verifyOtp: auth.verifyOtp,
  logout: auth.logout,
  getCurrentUser: auth.getCurrentUser,

  // Users & Admin
  getDashboard: users.getUserDashboard,
  getAdminData: users.getAdminData,
  performAdminAction: users.performAdminAction,
  createCustomerAccount: users.createCustomerAccount,
  addMoneyToAccount: users.addMoneyToAccount,
  restrictUser: users.restrictUser,
  unrestrictUser: users.unrestrictUser,
  uploadCustomerDocument: users.uploadCustomerDocument,
  getCustomerDocuments: users.getCustomerDocuments,

  // Transactions & Transfers
  pay: (userId, recipient, channel, amount, remarks) =>
    transactions.pay({ userId, recipient, channel, amount, remarks }),

  // Save & Deposits
  save: transactions.save,
  getSaveHoldings: transactions.getSaveHoldings,

  // Borrow & Loans
  applyLoan: transactions.applyLoan,
  getLoans: transactions.getLoans,

  // Invest & Demat
  getInvestData: transactions.getInvestData,
  tradeStock: transactions.tradeStock,
  activateDemat: transactions.activateDemat,
  activateSip: transactions.activateSip,

  // Digital Services
  getServices: transactions.getServices,
  requestService: transactions.requestService,

  // Help & Support
  getSupport: transactions.getSupport,
  submitSupportTicket: transactions.submitSupportTicket,

  // AI Assistant
  askAi: transactions.askAiAssistant,

  // KYC & Facial Microservices
  compareFaces: kyc.compareFaces,
  cropFace: kyc.cropFace,
  detectDocumentImages: kyc.detectDocumentImages,
  registerFace: kyc.registerFace,
  authenticateFace: kyc.authenticateFace,
  verifyLiveness: kyc.verifyLiveness,
  checkAiStatus: kyc.checkAiStatus,
  parseDocument: kyc.parseDocument,
  verifyAadhaar: kyc.verifyAadhaar,
};

export { request, BASE_URL, auth, users, transactions, kyc };
export default api;
