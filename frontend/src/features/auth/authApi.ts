import { apiRequest } from '../../shared/api/apiClient';
import type { AuthResponse, LoginPayload, RegisterPayload, UserSummary } from './types';

export function login(payload: LoginPayload): Promise<AuthResponse> {
  return apiRequest<AuthResponse>('/auth/login', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function register(payload: RegisterPayload): Promise<AuthResponse> {
  return apiRequest<AuthResponse>('/auth/register', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function fetchCurrentUser(): Promise<UserSummary> {
  return apiRequest<UserSummary>('/auth/me');
}
