import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { Customer360, CustomerStatus } from '../../models/customer.model';
import { CustomerService } from '../../services/customer.service';
import { CustomerModalComponent } from '../customer-modal/customer-modal.component';

@Component({
  selector: 'app-customer-detail',
  standalone: true,
  imports: [CommonModule, CustomerModalComponent],
  templateUrl: './customer-detail.component.html',
  styleUrls: ['./customer-detail.component.css']
})
export class CustomerDetailComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly customerService = inject(CustomerService);

  customerId: string | null = null;
  customer360: Customer360 | null = null;
  isLoading = true;
  errorMessage: string | null = null;

  activeTab: 'overview' | 'qr' | 'subscriptions' | 'invoices' | 'attendance' = 'overview';

  isEditModalOpen = false;
  isRotatingQr = false;

  ngOnInit(): void {
    this.customerId = this.route.snapshot.paramMap.get('id');
    if (this.customerId) {
      this.loadCustomer360();
    } else {
      this.errorMessage = 'No customer ID provided.';
      this.isLoading = false;
    }
  }

  loadCustomer360(): void {
    if (!this.customerId) return;
    this.isLoading = true;
    this.errorMessage = null;

    this.customerService.getCustomer360(this.customerId).subscribe({
      next: data => {
        this.customer360 = data;
        this.isLoading = false;
      },
      error: err => {
        this.isLoading = false;
        this.errorMessage = err.error?.message || 'Failed to load customer 360 profile.';
      }
    });
  }

  rotateQr(): void {
    if (!this.customerId) return;
    if (confirm('Rotating this QR code will immediately invalidate the previous passport pass. Continue?')) {
      this.isRotatingQr = true;
      this.customerService.rotateQr(this.customerId).subscribe({
        next: newQr => {
          this.isRotatingQr = false;
          if (this.customer360) {
            this.customer360.qrCredential = newQr;
          }
        },
        error: err => {
          this.isRotatingQr = false;
          alert(err.error?.message || 'Failed to rotate QR pass');
        }
      });
    }
  }

  updateStatus(newStatus: CustomerStatus): void {
    if (!this.customerId) return;
    this.customerService.updateCustomerStatus(this.customerId, newStatus).subscribe({
      next: updated => {
        if (this.customer360) {
          this.customer360.profile = updated;
          this.customer360.qrCredential.customerStatus = updated.status;
          this.customer360.qrCredential.valid = updated.status === 'ACTIVE';
        }
      },
      error: err => alert(err.error?.message || 'Failed to update status')
    });
  }

  onCustomerSaved(): void {
    this.isEditModalOpen = false;
    this.loadCustomer360();
  }

  goBack(): void {
    this.router.navigate(['/customers']);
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
