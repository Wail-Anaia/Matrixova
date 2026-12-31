import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { Subject, debounceTime, distinctUntilChanged } from 'rxjs';
import { SubscriptionSummary, SubscriptionStatus } from '../../models/subscription.model';
import { SubscriptionService } from '../../services/subscription.service';
import { SubscriptionModalComponent } from '../subscription-modal/subscription-modal.component';

@Component({
  selector: 'app-subscription-list',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule, SubscriptionModalComponent],
  templateUrl: './subscription-list.component.html',
  styleUrl: './subscription-list.component.css'
})
export class SubscriptionListComponent implements OnInit {
  private readonly subscriptionService = inject(SubscriptionService);
  private readonly searchSubject = new Subject<string>();

  subscriptions = signal<SubscriptionSummary[]>([]);
  totalElements = signal<number>(0);
  totalPages = signal<number>(0);
  currentPage = signal<number>(0);
  pageSize = 20;

  searchQuery = '';
  selectedStatus: SubscriptionStatus | 'ALL' = 'ALL';
  isLoading = signal<boolean>(true);
  isCreateModalOpen = signal<boolean>(false);

  readonly statusFilters: Array<{ label: string; value: SubscriptionStatus | 'ALL' }> = [
    { label: 'All Statuses', value: 'ALL' },
    { label: 'Active', value: 'ACTIVE' },
    { label: 'Paused', value: 'PAUSED' },
    { label: 'Expiring', value: 'EXPIRING' },
    { label: 'Expired', value: 'EXPIRED' },
    { label: 'Cancelled', value: 'CANCELLED' },
    { label: 'Pending', value: 'PENDING' }
  ];

  ngOnInit(): void {
    this.searchSubject.pipe(
      debounceTime(300),
      distinctUntilChanged()
    ).subscribe(() => {
      this.currentPage.set(0);
      this.loadSubscriptions();
    });

    this.loadSubscriptions();
  }

  onSearchChange(): void {
    this.searchSubject.next(this.searchQuery);
  }

  onStatusFilterChange(status: SubscriptionStatus | 'ALL'): void {
    this.selectedStatus = status;
    this.currentPage.set(0);
    this.loadSubscriptions();
  }

  loadSubscriptions(): void {
    this.isLoading.set(true);

    const statusParam = this.selectedStatus === 'ALL' ? undefined : this.selectedStatus;

    this.subscriptionService.searchSubscriptions({
      query: this.searchQuery.trim() || undefined,
      status: statusParam,
      page: this.currentPage(),
      size: this.pageSize
    }).subscribe({
      next: (response) => {
        this.subscriptions.set(response.items);
        this.totalElements.set(response.totalElements);
        this.totalPages.set(response.totalPages);
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
      }
    });
  }

  goToPage(page: number): void {
    if (page >= 0 && page < this.totalPages()) {
      this.currentPage.set(page);
      this.loadSubscriptions();
    }
  }

  openCreateModal(): void {
    this.isCreateModalOpen.set(true);
  }

  closeCreateModal(): void {
    this.isCreateModalOpen.set(false);
  }

  onSubscriptionCreated(): void {
    this.closeCreateModal();
    this.loadSubscriptions();
  }
}
