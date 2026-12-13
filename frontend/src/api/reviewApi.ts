import { apiRequest } from './httpClient'

export interface Review { id: number; rating: number; reviewText: string; authorName: string; createdAt: string }
export interface ReviewsResponse { reviews: Review[]; averageRating: number | null; count: number }

export function getReviews(id: string | number) { return apiRequest<ReviewsResponse>(`/api/v1/perfumes/${id}/reviews`) }
export function createReview(id: string | number, rating: number, reviewText: string) { return apiRequest<Review>(`/api/v1/perfumes/${id}/reviews`, { method: 'POST', body: JSON.stringify({ rating, reviewText }) }) }
