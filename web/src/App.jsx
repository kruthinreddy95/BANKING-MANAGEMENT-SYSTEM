import React, { useState, useEffect } from 'react';
import LoginModal from './components/LoginModal';
import Dashboard from './components/Dashboard';
import AdminPortal from './components/AdminPortal';
import { auth } from './api';
import './App.css';

export default function App() {
  const [currentUser, setCurrentUser] = useState(null);
  const [view, setView] = useState('auth'); // auth | dashboard | admin

  // Restore authenticated session if present
  useEffect(() => {
    const restoreSession = async () => {
      try {
        const savedUser = auth.getCurrentUser();
        if (!savedUser) return;

        const freshUser = savedUser.isAdmin ? savedUser : await (async () => {
          try {
            const data = await api.getDashboard(savedUser.userId);
            if (data && data.success) {
              return {
                ...savedUser,
                name: data.name || savedUser.name || 'Account Holder',
                accountNumber: data.accountNumber || savedUser.accountNumber || '',
                balance: data.balance !== undefined ? data.balance : (savedUser.balance ?? 0),
                email: data.email || savedUser.email || '',
                phone: data.phone || savedUser.phone || '',
                debitCard: data.debitCard || savedUser.debitCard || '',
                upiId: data.upiId || savedUser.upiId || '',
                transactions: data.transactions || savedUser.transactions || [],
              };
            }
          } catch {
            // ignore and keep the saved session if the backend is unavailable
          }
          return savedUser;
        })();

        setCurrentUser(freshUser);
        setView(freshUser.isAdmin ? 'admin' : 'dashboard');
      } catch {
        // ignore
      }
    };

    restoreSession();
  }, []);

  const handleLoginSuccess = async (session) => {
    let finalSession = session;
    if (session && !session.isAdmin && session.userId) {
      try {
        const data = await api.getDashboard(session.userId);
        if (data && data.success) {
          finalSession = {
            ...session,
            name: data.name || session.name || 'Account Holder',
            accountNumber: data.accountNumber || session.accountNumber || '',
            balance: data.balance !== undefined ? data.balance : (session.balance ?? 0),
            email: data.email || session.email || '',
            phone: data.phone || session.phone || '',
            debitCard: data.debitCard || session.debitCard || '',
            upiId: data.upiId || session.upiId || '',
            transactions: data.transactions || session.transactions || [],
          };
        }
      } catch {
        // keep the session as-is if the backend is temporarily unavailable
      }
    }

    setCurrentUser(finalSession);
    if (finalSession.isAdmin) {
      setView('admin');
    } else {
      setView('dashboard');
    }
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleSignOut = () => {
    auth.logout(currentUser?.userId);
    setCurrentUser(null);
    setView('auth');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  // ── 1. AUTHENTICATED USER DASHBOARD ──
  if (view === 'dashboard' && currentUser && !currentUser.isAdmin) {
    return (
      <div className="sound-app-authenticated">
        <Dashboard
          user={currentUser}
          onSignOut={handleSignOut}
        />
      </div>
    );
  }

  // ── 2. AUTHENTICATED ADMIN PORTAL ──
  if (view === 'admin' && currentUser?.isAdmin) {
    return (
      <div className="sound-app-authenticated">
        <AdminPortal
          onSignOut={handleSignOut}
        />
      </div>
    );
  }

  // ── 3. STANDALONE BANKING AUTHENTICATION ENTRY ──
  return (
    <div className="standalone-banking-app">
      <LoginModal
        isOpen={true}
        isStandalone={true}
        initialTab="signin"
        onLoginSuccess={handleLoginSuccess}
      />
    </div>
  );
}
