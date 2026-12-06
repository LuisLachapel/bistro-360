import { api } from '@/features/common/api/client';

export interface OrderResponse {
  id: number;
  channel: string;
  status: string;
  reservationId?: number;
  tableId?: number;
  customerId?: number;
  openedAt: string;
  closedAt?: string;
  businessDate?: string;
  subtotal: string;
  tax: string;
  tip: string;
  total: string;
  version: number;
  items: OrderItemResponse[];
}

export interface OrderItemResponse {
  id: number;
  dishId: number;
  dishName: string;
  unitPrice: string;
  quantity: number;
  lineTotal: string;
  notes?: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface OrderFilters {
  status?: string;
  channel?: string;
  tableId?: number;
  businessDate?: string;
  page?: number;
  size?: number;
  [key: string]: string | number | boolean | undefined;
}

export interface CreateOrderRequest {
  channel: 'DINE_IN' | 'TAKEOUT' | 'DELIVERY';
  tableId?: number;
  reservationId?: number;
  customerId?: number;
}

export interface CreateOrderItemRequest {
  dishId: number;
  quantity: number;
  notes?: string;
}

export interface UpdateOrderItemRequest {
  quantity: number;
  notes?: string;
}

export interface OrderCancelRequest {
  reason: string;
}

export const orderApi = {
  getOrders: (filters: OrderFilters = {}) =>
    api.get<PageResponse<OrderResponse>>('admin/orders', filters),

  getOrder: (id: number) => api.get<OrderResponse>(`admin/orders/${id}`),

  createOrder: (data: CreateOrderRequest) =>
    api.post<OrderResponse>('admin/orders', data),

  addItem: (orderId: number, data: CreateOrderItemRequest) =>
    api.post<OrderItemResponse>(`admin/orders/${orderId}/items`, data),

  updateItem: (orderId: number, itemId: number, data: UpdateOrderItemRequest) =>
    api.patch<OrderItemResponse>(`admin/orders/${orderId}/items/${itemId}`, data),

  deleteItem: (orderId: number, itemId: number) =>
    api.delete(`admin/orders/${orderId}/items/${itemId}`),

  closeOrder: (id: number) => api.post<OrderResponse>(`admin/orders/${id}/close`, {}),

  cancelOrder: (id: number, reason: string) =>
    api.post<OrderResponse>(`admin/orders/${id}/cancel`, { reason }),
};