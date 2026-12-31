import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Subject, debounceTime, distinctUntilChanged } from 'rxjs';
import { Customer, CustomerStatus, CustomerSummary } from '../../models/customer.model';
import { CustomerService } from '../../services/customer.service';
import { CustomerModalComponent } from '../customer-modal/customer-modal.component';

@Component({
  selector: 'app-customer-list',
  standalone: true,
  imports: [CommonModule, FormsModule, CustomerModalComponent],
  templateUrl: './customer-list.component.html',
  styleUrls: ['./customer-list.component.css']
})
export class CustomerListComponent implements OnInit {
  private readonly customerService = inject(CustomerService);
  private readonly router = inject(Router);

  customers: CustomerSummary[] = [];
  isLoading = true;
  errorMessage: string | null = null;

  // Search & Filter state
  searchQuery = '';
  selectedStatus: CustomerStatus | '' = '';
  private searchSubject = new Subject<string>();

  // Pagination state
  currentPage = 0;
  pageSize = 15;
  totalElements = 0;
  totalPages = 0;

  // Modal state
  isModalOpen = false;
  selectedCustomerToEdit: Customer | null = null;

  // Status Action dropdown
  activeActionMenuId: string | null = null;

  ngOnInit(): void {
    this.searchSubject
      .pipe(debounceTime(300), distinctUntilChanged())
      .subscribe(() => {
        this.currentPage = 0;
        this.loadCustomers();
      });

    this.loadCustomers();
  }

  onSearchChange(query: string): void {
    this.searchSubject.next(query);
  }

  onStatusFilter(status: CustomerStatus | ''): void {
    this.selectedStatus = status;
    this.currentPage = 0;
    this.loadCustomers();
  }

  loadCustomers(): void {
    this.isLoading = true;
    this.errorMessage = null;

    const statusFilter = this.selectedStatus ? this.selectedStatus : undefined;

    this.customerService
      .getCustomers(this.searchQuery, statusFilter, undefined, this.currentPage, this.pageSize)
      .subscribe({
        next: response => {
          this.customers = response.items;
          this.totalElements = response.totalElements;
          this.totalPages = response.totalPages;
          this.isLoading = false;
        },
        error: err => {
          this.isLoading = false;
          this.errorMessage = err.error?.message || 'Failed to load customers from server.';
        }
      });
  }

  goToPage(page: number): void {
    if (page >= 0 && page < this.totalPages) {
      this.currentPage = page;
      this.loadCustomers();
    }
  }

  openCreateModal(): void {
    this.selectedCustomerToEdit = null;
    this.isModalOpen = true;
  }

  openEditModal(customer: CustomerSummary, event: Event): void {
    event.stopPropagation();
    this.customerService.getCustomerById(customer.id).subscribe({
      next: fullCust => {
        this.selectedCustomerToEdit = fullCust;
        this.isModalOpen = true;
        this.closeActionMenu();
      }
    });
  }

  onCustomerSaved(): void {
    this.isModalOpen = false;
    this.loadCustomers();
  }

  view360(customerId: string): void {
    this.router.navigate(['/customers', customerId]);
  }

  toggleActionMenu(customerId: string, event: Event): void {
    event.stopPropagation();
    this.activeActionMenuId = this.activeActionMenuId === customerId ? null : customerId;
  }

  closeActionMenu(): void {
    this.activeActionMenuId = null;
  }

  changeStatus(customer: CustomerSummary, status: CustomerStatus, event: Event): void {
    event.stopPropagation();
    this.closeActionMenu();
    this.customerService.updateCustomerStatus(customer.id, status).subscribe({
      next: () => this.loadCustomers(),
      error: err => alert(err.error?.message || 'Failed to update status')
    });
  }

  archiveCustomer(customer: CustomerSummary, event: Event): void {
    event.stopPropagation();
    this.closeActionMenu();
    if (confirm(`Are you sure you want to archive ${customer.displayName}?`)) {
      this.customerService.archiveCustomer(customer.id, 'Archived by user').subscribe({
        next: () => this.loadCustomers(),
        error: err => alert(err.error?.message || 'Failed to archive customer')
      });
    }
  }

  getInitials(name: string): string {
    if (!name) return 'M';
    const parts = name.trim().split(' ');
    if (parts.length >= 2) {
      return (parts[0][0] + parts[1][0]).toUpperCase();
    }
    return name.substring(0, 2).toUpperCase();
  }
}
