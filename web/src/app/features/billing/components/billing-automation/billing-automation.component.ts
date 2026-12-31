import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { BillingAutomationService } from '../../services/billing-automation.service';
import { BillingRun, DunningCase, DunningStatus } from '../../models/dunning.model';

@Component({
  selector: 'app-billing-automation',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  templateUrl: './billing-automation.component.html',
  styleUrl: './billing-automation.component.css'
})
export class BillingAutomationComponent implements OnInit {
  private readonly automationService = inject(BillingAutomationService);

  activeTab = signal<'runs' | 'dunning'>('runs');
  isLoading = signal<boolean>(true);
  isTriggering = signal<boolean>(false);
  successMessage = signal<string | null>(null);
  errorMessage = signal<string | null>(null);

  runs = signal<BillingRun[]>([]);
  dunningCases = signal<DunningCase[]>([]);

  selectedDunningStatus: DunningStatus | 'ALL' = 'ALL';

  readonly dunningFilters: Array<{ label: string; value: DunningStatus | 'ALL' }> = [
    { label: 'All Cases', value: 'ALL' },
    { label: 'Open', value: 'OPEN' },
    { label: 'Retrying', value: 'RETRYING' },
    { label: 'In Grace Period', value: 'IN_GRACE_PERIOD' },
    { label: 'Exhausted', value: 'EXHAUSTED' },
    { label: 'Resolved', value: 'RESOLVED' }
  ];

  ngOnInit(): void {
    this.loadData();
  }

  setTab(tab: 'runs' | 'dunning'): void {
    this.activeTab.set(tab);
    this.loadData();
  }

  loadData(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    if (this.activeTab() === 'runs') {
      this.automationService.getBillingRuns().subscribe({
        next: (res) => {
          this.runs.set(res.items);
          this.isLoading.set(false);
        },
        error: (err) => {
          this.isLoading.set(false);
          this.errorMessage.set(err.error?.message || 'Failed to load billing run history');
        }
      });
    } else {
      const statusFilter = this.selectedDunningStatus === 'ALL' ? undefined : this.selectedDunningStatus;
      this.automationService.getDunningCases(statusFilter).subscribe({
        next: (res) => {
          this.dunningCases.set(res.items);
          this.isLoading.set(false);
        },
        error: (err) => {
          this.isLoading.set(false);
          this.errorMessage.set(err.error?.message || 'Failed to load dunning cases');
        }
      });
    }
  }

  onDunningStatusFilterChange(status: DunningStatus | 'ALL'): void {
    this.selectedDunningStatus = status;
    this.loadData();
  }

  triggerManualRun(): void {
    this.isTriggering.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.automationService.triggerBillingRun().subscribe({
      next: (run) => {
        this.isTriggering.set(false);
        this.successMessage.set(
          `Billing run completed successfully! Processed ${run.subscriptionsProcessed} subscriptions, created ${run.invoicesCreated} invoices, collected ${run.totalAmountCollected} USD.`
        );
        this.loadData();
      },
      error: (err) => {
        this.isTriggering.set(false);
        this.errorMessage.set(err.error?.message || 'Failed to execute billing run');
      }
    });
  }

  retryDunning(dCase: DunningCase, event: Event): void {
    event.stopPropagation();
    this.automationService.retryDunningCase(dCase.id).subscribe({
      next: (updated) => {
        this.loadData();
      },
      error: (err) => {
        alert(err.error?.message || 'Retry attempt failed');
      }
    });
  }
}

