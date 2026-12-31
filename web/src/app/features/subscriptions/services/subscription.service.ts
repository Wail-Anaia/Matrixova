import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import {
  Subscription,
  SubscriptionSummary,
  SubscriptionStatus,
  CreateSubscriptionPayload,
  PauseSubscriptionPayload,
  CancelSubscriptionPayload,
  PageResponse
} from '../models/subscription.model';
import { ApiResponse } from '../../plans/services/plan.service';

@Injectable({
  providedIn: 'root'
})
export class SubscriptionService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/subscriptions';

  searchSubscriptions(params: {
    query?: string;
    customerId?: string;
    planId?: string;
    status?: SubscriptionStatus;
    autoRenew?: boolean;
    page?: number;
    size?: number;
  }): Observable<PageResponse<SubscriptionSummary>> {
    let httpParams = new HttpParams();
    if (params.query) httpParams = httpParams.set('query', params.query);
    if (params.customerId) httpParams = httpParams.set('customerId', params.customerId);
    if (params.planId) httpParams = httpParams.set('planId', params.planId);
    if (params.status) httpParams = httpParams.set('status', params.status);
    if (params.autoRenew !== undefined) httpParams = httpParams.set('autoRenew', String(params.autoRenew));
    if (params.page !== undefined) httpParams = httpParams.set('page', String(params.page));
    if (params.size !== undefined) httpParams = httpParams.set('size', String(params.size));

    return this.http.get<ApiResponse<PageResponse<SubscriptionSummary>>>(this.baseUrl, { params: httpParams }).pipe(
      map(res => res.data)
    );
  }

  getSubscriptionById(id: string): Observable<Subscription> {
    return this.http.get<ApiResponse<Subscription>>(`${this.baseUrl}/${id}`).pipe(
      map(res => res.data)
    );
  }

  createSubscription(payload: CreateSubscriptionPayload): Observable<Subscription> {
    return this.http.post<ApiResponse<Subscription>>(this.baseUrl, payload).pipe(
      map(res => res.data)
    );
  }

  pauseSubscription(id: string, payload: PauseSubscriptionPayload): Observable<Subscription> {
    return this.http.post<ApiResponse<Subscription>>(`${this.baseUrl}/${id}/pause`, payload).pipe(
      map(res => res.data)
    );
  }

  resumeSubscription(id: string, reason?: string): Observable<Subscription> {
    return this.http.post<ApiResponse<Subscription>>(`${this.baseUrl}/${id}/resume`, { reason }).pipe(
      map(res => res.data)
    );
  }

  cancelSubscription(id: string, payload: CancelSubscriptionPayload): Observable<Subscription> {
    return this.http.post<ApiResponse<Subscription>>(`${this.baseUrl}/${id}/cancel`, payload).pipe(
      map(res => res.data)
    );
  }
}
