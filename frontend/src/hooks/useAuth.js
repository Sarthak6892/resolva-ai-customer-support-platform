import { useDispatch, useSelector } from 'react-redux';
import { clearCredentials, setCredentials } from '../store/authSlice.js';

export function useAuth() {
  const dispatch = useDispatch();
  const { user, token, isAuthenticated } = useSelector((state) => state.auth);
  const role = user?.role ?? null;

  return {
    user,
    token,
    role,
    isAuthenticated,
    isAdmin: role === 'ADMIN',
    isAgent: role === 'SUPPORT_AGENT',
    isCustomer: role === 'CUSTOMER',
    isStaff: role === 'ADMIN' || role === 'SUPPORT_AGENT',
    loginSuccess: (data) => dispatch(setCredentials(data)),
    logout: () => dispatch(clearCredentials()),
  };
}
