import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { Plan, CreatePlanPayload, UpdatePlanPayload } from '../models/plan.model';

export interface ApiResponse<T> {
  success: boolean;
  data: T;
  timestamp: string;
}

@Injectable({
  providedIn: 'root'
})
export class PlanService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/plans';

  listPlans(activeOnly = false): Observable<Plan[]> {
    let params = new HttpParams();
    if (activeOnly) {
      params = params.set('activeOnly', 'true');
    }
    return this.http.get<ApiResponse<Plan[]>>(this.baseUrl, { params }).pipe(
      map(res => res.data)
    );
  }

  getPlanById(id: string): Observable<Plan> {
    return this.http.get<ApiResponse<Plan>>(`${this.baseUrl}/${id}`).pipe(
      map(res => res.data)
    );
  }

  createPlan(payload: CreatePlanPayload): Observable<Plan> {
    return this.http.post<ApiResponse<Plan>>(this.baseUrl, payload).pipe(
      map(res => res.data)
    );
  }

  updatePlan(id: string, payload: UpdatePlanPayload): Observable<Plan> {
    return this.http.put<ApiResponse<Plan>>(`${this.baseUrl}/${id}`, payload).pipe(
      map(res => res.data)
    );
  }

  togglePlanStatus(id: string, active: boolean): Observable<Plan> {
    return this.http.patch<ApiResponse<Plan>>(`${this.baseUrl}/${id}/status`, { active }).pipe(
      map(res => res.data)
    );
  }
}
