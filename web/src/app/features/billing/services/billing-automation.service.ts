import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { BillingRun, DunningCase, DunningStatus } from '../models/dunning.model';
import { PageResponse } from '../models/invoice.model';
import { ApiResponse } from '../../plans/services/plan.service';

@Injectable({
  providedIn: 'root'
})
export class BillingAutomationService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/billing/automation';

  triggerBillingRun(targetDate?: string): Observable<BillingRun> {
    return this.http.post<ApiResponse<BillingRun>>(`${this.baseUrl}/run`, { targetDate }).pipe(
      map(res => res.data)
    );
  }

  getBillingRuns(page: number = 0, size: number = 20): Observable<PageResponse<BillingRun>> {
    const params = new HttpParams().set('page', String(page)).set('size', String(size));
    return this.http.get<ApiResponse<PageResponse<BillingRun>>>(`${this.baseUrl}/runs`, { params }).pipe(
      map(res => res.data)
    );
  }

  getDunningCases(status?: DunningStatus, page: number = 0, size: number = 20): Observable<PageResponse<DunningCase>> {
    let params = new HttpParams().set('page', String(page)).set('size', String(size));
    if (status) {
      params = params.set('status', status);
    }
    return this.http.get<ApiResponse<PageResponse<DunningCase>>>(`${this.baseUrl}/dunning`, { params }).pipe(
      map(res => res.data)
    );
  }

  retryDunningCase(id: string): Observable<DunningCase> {
    return this.http.post<ApiResponse<DunningCase>>(`${this.baseUrl}/dunning/${id}/retry`, {}).pipe(
      map(res => res.data)
    );
  }
}
