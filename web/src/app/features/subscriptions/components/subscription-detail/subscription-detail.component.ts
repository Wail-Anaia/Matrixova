import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { Subscription } from '../../models/subscription.model';
import { SubscriptionService } from '../../services/subscription.service';
import { SubscriptionFreezeModalComponent } from '../subscription-freeze-modal/subscription-freeze-modal.component';

@Component({
  selector: 'app-subscription-detail',
  standalone: true,
  imports: [CommonModule, RouterModule, SubscriptionFreezeModalComponent],
  templateUrl: './subscription-detail.component.html',
  styleUrl: './subscription-detail.component.css'
})
export class SubscriptionDetailComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly subscriptionService = inject(SubscriptionService);

  subscription = signal<Subscription | null>(null);
  isLoading = signal<boolean>(true);
  isFreezeModalOpen = signal<boolean>(false);
  isActionLoading = signal<boolean>(false);

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.loadSubscription(id);
    }
  }

  loadSubscription(id: string): void {
    this.isLoading.set(true);
    this.subscriptionService.getSubscriptionById(id).subscribe({
      next: (data) => {
        this.subscription.set(data);
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
      }
    });
  }

  openFreezeModal(): void {
    this.isFreezeModalOpen.set(true);
  }

  closeFreezeModal(): void {
    this.isFreezeModalOpen.set(false);
  }

  onFrozen(updated: Subscription): void {
    this.closeFreezeModal();
    this.subscription.set(updated);
  }

  resumeSubscription(): void {
    const sub = this.subscription();
    if (!sub) return;

    if (!confirm(`Are you sure you want to resume subscription ${sub.subscriptionNumber}?`)) {
      return;
    }

    this.isActionLoading.set(true);
    this.subscriptionService.resumeSubscription(sub.id, 'Resumed by operator').subscribe({
      next: (updated) => {
        this.subscription.set(updated);
        this.isActionLoading.set(false);
      },
      error: (err) => {
        this.isActionLoading.set(false);
        alert(err.error?.message || 'Failed to resume subscription.');
      }
    });
  }

  cancelSubscription(): void {
    const sub = this.subscription();
    if (!sub) return;

    const reason = prompt(`Enter cancellation reason for subscription ${sub.subscriptionNumber}:`, 'Customer requested cancellation');
    if (reason === null) return;

    this.isActionLoading.set(true);
    this.subscriptionService.cancelSubscription(sub.id, {
      cancellationReason: reason,
      immediate: true
    }).subscribe({
      next: (updated) => {
        this.subscription.set(updated);
        this.isActionLoading.set(false);
      },
      error: (err) => {
        this.isActionLoading.set(false);
        alert(err.error?.message || 'Failed to cancel subscription.');
      }
    });
  }
}
