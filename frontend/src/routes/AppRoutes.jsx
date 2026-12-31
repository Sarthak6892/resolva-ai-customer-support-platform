import { Navigate, Route, Routes } from 'react-router-dom';
import Layout from '../components/Layout.jsx';
import ProtectedRoute from '../components/ProtectedRoute.jsx';
import LoginPage from '../pages/LoginPage.jsx';
import RegisterPage from '../pages/RegisterPage.jsx';
import DashboardPage from '../pages/DashboardPage.jsx';
import OrdersPage from '../pages/OrdersPage.jsx';
import UsersPage from '../pages/UsersPage.jsx';
import NotificationsPage from '../pages/NotificationsPage.jsx';
import TicketsView from '../features/tickets/TicketsView.jsx';
import KnowledgeView from '../features/knowledge/KnowledgeView.jsx';
import AiChatView from '../features/chat/AiChatView.jsx';

export default function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />

      <Route
        element={
          <ProtectedRoute>
            <Layout />
          </ProtectedRoute>
        }
      >
        <Route path="/" element={<DashboardPage />} />
        <Route path="/tickets" element={<TicketsView />} />
        <Route path="/orders" element={<OrdersPage />} />
        <Route path="/chat" element={<AiChatView />} />
        <Route path="/knowledge" element={<KnowledgeView />} />
        <Route path="/notifications" element={<NotificationsPage />} />
        <Route
          path="/users"
          element={
            <ProtectedRoute roles={['ADMIN']}>
              <UsersPage />
            </ProtectedRoute>
          }
        />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
