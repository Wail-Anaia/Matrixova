import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { InvoiceService } from '../../services/invoice.service';
import { PaymentService } from '../../services/payment.service';
import { Invoice } from '../../models/invoice.model';
import { Payment } from '../../models/payment.model';
import { PaymentModalComponent } from '../payment-modal/payment-modal.component';

@Component({
  selector: 'app-invoice-detail',
  standalone: true,
  imports: [CommonModule, RouterModule, PaymentModalComponent],
  templateUrl: './invoice-detail.component.html',
  styleUrl: './invoice-detail.component.css'
})
export class InvoiceDetailComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly invoiceService = inject(InvoiceService);
  private readonly paymentService = inject(PaymentService);

  invoice = signal<Invoice | null>(null);
  payments = signal<Payment[]>([]);
  isLoading = signal<boolean>(true);
  isPaymentModalOpen = signal<boolean>(false);
  errorMessage = signal<string | null>(null);

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.loadInvoice(id);
    }
  }

  loadInvoice(id: string): void {
    this.isLoading.set(true);
    this.invoiceService.getInvoiceById(id).subscribe({
      next: (inv) => {
        this.invoice.set(inv);
        this.isLoading.set(false);
        this.loadPayments(id);
      },
      error: (err) => {
        this.isLoading.set(false);
        this.errorMessage.set(err.error?.message || 'Failed to load invoice details');
      }
    });
  }

  loadPayments(invoiceId: string): void {
    this.paymentService.getPaymentsByInvoiceId(invoiceId).subscribe({
      next: (list) => this.payments.set(list),
      error: (err) => console.error('Error loading payments', err)
    });
  }

  voidInvoice(): void {
    const inv = this.invoice();
    if (!inv) return;

    if (confirm(`Are you sure you want to void invoice ${inv.invoiceNumber}? This action is irreversible.`)) {
      this.invoiceService.voidInvoice(inv.id).subscribe({
        next: (updated) => {
          this.invoice.set(updated);
        },
        error: (err) => {
          alert(err.error?.message || 'Failed to void invoice');
        }
      });
    }
  }

  onPaymentSuccess(): void {
    this.isPaymentModalOpen.set(false);
    const inv = this.invoice();
    if (inv) {
      this.loadInvoice(inv.id);
    }
  }
}
