import { apiRequest } from './httpClient'

export interface Order { id: number; status: string; totalAmount: number; createdAt: string; items: { perfumeId: number; perfumeName: string; brand: string; quantity: number; unitPrice: number }[] }
export const orderStatusLabel = (status: string) => ({
  NEW: 'Новый',
  CONFIRMED: 'Подтверждён',
  COMPLETED: 'Завершён',
  CANCELLED: 'Отменён',
}[status] ?? status)
export const getOrders = () => apiRequest<Order[]>('/api/v1/orders')
export const createOrder = (perfumeId: number, quantity: number) => apiRequest<Order>('/api/v1/orders', { method: 'POST', body: JSON.stringify({ items: [{ perfumeId, quantity }] }) })
export const updateOrderStatus = (id: number, status: 'CONFIRMED' | 'COMPLETED' | 'CANCELLED') =>
  apiRequest<Order>(`/api/v1/orders/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) })
