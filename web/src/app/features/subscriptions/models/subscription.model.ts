import { BillingCycle } from '../../plans/models/plan.model';

export type SubscriptionStatus = 'PENDING' | 'ACTIVE' | 'PAUSED' | 'EXPIRING' | 'EXPIRED' | 'CANCELLED';

export interface SubscriptionFreeze {
  id: string;
  subscriptionId: string;
  freezeStartDate: string;
  freezeEndDate: string;
  actualResumeDate?: string;
  reason?: string;
  approvedBy?: string;
  createdAt: string;
}

export interface SubscriptionHistory {
  id: string;
  subscriptionId: string;
  fromStatus: SubscriptionStatus;
  toStatus: SubscriptionStatus;
  reason?: string;
  changedBy?: string;
  createdAt: string;
}

export interface SubscriptionSummary {
  id: string;
  organizationId: string;
  customerId: string;
  customerName: string;
  customerNumber: string;
  planId: string;
  planName: string;
  subscriptionNumber: string;
  status: SubscriptionStatus;
  startDate: string;
  endDate: string;
  nextBillingDate?: string;
  autoRenew: boolean;
  price: number;
  currency: string;
  billingCycle: BillingCycle;
  freezeCountUsed: number;
  freezeDaysUsed: number;
}

export interface Subscription {
  id: string;
  organizationId: string;
  customerId: string;
  customerName: string;
  customerNumber: string;
  planId: string;
  planName: string;
  subscriptionNumber: string;
  status: SubscriptionStatus;
  startDate: string;
  endDate: string;
  nextBillingDate?: string;
  autoRenew: boolean;
  gracePeriodEndDate?: string;
  pausedAt?: string;
  pauseResumeDate?: string;
  cancelledAt?: string;
  cancellationReason?: string;
  freezeCountUsed: number;
  freezeDaysUsed: number;
  price: number;
  currency: string;
  billingCycle: BillingCycle;
  intervalCount: number;
  durationDays: number;
  maxFreezesAllowed: number;
  maxFreezeDaysTotal: number;
  gracePeriodDays: number;
  version: number;
  createdAt: string;
  updatedAt: string;
  freezes: SubscriptionFreeze[];
  history: SubscriptionHistory[];
}

export interface CreateSubscriptionPayload {
  customerId: string;
  planId: string;
  startDate?: string;
  autoRenew?: boolean;
  immediateActivation?: boolean;
}

export interface PauseSubscriptionPayload {
  freezeStartDate: string;
  freezeEndDate?: string;
  freezeDays?: number;
  reason?: string;
}

export interface CancelSubscriptionPayload {
  cancellationReason?: string;
  immediate?: boolean;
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
