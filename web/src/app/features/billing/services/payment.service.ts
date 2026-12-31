import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { Payment, PaymentStatus, PaymentMethod, ProcessPaymentPayload } from '../models/payment.model';
import { PageResponse } from '../models/invoice.model';
import { ApiResponse } from '../../plans/services/plan.service';

@Injectable({
  providedIn: 'root'
})
export class PaymentService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/payments';

  searchPayments(params: {
    query?: string;
    customerId?: string;
    invoiceId?: string;
    status?: PaymentStatus;
    paymentMethod?: PaymentMethod;
    fromDate?: string;
    toDate?: string;
    page?: number;
    size?: number;
    sortBy?: string;
    sortDir?: string;
  }): Observable<PageResponse<Payment>> {
    let httpParams = new HttpParams();
    if (params.query) httpParams = httpParams.set('query', params.query);
    if (params.customerId) httpParams = httpParams.set('customerId', params.customerId);
    if (params.invoiceId) httpParams = httpParams.set('invoiceId', params.invoiceId);
    if (params.status) httpParams = httpParams.set('status', params.status);
    if (params.paymentMethod) httpParams = httpParams.set('paymentMethod', params.paymentMethod);
    if (params.fromDate) httpParams = httpParams.set('fromDate', params.fromDate);
    if (params.toDate) httpParams = httpParams.set('toDate', params.toDate);
    if (params.page !== undefined) httpParams = httpParams.set('page', String(params.page));
    if (params.size !== undefined) httpParams = httpParams.set('size', String(params.size));
    if (params.sortBy) httpParams = httpParams.set('sortBy', params.sortBy);
    if (params.sortDir) httpParams = httpParams.set('sortDir', params.sortDir);

    return this.http.get<ApiResponse<PageResponse<Payment>>>(this.baseUrl, { params: httpParams }).pipe(
      map(res => res.data)
    );
  }

  getPaymentById(id: string): Observable<Payment> {
    return this.http.get<ApiResponse<Payment>>(`${this.baseUrl}/${id}`).pipe(
      map(res => res.data)
    );
  }

  getPaymentsByInvoiceId(invoiceId: string): Observable<Payment[]> {
    return this.http.get<ApiResponse<Payment[]>>(`${this.baseUrl}/invoice/${invoiceId}`).pipe(
      map(res => res.data)
    );
  }

  processPayment(payload: ProcessPaymentPayload): Observable<Payment> {
    return this.http.post<ApiResponse<Payment>>(this.baseUrl, payload).pipe(
      map(res => res.data)
    );
  }
}
