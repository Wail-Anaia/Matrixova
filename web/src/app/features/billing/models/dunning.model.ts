export type DunningStatus = 'OPEN' | 'IN_GRACE_PERIOD' | 'RETRYING' | 'EXHAUSTED' | 'RESOLVED' | 'CANCELLED';

export interface DunningCase {
  id: string;
  organizationId: string;
  subscriptionId: string;
  invoiceId: string;
  customerId: string;
  customerName?: string;
  invoiceNumber?: string;
  subscriptionNumber?: string;
  status: DunningStatus;
  attemptCount: number;
  maxAttempts: number;
  nextRetryAt?: string;
  lastAttemptAt?: string;
  lastErrorMessage?: string;
  gracePeriodEndDate?: string;
  resolvedAt?: string;
  createdAt: string;
  updatedAt: string;
}

export type BillingRunType = 'AUTOMATED_RECURRING' | 'MANUAL_RECURRING' | 'DUNNING_SCAN';
export type BillingRunStatus = 'RUNNING' | 'COMPLETED' | 'FAILED';

export interface BillingRun {
  id: string;
  organizationId: string;
  runType: BillingRunType;
  status: BillingRunStatus;
  targetDate: string;
  subscriptionsProcessed: number;
  invoicesCreated: number;
  paymentsCollected: number;
  paymentsFailed: number;
  totalAmountCollected: number;
  errorSummary?: string;
  startedAt: string;
  completedAt?: string;
}

