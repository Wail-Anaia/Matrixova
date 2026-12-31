export type CustomerStatus = 'ACTIVE' | 'INACTIVE' | 'SUSPENDED' | 'ARCHIVED';

export interface CustomerAddress {
  id?: string;
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state?: string;
  postalCode?: string;
  country: string;
  isPrimary?: boolean;
}

export interface Customer {
  id: string;
  organizationId: string;
  branchId?: string;
  branchName?: string;
  customerNumber: string;
  firstName: string;
  lastName: string;
  displayName: string;
  email?: string;
  phone?: string;
  gender?: string;
  dateOfBirth?: string;
  photoUrl?: string;
  status: CustomerStatus;
  emergencyContactName?: string;
  emergencyContactPhone?: string;
  notes?: string;
  createdAt: string;
  updatedAt: string;
  addresses?: CustomerAddress[];
}

export interface CustomerSummary {
  id: string;
  organizationId: string;
  branchId?: string;
  branchName?: string;
  customerNumber: string;
  firstName: string;
  lastName: string;
  displayName: string;
  email?: string;
  phone?: string;
  photoUrl?: string;
  status: CustomerStatus;
  createdAt: string;
}

export interface CustomerQr {
  customerId: string;
  customerNumber: string;
  customerName: string;
  qrToken: string;
  customerStatus: CustomerStatus;
  generatedAt: string;
  valid: boolean;
}

export interface TimelineEvent {
  eventType: string;
  title: string;
  description: string;
  timestamp: string;
  actorName: string;
}

export interface Customer360 {
  profile: Customer;
  qrCredential: CustomerQr;
  activeSubscriptions?: any[];
  recentPayments?: any[];
  recentAttendances?: any[];
  timeline: TimelineEvent[];
}

export interface CreateCustomerRequest {
  branchId?: string;
  firstName: string;
  lastName: string;
  email?: string;
  phone?: string;
  gender?: string;
  dateOfBirth?: string;
  photoUrl?: string;
  emergencyContactName?: string;
  emergencyContactPhone?: string;
  notes?: string;
  addressLine1?: string;
  addressLine2?: string;
  city?: string;
  state?: string;
  postalCode?: string;
  country?: string;
}

export interface UpdateCustomerRequest {
  branchId?: string;
  firstName: string;
  lastName: string;
  email?: string;
  phone?: string;
  gender?: string;
  dateOfBirth?: string;
  photoUrl?: string;
  emergencyContactName?: string;
  emergencyContactPhone?: string;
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

export interface ApiResponse<T> {
  success: boolean;
  data: T;
  timestamp: string;
}
