import { Component, EventEmitter, Input, OnInit, Output, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { PaymentService } from '../../services/payment.service';
import { Invoice } from '../../models/invoice.model';
import { PaymentMethod } from '../../models/payment.model';

@Component({
  selector: 'app-payment-modal',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './payment-modal.component.html',
  styleUrl: './payment-modal.component.css'
})
export class PaymentModalComponent implements OnInit {
  private readonly paymentService = inject(PaymentService);

  @Input({ required: true }) invoice!: Invoice;
  @Output() close = new EventEmitter<void>();
  @Output() paymentSuccess = new EventEmitter<void>();

  amount = 0;
  paymentMethod: PaymentMethod = 'CASH';
  notes = '';
  isProcessing = signal<boolean>(false);
  errorMessage = signal<string | null>(null);

  readonly paymentMethods: Array<{ label: string; value: PaymentMethod }> = [
    { label: 'Cash', value: 'CASH' },
    { label: 'Credit Card', value: 'CREDIT_CARD' },
    { label: 'Debit Card', value: 'DEBIT_CARD' },
    { label: 'Bank Transfer', value: 'BANK_TRANSFER' },
    { label: 'Stripe Online', value: 'STRIPE' },
    { label: 'Cheque', value: 'CHEQUE' },
    { label: 'Other', value: 'OTHER' }
  ];

  ngOnInit(): void {
    if (this.invoice) {
      this.amount = this.invoice.remainingBalance;
    }
  }

  submitPayment(): void {
    if (this.amount <= 0) {
      this.errorMessage.set('Payment amount must be greater than 0');
      return;
    }

    if (this.amount > this.invoice.remainingBalance) {
      this.errorMessage.set(`Payment amount cannot exceed remaining balance of ${this.invoice.remainingBalance} ${this.invoice.currency}`);
      return;
    }

    this.isProcessing.set(true);
    this.errorMessage.set(null);

    const idempotencyKey = `pay-${this.invoice.id}-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`;

    this.paymentService.processPayment({
      invoiceId: this.invoice.id,
      amount: this.amount,
      paymentMethod: this.paymentMethod,
      idempotencyKey,
      notes: this.notes.trim() || undefined
    }).subscribe({
      next: () => {
        this.isProcessing.set(false);
        this.paymentSuccess.emit();
      },
      error: (err) => {
        this.isProcessing.set(false);
        this.errorMessage.set(err.error?.message || 'Failed to process payment. Please try again.');
      }
    });
  }
}
