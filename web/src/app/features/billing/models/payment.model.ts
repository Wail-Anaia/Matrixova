export type PaymentMethod = 'CASH' | 'CREDIT_CARD' | 'DEBIT_CARD' | 'BANK_TRANSFER' | 'STRIPE' | 'CHEQUE' | 'OTHER';
export type PaymentStatus = 'PENDING' | 'SUCCEEDED' | 'FAILED' | 'REFUNDED' | 'PARTIALLY_REFUNDED';
export type PaymentAttemptStatus = 'PENDING' | 'SUCCESS' | 'FAILURE' | 'REQUIRES_ACTION';

export interface PaymentAttempt {
  id: string;
  paymentId?: string;
  invoiceId: string;
  idempotencyKey: string;
  gatewayName: string;
  gatewayTransactionId?: string;
  amount: number;
  currency: string;
  status: PaymentAttemptStatus;
  errorCode?: string;
  errorMessage?: string;
  rawGatewayResponse?: string;
  attemptedAt: string;
}

export interface Payment {
  id: string;
  organizationId: string;
  invoiceId: string;
  customerId: string;
  paymentNumber: string;
  amount: number;
  currency: string;
  paymentMethod: PaymentMethod;
  status: PaymentStatus;
  paidAt?: string;
  receiptUrl?: string;
  notes?: string;
  attempts?: PaymentAttempt[];
  createdAt: string;
  updatedAt: string;
}

export interface ProcessPaymentPayload {
  invoiceId: string;
  amount: number;
  paymentMethod: PaymentMethod;
  idempotencyKey: string;
  notes?: string;
}
