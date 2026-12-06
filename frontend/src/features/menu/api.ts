import { api } from '@/features/common/api/client';

export interface CategoryResponse {
  id: number;
  name: string;
  slug: string;
  description?: string;
  displayOrder: number;
  active: boolean;
  version: number;
}

export interface DishResponse {
  id: number;
  categoryId: number;
  name: string;
  description?: string;
  price: string;
  imageUrl?: string;
  available: boolean;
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

export interface CategoryCreateRequest {
  name: string;
  slug: string;
  description?: string;
  displayOrder?: number;
}

export interface CategoryUpdateRequest {
  name?: string;
  slug?: string;
  description?: string;
  displayOrder?: number;
  active?: boolean;
  version: number;
}

export interface DishCreateRequest {
  categoryId: number;
  name: string;
  description?: string;
  price: string;
  imageUrl?: string;
  available?: boolean;
}

export interface DishUpdateRequest {
  categoryId?: number;
  name?: string;
  description?: string;
  price?: string;
  imageUrl?: string;
  available?: boolean;
  version: number;
}

export const menuApi = {
  // Público
  getCategories: () => api.get<CategoryResponse[]>('menu/categories'),

  getDishes: (params?: { categoryId?: number; q?: string; page?: number; size?: number }) =>
    api.get<PageResponse<DishResponse>>('menu/dishes', params),

  getDish: (id: number) => api.get<DishResponse>(`menu/dishes/${id}`),

  getAvailability: (date: string, partySize: number) =>
    api.get<AvailabilityResponse>('availability', { date, partySize }),

  // Admin/Manager
  createCategory: (data: CategoryCreateRequest) =>
    api.post<CategoryResponse>('admin/categories', data),

  updateCategory: (id: number, data: CategoryUpdateRequest) =>
    api.patch<CategoryResponse>(`admin/categories/${id}`, data),

  deleteCategory: (id: number) => api.delete(`admin/categories/${id}`),

  createDish: (data: DishCreateRequest) =>
    api.post<DishResponse>('admin/dishes', data),

  updateDish: (id: number, data: DishUpdateRequest) =>
    api.put<DishResponse>(`admin/dishes/${id}`, data),

  toggleAvailability: (id: number, available: boolean) =>
    api.patch<DishResponse>(`admin/dishes/${id}/availability`, { available }),

  deleteDish: (id: number) => api.delete(`admin/dishes/${id}`),
};