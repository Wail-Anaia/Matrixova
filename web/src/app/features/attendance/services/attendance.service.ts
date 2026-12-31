import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { Attendance, BranchOccupancy, QrCheckInPayload, ManualCheckInPayload, PageResponse, AttendanceStatus, AttendanceMethod } from '../models/attendance.model';
import { ApiResponse } from '../../plans/services/plan.service';

export interface BranchSummary {
  id: string;
  name: string;
  code: string;
  capacity: number;
}

@Injectable({
  providedIn: 'root'
})
export class AttendanceService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/attendance';

  checkInWithQr(payload: QrCheckInPayload): Observable<Attendance> {
    return this.http.post<ApiResponse<Attendance>>(`${this.baseUrl}/check-in/qr`, payload).pipe(
      map(res => res.data)
    );
  }

  checkInManual(payload: ManualCheckInPayload): Observable<Attendance> {
    return this.http.post<ApiResponse<Attendance>>(`${this.baseUrl}/check-in/manual`, payload).pipe(
      map(res => res.data)
    );
  }

  checkOut(attendanceId: string): Observable<Attendance> {
    return this.http.post<ApiResponse<Attendance>>(`${this.baseUrl}/${attendanceId}/check-out`, {}).pipe(
      map(res => res.data)
    );
  }

  checkOutByQr(qrToken: string): Observable<Attendance> {
    const params = new HttpParams().set('qrToken', qrToken);
    return this.http.post<ApiResponse<Attendance>>(`${this.baseUrl}/check-out/qr`, {}, { params }).pipe(
      map(res => res.data)
    );
  }

  getLiveAttendees(branchId?: string): Observable<Attendance[]> {
    let params = new HttpParams();
    if (branchId) {
      params = params.set('branchId', branchId);
    }
    return this.http.get<ApiResponse<Attendance[]>>(`${this.baseUrl}/live`, { params }).pipe(
      map(res => res.data)
    );
  }

  getBranchOccupancy(branchId: string): Observable<BranchOccupancy> {
    return this.http.get<ApiResponse<BranchOccupancy>>(`${this.baseUrl}/occupancy/${branchId}`).pipe(
      map(res => res.data)
    );
  }

  getBranches(): Observable<BranchSummary[]> {
    return this.http.get<ApiResponse<BranchSummary[]>>('/api/v1/organizations/current/branches').pipe(
      map(res => res.data)
    );
  }

  searchAttendance(params: {
    customerId?: string;
    branchId?: string;
    status?: AttendanceStatus;
    method?: AttendanceMethod;
    fromTime?: string;
    toTime?: string;
    page?: number;
    size?: number;
    sortBy?: string;
    sortDir?: string;
  }): Observable<PageResponse<Attendance>> {
    let httpParams = new HttpParams();
    if (params.customerId) httpParams = httpParams.set('customerId', params.customerId);
    if (params.branchId) httpParams = httpParams.set('branchId', params.branchId);
    if (params.status) httpParams = httpParams.set('status', params.status);
    if (params.method) httpParams = httpParams.set('method', params.method);
    if (params.fromTime) httpParams = httpParams.set('fromTime', params.fromTime);
    if (params.toTime) httpParams = httpParams.set('toTime', params.toTime);
    if (params.page !== undefined) httpParams = httpParams.set('page', String(params.page));
    if (params.size !== undefined) httpParams = httpParams.set('size', String(params.size));
    if (params.sortBy) httpParams = httpParams.set('sortBy', params.sortBy);
    if (params.sortDir) httpParams = httpParams.set('sortDir', params.sortDir);

    return this.http.get<ApiResponse<PageResponse<Attendance>>>(`${this.baseUrl}/history`, { params: httpParams }).pipe(
      map(res => res.data)
    );
  }
}

