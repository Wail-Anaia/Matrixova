import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { Subject, debounceTime, distinctUntilChanged } from 'rxjs';
import { Invoice, InvoiceStatus } from '../../models/invoice.model';
import { InvoiceService } from '../../services/invoice.service';
import { PaymentModalComponent } from '../payment-modal/payment-modal.component';

@Component({
  selector: 'app-invoice-list',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule, PaymentModalComponent],
  templateUrl: './invoice-list.component.html',
  styleUrl: './invoice-list.component.css'
})
export class InvoiceListComponent implements OnInit {
  private readonly invoiceService = inject(InvoiceService);
  private readonly searchSubject = new Subject<string>();

  invoices = signal<Invoice[]>([]);
  totalElements = signal<number>(0);
  totalPages = signal<number>(0);
  currentPage = signal<number>(0);
  pageSize = 20;

  searchQuery = '';
  selectedStatus: InvoiceStatus | 'ALL' = 'ALL';
  isLoading = signal<boolean>(true);

  activeInvoiceForPayment = signal<Invoice | null>(null);

  readonly statusFilters: Array<{ label: string; value: InvoiceStatus | 'ALL' }> = [
    { label: 'All Invoices', value: 'ALL' },
    { label: 'Issued', value: 'ISSUED' },
    { label: 'Partially Paid', value: 'PARTIALLY_PAID' },
    { label: 'Paid', value: 'PAID' },
    { label: 'Overdue', value: 'OVERDUE' },
    { label: 'Void', value: 'VOID' }
  ];

  ngOnInit(): void {
    this.searchSubject.pipe(
      debounceTime(300),
      distinctUntilChanged()
    ).subscribe(() => {
      this.currentPage.set(0);
      this.loadInvoices();
    });

    this.loadInvoices();
  }

  onSearchChange(): void {
    this.searchSubject.next(this.searchQuery);
  }

  onStatusFilterChange(status: InvoiceStatus | 'ALL'): void {
    this.selectedStatus = status;
    this.currentPage.set(0);
    this.loadInvoices();
  }

  loadInvoices(): void {
    this.isLoading.set(true);
    this.invoiceService.searchInvoices({
      query: this.searchQuery.trim() || undefined,
      status: this.selectedStatus === 'ALL' ? undefined : this.selectedStatus,
      page: this.currentPage(),
      size: this.pageSize,
      sortBy: 'createdAt',
      sortDir: 'desc'
    }).subscribe({
      next: (res) => {
        this.invoices.set(res.items);
        this.totalElements.set(res.totalElements);
        this.totalPages.set(res.totalPages);
        this.isLoading.set(false);
      },
      error: (err) => {
        console.error('Failed to load invoices', err);
        this.isLoading.set(false);
      }
    });
  }

  goToPage(page: number): void {
    if (page >= 0 && page < this.totalPages()) {
      this.currentPage.set(page);
      this.loadInvoices();
    }
  }

  openPaymentModal(invoice: Invoice, event: Event): void {
    event.stopPropagation();
    this.activeInvoiceForPayment.set(invoice);
  }

  onPaymentSuccess(): void {
    this.activeInvoiceForPayment.set(null);
    this.loadInvoices();
  }
}
