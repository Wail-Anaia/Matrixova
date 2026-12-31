import { Component, EventEmitter, Input, Output, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Subscription, PauseSubscriptionPayload } from '../../models/subscription.model';
import { SubscriptionService } from '../../services/subscription.service';

@Component({
  selector: 'app-subscription-freeze-modal',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './subscription-freeze-modal.component.html',
  styleUrl: './subscription-freeze-modal.component.css'
})
export class SubscriptionFreezeModalComponent implements OnInit {
  @Input({ required: true }) subscription!: Subscription;
  @Output() close = new EventEmitter<void>();
  @Output() frozen = new EventEmitter<Subscription>();

  private readonly fb = inject(FormBuilder);
  private readonly subscriptionService = inject(SubscriptionService);

  freezeForm!: FormGroup;
  isSubmitting = false;
  errorMessage: string | null = null;

  ngOnInit(): void {
    const today = new Date().toISOString().split('T')[0];
    const defaultEnd = new Date(Date.now() + 14 * 24 * 60 * 60 * 1000).toISOString().split('T')[0];

    this.freezeForm = this.fb.group({
      freezeStartDate: [today, Validators.required],
      freezeEndDate: [defaultEnd, Validators.required],
      reason: ['']
    });
  }

  get remainingFreezes(): number {
    return Math.max(0, this.subscription.maxFreezesAllowed - this.subscription.freezeCountUsed);
  }

  get remainingFreezeDays(): number {
    return Math.max(0, this.subscription.maxFreezeDaysTotal - this.subscription.freezeDaysUsed);
  }

  get calculatedFreezeDays(): number {
    const start = this.freezeForm?.get('freezeStartDate')?.value;
    const end = this.freezeForm?.get('freezeEndDate')?.value;
    if (!start || !end) return 0;
    const diff = (new Date(end).getTime() - new Date(start).getTime()) / (1000 * 3600 * 24) + 1;
    return Math.max(0, Math.round(diff));
  }

  onSubmit(): void {
    if (this.freezeForm.invalid) {
      this.freezeForm.markAllAsTouched();
      return;
    }

    if (this.calculatedFreezeDays > this.remainingFreezeDays) {
      this.errorMessage = `Requested freeze (${this.calculatedFreezeDays} days) exceeds available quota (${this.remainingFreezeDays} days).`;
      return;
    }

    this.isSubmitting = true;
    this.errorMessage = null;

    const payload: PauseSubscriptionPayload = this.freezeForm.value;

    this.subscriptionService.pauseSubscription(this.subscription.id, payload).subscribe({
      next: (updated) => {
        this.isSubmitting = false;
        this.frozen.emit(updated);
      },
      error: (err) => {
        this.isSubmitting = false;
        this.errorMessage = err.error?.message || 'Failed to pause subscription.';
      }
    });
  }

  onCancel(): void {
    this.close.emit();
  }
}
