import { Component, EventEmitter, Input, OnInit, Output, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Customer } from '../../models/customer.model';
import { CustomerService } from '../../services/customer.service';

@Component({
  selector: 'app-customer-modal',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './customer-modal.component.html',
  styleUrls: ['./customer-modal.component.css']
})
export class CustomerModalComponent implements OnInit {
  @Input() customerToEdit: Customer | null = null;
  @Output() close = new EventEmitter<void>();
  @Output() saved = new EventEmitter<Customer>();

  private readonly fb = inject(FormBuilder);
  private readonly customerService = inject(CustomerService);

  form!: FormGroup;
  isSubmitting = false;
  errorMessage: string | null = null;

  ngOnInit(): void {
    this.initForm();
  }

  private initForm(): void {
    this.form = this.fb.group({
      firstName: [this.customerToEdit?.firstName || '', [Validators.required, Validators.maxLength(100)]],
      lastName: [this.customerToEdit?.lastName || '', [Validators.required, Validators.maxLength(100)]],
      email: [this.customerToEdit?.email || '', [Validators.email, Validators.maxLength(255)]],
      phone: [this.customerToEdit?.phone || '', [Validators.maxLength(50)]],
      gender: [this.customerToEdit?.gender || ''],
      dateOfBirth: [this.customerToEdit?.dateOfBirth || ''],
      emergencyContactName: [this.customerToEdit?.emergencyContactName || ''],
      emergencyContactPhone: [this.customerToEdit?.emergencyContactPhone || ''],
      notes: [this.customerToEdit?.notes || ''],
      addressLine1: [''],
      city: [''],
      country: ['']
    });
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isSubmitting = true;
    this.errorMessage = null;

    const val = this.form.value;

    if (this.customerToEdit) {
      this.customerService.updateCustomer(this.customerToEdit.id, val).subscribe({
        next: updated => {
          this.isSubmitting = false;
          this.saved.emit(updated);
        },
        error: err => {
          this.isSubmitting = false;
          this.errorMessage = err.error?.message || 'Failed to update member profile.';
        }
      });
    } else {
      this.customerService.createCustomer(val).subscribe({
        next: created => {
          this.isSubmitting = false;
          this.saved.emit(created);
        },
        error: err => {
          this.isSubmitting = false;
          this.errorMessage = err.error?.message || 'Failed to create member.';
        }
      });
    }
  }
}
