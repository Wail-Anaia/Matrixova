import { Component, EventEmitter, Input, Output, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { CreateSubscriptionPayload, Subscription } from '../../models/subscription.model';
import { SubscriptionService } from '../../services/subscription.service';
import { Plan } from '../../../plans/models/plan.model';
import { PlanService } from '../../../plans/services/plan.service';
import { CustomerSummary } from '../../../customers/models/customer.model';
import { CustomerService } from '../../../customers/services/customer.service';

@Component({
  selector: 'app-subscription-modal',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './subscription-modal.component.html',
  styleUrl: './subscription-modal.component.css'
})
export class SubscriptionModalComponent implements OnInit {
  @Input() preselectedCustomerId: string | null = null;
  @Output() close = new EventEmitter<void>();
  @Output() created = new EventEmitter<Subscription>();

  private readonly fb = inject(FormBuilder);
  private readonly subscriptionService = inject(SubscriptionService);
  private readonly planService = inject(PlanService);
  private readonly customerService = inject(CustomerService);

  subscriptionForm!: FormGroup;
  plans: Plan[] = [];
  customers: CustomerSummary[] = [];
  selectedPlan: Plan | null = null;

  isSubmitting = false;
  isLoadingData = true;
  errorMessage: string | null = null;

  ngOnInit(): void {
    const today = new Date().toISOString().split('T')[0];

    this.subscriptionForm = this.fb.group({
      customerId: [this.preselectedCustomerId || '', Validators.required],
      planId: ['', Validators.required],
      startDate: [today, Validators.required],
      autoRenew: [true],
      immediateActivation: [true]
    });

    this.subscriptionForm.get('planId')?.valueChanges.subscribe(planId => {
      this.selectedPlan = this.plans.find(p => p.id === planId) || null;
    });

    this.loadPrerequisites();
  }

  private loadPrerequisites(): void {
    this.isLoadingData = true;
    this.planService.listPlans(true).subscribe({
      next: (plans) => {
        this.plans = plans;
        if (plans.length > 0 && !this.subscriptionForm.get('planId')?.value) {
          this.subscriptionForm.patchValue({ planId: plans[0].id });
        }
      }
    });

    this.customerService.getCustomers(undefined, undefined, undefined, 0, 100).subscribe({
      next: (res) => {
        this.customers = res.items;
        this.isLoadingData = false;
      },
      error: () => {
        this.isLoadingData = false;
      }
    });
  }

  onSubmit(): void {
    if (this.subscriptionForm.invalid) {
      this.subscriptionForm.markAllAsTouched();
      return;
    }

    this.isSubmitting = true;
    this.errorMessage = null;

    const payload: CreateSubscriptionPayload = this.subscriptionForm.value;

    this.subscriptionService.createSubscription(payload).subscribe({
      next: (sub) => {
        this.isSubmitting = false;
        this.created.emit(sub);
      },
      error: (err) => {
        this.isSubmitting = false;
        this.errorMessage = err.error?.message || 'Failed to create subscription.';
      }
    });
  }

  onCancel(): void {
    this.close.emit();
  }
}
