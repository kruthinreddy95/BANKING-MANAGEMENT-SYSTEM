import { request } from './client';

export async function login(userId, password) {
  return request('/api/login', {
    method: 'POST',
    body: JSON.stringify({ userId, password }),
  });
}

export async function register(accountData) {
  return request('/api/register', {
    method: 'POST',
    body: JSON.stringify(accountData),
  });
}

export async function verifyOtp(userId, otp) {
  return request('/api/otp/verify', {
    method: 'POST',
    body: JSON.stringify({ userId, otp }),
  });
}

export async function logout(userId) {
  try {
    if (userId) {
      await request('/api/logout', {
        method: 'POST',
        body: JSON.stringify({ userId }),
      });
    }
  } catch (e) {
    // ignore offline
  }
  sessionStorage.removeItem('sound_user');
}

export function getCurrentUser() {
  try {
    const raw = sessionStorage.getItem('sound_user');
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}
