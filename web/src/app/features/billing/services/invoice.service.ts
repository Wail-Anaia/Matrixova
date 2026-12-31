import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { Invoice, InvoiceStatus, CreateInvoicePayload, PageResponse } from '../models/invoice.model';
import { ApiResponse } from '../../plans/services/plan.service';

@Injectable({
  providedIn: 'root'
})
export class InvoiceService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/invoices';

  searchInvoices(params: {
    query?: string;
    customerId?: string;
    subscriptionId?: string;
    status?: InvoiceStatus;
    fromDate?: string;
    toDate?: string;
    page?: number;
    size?: number;
    sortBy?: string;
    sortDir?: string;
  }): Observable<PageResponse<Invoice>> {
    let httpParams = new HttpParams();
    if (params.query) httpParams = httpParams.set('query', params.query);
    if (params.customerId) httpParams = httpParams.set('customerId', params.customerId);
    if (params.subscriptionId) httpParams = httpParams.set('subscriptionId', params.subscriptionId);
    if (params.status) httpParams = httpParams.set('status', params.status);
    if (params.fromDate) httpParams = httpParams.set('fromDate', params.fromDate);
    if (params.toDate) httpParams = httpParams.set('toDate', params.toDate);
    if (params.page !== undefined) httpParams = httpParams.set('page', String(params.page));
    if (params.size !== undefined) httpParams = httpParams.set('size', String(params.size));
    if (params.sortBy) httpParams = httpParams.set('sortBy', params.sortBy);
    if (params.sortDir) httpParams = httpParams.set('sortDir', params.sortDir);

    return this.http.get<ApiResponse<PageResponse<Invoice>>>(this.baseUrl, { params: httpParams }).pipe(
      map(res => res.data)
    );
  }

  getInvoiceById(id: string): Observable<Invoice> {
    return this.http.get<ApiResponse<Invoice>>(`${this.baseUrl}/${id}`).pipe(
      map(res => res.data)
    );
  }

  createInvoice(payload: CreateInvoicePayload): Observable<Invoice> {
    return this.http.post<ApiResponse<Invoice>>(this.baseUrl, payload).pipe(
      map(res => res.data)
    );
  }

  voidInvoice(id: string): Observable<Invoice> {
    return this.http.post<ApiResponse<Invoice>>(`${this.baseUrl}/${id}/void`, {}).pipe(
      map(res => res.data)
    );
  }
}
