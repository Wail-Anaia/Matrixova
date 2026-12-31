import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import {
  ApiResponse,
  CreateCustomerRequest,
  Customer,
  Customer360,
  CustomerQr,
  CustomerStatus,
  CustomerSummary,
  PageResponse,
  UpdateCustomerRequest
} from '../models/customer.model';

@Injectable({
  providedIn: 'root'
})
export class CustomerService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/customers';

  getCustomers(
    query?: string,
    status?: CustomerStatus,
    branchId?: string,
    page: number = 0,
    size: number = 20
  ): Observable<PageResponse<CustomerSummary>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    if (query && query.trim()) {
      params = params.set('query', query.trim());
    }
    if (status) {
      params = params.set('status', status);
    }
    if (branchId) {
      params = params.set('branchId', branchId);
    }

    return this.http
      .get<ApiResponse<PageResponse<CustomerSummary>>>(this.baseUrl, { params })
      .pipe(map(res => res.data));
  }

  getCustomerById(id: string): Observable<Customer> {
    return this.http
      .get<ApiResponse<Customer>>(`${this.baseUrl}/${id}`)
      .pipe(map(res => res.data));
  }

  getCustomer360(id: string): Observable<Customer360> {
    return this.http
      .get<ApiResponse<Customer360>>(`${this.baseUrl}/${id}/360`)
      .pipe(map(res => res.data));
  }

  createCustomer(payload: CreateCustomerRequest): Observable<Customer> {
    return this.http
      .post<ApiResponse<Customer>>(this.baseUrl, payload)
      .pipe(map(res => res.data));
  }

  updateCustomer(id: string, payload: UpdateCustomerRequest): Observable<Customer> {
    return this.http
      .put<ApiResponse<Customer>>(`${this.baseUrl}/${id}`, payload)
      .pipe(map(res => res.data));
  }

  updateCustomerStatus(id: string, status: CustomerStatus, reason?: string): Observable<Customer> {
    return this.http
      .patch<ApiResponse<Customer>>(`${this.baseUrl}/${id}/status`, { status, reason })
      .pipe(map(res => res.data));
  }

  archiveCustomer(id: string, reason?: string): Observable<Customer> {
    const params = reason ? new HttpParams().set('reason', reason) : undefined;
    return this.http
      .delete<ApiResponse<Customer>>(`${this.baseUrl}/${id}`, { params })
      .pipe(map(res => res.data));
  }

  rotateQr(id: string): Observable<CustomerQr> {
    return this.http
      .post<ApiResponse<CustomerQr>>(`${this.baseUrl}/${id}/qr/rotate`, {})
      .pipe(map(res => res.data));
  }

  getQrStatus(id: string): Observable<CustomerQr> {
    return this.http
      .get<ApiResponse<CustomerQr>>(`${this.baseUrl}/${id}/qr/status`)
      .pipe(map(res => res.data));
  }
}
