import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'customers'
  },
  {
    path: 'customers',
    loadComponent: () => import('./features/customers/components/customer-list/customer-list.component').then(m => m.CustomerListComponent)
  },
  {
    path: 'customers/:id',
    loadComponent: () => import('./features/customers/components/customer-detail/customer-detail.component').then(m => m.CustomerDetailComponent)
  },
  {
    path: 'plans',
    loadComponent: () => import('./features/plans/components/plan-list/plan-list.component').then(m => m.PlanListComponent)
  },
  {
    path: 'subscriptions',
    loadComponent: () => import('./features/subscriptions/components/subscription-list/subscription-list.component').then(m => m.SubscriptionListComponent)
  },
  {
    path: 'subscriptions/:id',
    loadComponent: () => import('./features/subscriptions/components/subscription-detail/subscription-detail.component').then(m => m.SubscriptionDetailComponent)
  },
  {
    path: 'invoices',
    loadComponent: () => import('./features/billing/components/invoice-list/invoice-list.component').then(m => m.InvoiceListComponent)
  },
  {
    path: 'invoices/:id',
    loadComponent: () => import('./features/billing/components/invoice-detail/invoice-detail.component').then(m => m.InvoiceDetailComponent)
  },
  {
    path: 'billing/automation',
    loadComponent: () => import('./features/billing/components/billing-automation/billing-automation.component').then(m => m.BillingAutomationComponent)
  },
  {
    path: 'attendance',
    loadComponent: () => import('./features/attendance/components/attendance-dashboard/attendance-dashboard.component').then(m => m.AttendanceDashboardComponent)
  }
];
