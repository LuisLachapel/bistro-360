import { api } from '@/features/common/api/client';

export interface CustomerResponse {
  id: number;
  fullName: string;
  email?: string;
  phone?: string;
  version: number;
  createdAt: string;
  updatedAt: string;
}

export interface ReservationResponse {
  code: string;
  status: string;
  date: string;
  startTime: string;
  endTime: string;
  partySize: number;
  holdExpiresAt?: string;
  tables: Array<{ id: number; code: string }>;
  customer: CustomerResponse;
  notes?: string;
  version: number;
  createdAt: string;
  updatedAt: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface AvailabilityResponse {
  date: string;
  partySize: number;
  slots: Array<{
    startTime: string;
    available: boolean;
    tableIds: number[];
  }>;
}

export interface CreateReservationRequest {
  date: string;
  startTime: string;
  partySize: number;
  customer: {
    fullName: string;
    email?: string;
    phone?: string;
  };
  notes?: string;
}

export interface LookupRequest {
  code: string;
  email?: string;
  phone?: string;
}

export interface CancelRequest {
  email?: string;
  phone?: string;
}

export interface AdminReservationFilters {
  date?: string;
  status?: string;
  tableId?: number;
  customerId?: number;
  page?: number;
  size?: number;
  [key: string]: string | number | boolean | undefined;
}

export interface AdminCreateReservationRequest {
  date: string;
  startTime: string;
  partySize: number;
  customerId: number;
  notes?: string;
}

export interface UpdateReservationRequest {
  date?: string;
  startTime?: string;
  partySize?: number;
  notes?: string;
  version?: number;
}

export interface StatusUpdateRequest {
  status: string;
  version?: number;
}

export const reservationApi = {
  // Público
  createReservation: (data: CreateReservationRequest, idempotencyKey: string) =>
    api.post<ReservationResponse>('reservations', data, { [import.meta.env.VITE_IDEMPOTENCY_KEY_HEADER || 'Idempotency-Key']: idempotencyKey }),

  lookupReservation: (data: LookupRequest) =>
    api.post<ReservationResponse>('reservations/lookup', data),

  cancelReservation: (code: string, data: CancelRequest) =>
    api.post<ReservationResponse>(`reservations/${code}/cancel`, data),

  getAvailability: (date: string, partySize: number) =>
    api.get<AvailabilityResponse>('availability', { date, partySize }),

  // Admin/Manager
  getReservations: (filters: AdminReservationFilters = {}) =>
    api.get<PageResponse<ReservationResponse>>('admin/reservations', filters),

  getReservation: (id: number) => api.get<ReservationResponse>(`admin/reservations/${id}`),

  createAdminReservation: (data: AdminCreateReservationRequest) =>
    api.post<ReservationResponse>('admin/reservations', data),

  updateReservation: (id: number, data: UpdateReservationRequest) =>
    api.put<ReservationResponse>(`admin/reservations/${id}`, data),

  updateReservationStatus: (id: number, data: StatusUpdateRequest) =>
    api.patch<ReservationResponse>(`admin/reservations/${id}/status`, data),

  getCustomers: (params?: { q?: string; page?: number; size?: number }) =>
    api.get<PageResponse<CustomerResponse>>('admin/customers', params),
};