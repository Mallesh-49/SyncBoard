import { AuthProvider, useAuth } from './features/auth/AuthContext';
import { AuthPage } from './features/auth/AuthPage';
import { WorkspaceDashboard } from './features/board/WorkspaceDashboard';

function AppContent() {
  const { user, loading } = useAuth();

  if (loading) {
    return (
      <main className="min-h-screen flex items-center justify-center bg-slate-950 text-slate-300">
        <p className="text-sm">Restoring session...</p>
      </main>
    );
  }

  return user ? <WorkspaceDashboard /> : <AuthPage />;
}

export function App() {
  return (
    <AuthProvider>
      <AppContent />
    </AuthProvider>
  );
}

export default App;
