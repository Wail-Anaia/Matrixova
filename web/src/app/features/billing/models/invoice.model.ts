export type InvoiceStatus = 'DRAFT' | 'ISSUED' | 'PARTIALLY_PAID' | 'PAID' | 'OVERDUE' | 'VOID' | 'CANCELLED';

export interface InvoiceItem {
  id: string;
  description: string;
  quantity: number;
  unitPrice: number;
  totalPrice: number;
}

export interface CreateInvoiceItemPayload {
  description: string;
  quantity: number;
  unitPrice: number;
}

export interface Invoice {
  id: string;
  organizationId: string;
  customerId: string;
  subscriptionId?: string;
  invoiceNumber: string;
  status: InvoiceStatus;
  subtotal: number;
  taxAmount: number;
  discountAmount: number;
  totalAmount: number;
  paidAmount: number;
  remainingBalance: number;
  currency: string;
  issueDate: string;
  dueDate: string;
  paidAt?: string;
  pdfStorageKey?: string;
  notes?: string;
  version: number;
  items: InvoiceItem[];
  createdAt: string;
  updatedAt: string;
}

export interface CreateInvoicePayload {
  customerId: string;
  subscriptionId?: string;
  items: CreateInvoiceItemPayload[];
  taxAmount?: number;
  discountAmount?: number;
  currency?: string;
  issueDate: string;
  dueDate: string;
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
