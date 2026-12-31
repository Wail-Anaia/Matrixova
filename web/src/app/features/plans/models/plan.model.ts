export type BillingCycle = 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'QUARTERLY' | 'ANNUAL' | 'CUSTOM';

export interface PlanFeature {
  id?: string;
  featureName: string;
  featureValue?: string;
  isIncluded: boolean;
  displayOrder: number;
}

export interface Plan {
  id: string;
  organizationId: string;
  name: string;
  code: string;
  description?: string;
  billingCycle: BillingCycle;
  intervalCount: number;
  durationDays: number;
  price: number;
  currency: string;
  gracePeriodDays: number;
  maxFreezesAllowed: number;
  maxFreezeDaysTotal: number;
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
  features: PlanFeature[];
}

export interface CreatePlanPayload {
  name: string;
  code: string;
  description?: string;
  billingCycle: BillingCycle;
  intervalCount: number;
  durationDays: number;
  price: number;
  currency: string;
  gracePeriodDays?: number;
  maxFreezesAllowed?: number;
  maxFreezeDaysTotal?: number;
  features?: PlanFeature[];
}

export interface UpdatePlanPayload {
  name: string;
  description?: string;
  billingCycle: BillingCycle;
  intervalCount: number;
  durationDays: number;
  price: number;
  gracePeriodDays: number;
  maxFreezesAllowed: number;
  maxFreezeDaysTotal: number;
  isActive?: boolean;
  features?: PlanFeature[];
}
