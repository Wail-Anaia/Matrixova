export type AttendanceMethod = 'QR_CODE' | 'MANUAL_STAFF' | 'NFC' | 'BIOMETRIC';

export type AttendanceStatus = 'APPROVED' | 'REJECTED' | 'OVER_CAPACITY';

export interface Attendance {
  id: string;
  organizationId: string;
  branchId: string;
  branchName?: string;
  customerId: string;
  customerNumber?: string;
  customerName?: string;
  customerPhotoUrl?: string;
  subscriptionId?: string;
  planName?: string;
  checkInTime: string;
  checkOutTime?: string;
  method: AttendanceMethod;
  status: AttendanceStatus;
  rejectionReason?: string;
  isOpen: boolean;
}

export interface BranchOccupancy {
  branchId: string;
  branchName: string;
  branchCode: string;
  capacity: number;
  currentOccupancy: number;
  occupancyRatePercentage: number;
  isCapacityExceeded: boolean;
}

export interface QrCheckInPayload {
  qrToken: string;
  branchId: string;
  notes?: string;
}

export interface ManualCheckInPayload {
  customerId: string;
  branchId: string;
  notes?: string;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
  hasPrevious: boolean;
}

