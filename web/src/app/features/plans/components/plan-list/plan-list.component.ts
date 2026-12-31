import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Plan } from '../../models/plan.model';
import { PlanService } from '../../services/plan.service';
import { PlanModalComponent } from '../plan-modal/plan-modal.component';

@Component({
  selector: 'app-plan-list',
  standalone: true,
  imports: [CommonModule, PlanModalComponent],
  templateUrl: './plan-list.component.html',
  styleUrl: './plan-list.component.css'
})
export class PlanListComponent implements OnInit {
  private readonly planService = inject(PlanService);

  plans = signal<Plan[]>([]);
  isLoading = signal<boolean>(true);
  isModalOpen = signal<boolean>(false);
  selectedPlanToEdit = signal<Plan | null>(null);

  ngOnInit(): void {
    this.loadPlans();
  }

  loadPlans(): void {
    this.isLoading.set(true);
    this.planService.listPlans(false).subscribe({
      next: (data) => {
        this.plans.set(data);
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
      }
    });
  }

  openCreateModal(): void {
    this.selectedPlanToEdit.set(null);
    this.isModalOpen.set(true);
  }

  openEditModal(plan: Plan): void {
    this.selectedPlanToEdit.set(plan);
    this.isModalOpen.set(true);
  }

  closeModal(): void {
    this.isModalOpen.set(false);
    this.selectedPlanToEdit.set(null);
  }

  onPlanSaved(savedPlan: Plan): void {
    this.closeModal();
    this.loadPlans();
  }

  toggleActive(plan: Plan, event: Event): void {
    event.stopPropagation();
    const newStatus = !plan.isActive;
    this.planService.togglePlanStatus(plan.id, newStatus).subscribe({
      next: (updated) => {
        this.plans.update(list => list.map(p => p.id === updated.id ? updated : p));
      }
    });
  }
}
