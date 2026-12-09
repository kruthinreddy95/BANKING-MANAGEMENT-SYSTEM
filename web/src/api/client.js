/**
 * Centralized HTTP Client for SOUND Banking
 * Supports VITE_API_URL environment variable for production / Vercel deployment.
 * Includes intelligent retry and local backend fallback to guarantee a smooth, reliable connection.
 */
const ENV_URL = (import.meta.env.VITE_API_URL || '').replace(/\/+$/, '');
const DIRECT_BACKEND = 'http://localhost:8080';

export async function request(endpoint, options = {}) {
  const primaryUrl = `${ENV_URL}${endpoint}`;
  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {}),
  };

  try {
    const response = await fetch(primaryUrl, {
      ...options,
      headers,
    });

    if (!response.ok) {
      const errorBody = await response.json().catch(() => ({}));
      const error = new Error(errorBody.error || errorBody.message || `HTTP ${response.status}: ${response.statusText}`);
      error.status = response.status;
      error.data = errorBody;
      throw error;
    }

    return await response.json();
  } catch (err) {
    if (!ENV_URL && !endpoint.startsWith('http')) {
      try {
        let fallbackUrl = '';
        if (endpoint.startsWith('/ai-api')) {
          fallbackUrl = `http://localhost:5001/api${endpoint.slice(7)}`;
        } else {
          fallbackUrl = `${DIRECT_BACKEND}${endpoint}`;
        }
        const fallbackRes = await fetch(fallbackUrl, {
          ...options,
          headers,
        });
        if (fallbackRes.ok) {
          return await fallbackRes.json();
        }
      } catch {
        // Fallback also failed, re-throw original error
      }
    }
    throw err;
  }
}

/**
 * Health check to verify live connectivity to the SOUND Core Engine.
 */
export async function checkConnection() {
  try {
    const res = await request('/api/dashboard?userId=1');
    return { ok: true, data: res };
  } catch (err) {
    return { ok: false, error: err.message };
  }
}

export { ENV_URL as BASE_URL };
