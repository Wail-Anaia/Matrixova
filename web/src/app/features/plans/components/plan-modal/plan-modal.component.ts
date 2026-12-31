import { Component, EventEmitter, Input, Output, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, ReactiveFormsModule, FormBuilder, FormGroup, Validators, FormArray } from '@angular/forms';
import { Plan, CreatePlanPayload, UpdatePlanPayload, BillingCycle } from '../../models/plan.model';
import { PlanService } from '../../services/plan.service';

@Component({
  selector: 'app-plan-modal',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './plan-modal.component.html',
  styleUrl: './plan-modal.component.css'
})
export class PlanModalComponent implements OnInit {
  @Input() planToEdit: Plan | null = null;
  @Output() close = new EventEmitter<void>();
  @Output() saved = new EventEmitter<Plan>();

  private readonly fb = inject(FormBuilder);
  private readonly planService = inject(PlanService);

  planForm!: FormGroup;
  isSubmitting = false;
  errorMessage: string | null = null;

  readonly billingCycles: BillingCycle[] = ['DAILY', 'WEEKLY', 'MONTHLY', 'QUARTERLY', 'ANNUAL', 'CUSTOM'];

  ngOnInit(): void {
    this.initForm();
  }

  get isEditMode(): boolean {
    return !!this.planToEdit;
  }

  get featuresArray(): FormArray {
    return this.planForm.get('features') as FormArray;
  }

  private initForm(): void {
    this.planForm = this.fb.group({
      name: [this.planToEdit?.name || '', [Validators.required, Validators.maxLength(255)]],
      code: [
        { value: this.planToEdit?.code || '', disabled: this.isEditMode },
        [Validators.required, Validators.maxLength(50)]
      ],
      description: [this.planToEdit?.description || ''],
      billingCycle: [this.planToEdit?.billingCycle || 'MONTHLY', Validators.required],
      intervalCount: [this.planToEdit?.intervalCount || 1, [Validators.required, Validators.min(1)]],
      durationDays: [this.planToEdit?.durationDays || 30, [Validators.required, Validators.min(1)]],
      price: [this.planToEdit?.price || 0, [Validators.required, Validators.min(0)]],
      currency: [{ value: this.planToEdit?.currency || 'USD', disabled: this.isEditMode }, [Validators.required, Validators.minLength(3), Validators.maxLength(3)]],
      gracePeriodDays: [this.planToEdit?.gracePeriodDays ?? 3, [Validators.required, Validators.min(0)]],
      maxFreezesAllowed: [this.planToEdit?.maxFreezesAllowed ?? 1, [Validators.required, Validators.min(0)]],
      maxFreezeDaysTotal: [this.planToEdit?.maxFreezeDaysTotal ?? 30, [Validators.required, Validators.min(0)]],
      features: this.fb.array([])
    });

    if (this.planToEdit?.features) {
      this.planToEdit.features.forEach(f => {
        this.addFeature(f.featureName, f.featureValue, f.isIncluded);
      });
    }
  }

  addFeature(name = '', value = '', included = true): void {
    this.featuresArray.push(
      this.fb.group({
        featureName: [name, Validators.required],
        featureValue: [value],
        isIncluded: [included],
        displayOrder: [this.featuresArray.length + 1]
      })
    );
  }

  removeFeature(index: number): void {
    this.featuresArray.removeAt(index);
  }

  onSubmit(): void {
    if (this.planForm.invalid) {
      this.planForm.markAllAsTouched();
      return;
    }

    this.isSubmitting = true;
    this.errorMessage = null;

    const formVal = this.planForm.getRawValue();

    if (this.isEditMode && this.planToEdit) {
      const payload: UpdatePlanPayload = {
        name: formVal.name,
        description: formVal.description,
        billingCycle: formVal.billingCycle,
        intervalCount: formVal.intervalCount,
        durationDays: formVal.durationDays,
        price: formVal.price,
        gracePeriodDays: formVal.gracePeriodDays,
        maxFreezesAllowed: formVal.maxFreezesAllowed,
        maxFreezeDaysTotal: formVal.maxFreezeDaysTotal,
        features: formVal.features
      };

      this.planService.updatePlan(this.planToEdit.id, payload).subscribe({
        next: (updated) => {
          this.isSubmitting = false;
          this.saved.emit(updated);
        },
        error: (err) => {
          this.isSubmitting = false;
          this.errorMessage = err.error?.message || 'Failed to update plan.';
        }
      });
    } else {
      const payload: CreatePlanPayload = {
        name: formVal.name,
        code: formVal.code,
        description: formVal.description,
        billingCycle: formVal.billingCycle,
        intervalCount: formVal.intervalCount,
        durationDays: formVal.durationDays,
        price: formVal.price,
        currency: formVal.currency,
        gracePeriodDays: formVal.gracePeriodDays,
        maxFreezesAllowed: formVal.maxFreezesAllowed,
        maxFreezeDaysTotal: formVal.maxFreezeDaysTotal,
        features: formVal.features
      };

      this.planService.createPlan(payload).subscribe({
        next: (created) => {
          this.isSubmitting = false;
          this.saved.emit(created);
        },
        error: (err) => {
          this.isSubmitting = false;
          this.errorMessage = err.error?.message || 'Failed to create plan.';
        }
      });
    }
  }

  onCancel(): void {
    this.close.emit();
  }
}
