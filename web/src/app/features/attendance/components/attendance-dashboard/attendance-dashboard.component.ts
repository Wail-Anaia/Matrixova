import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AttendanceService, BranchSummary } from '../../services/attendance.service';
import { Attendance, BranchOccupancy, AttendanceStatus, PageResponse } from '../../models/attendance.model';

@Component({
  selector: 'app-attendance-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './attendance-dashboard.component.html',
  styleUrls: ['./attendance-dashboard.component.css']
})
export class AttendanceDashboardComponent implements OnInit {
  private readonly attendanceService = inject(AttendanceService);

  // State signals
  branches = signal<BranchSummary[]>([]);
  selectedBranchId = signal<string>('');
  occupancy = signal<BranchOccupancy | null>(null);
  liveAttendees = signal<Attendance[]>([]);
  historyItems = signal<Attendance[]>([]);
  lastScanResult = signal<Attendance | null>(null);

  isLoading = signal<boolean>(false);
  isScanning = signal<boolean>(false);
  qrInput = signal<string>('');
  activeTab = signal<'live' | 'history'>('live');

  // History pagination
  historyPage = signal<number>(0);
  historyTotalPages = signal<number>(1);
  historyTotalElements = signal<number>(0);
  selectedStatusFilter = signal<AttendanceStatus | ''>('');

  errorMessage = signal<string | null>(null);

  ngOnInit(): void {
    this.loadBranches();
  }

  loadBranches(): void {
    this.attendanceService.getBranches().subscribe({
      next: (branches) => {
        this.branches.set(branches);
        if (branches.length > 0) {
          this.selectedBranchId.set(branches[0].id);
          this.refreshDashboard();
        }
      },
      error: (err) => {
        console.error('Failed to load branches', err);
      }
    });
  }

  onBranchChange(branchId: string): void {
    this.selectedBranchId.set(branchId);
    this.refreshDashboard();
  }

  refreshDashboard(): void {
    const branchId = this.selectedBranchId();
    if (!branchId) return;

    // Load branch occupancy
    this.attendanceService.getBranchOccupancy(branchId).subscribe({
      next: (data) => this.occupancy.set(data),
      error: (err) => console.error('Failed to load occupancy', err)
    });

    // Load live attendees
    this.attendanceService.getLiveAttendees(branchId).subscribe({
      next: (data) => this.liveAttendees.set(data),
      error: (err) => console.error('Failed to load live attendees', err)
    });

    if (this.activeTab() === 'history') {
      this.loadHistory();
    }
  }

  onQrSubmit(): void {
    const token = this.qrInput().trim();
    const branchId = this.selectedBranchId();

    if (!token || !branchId) return;

    this.isScanning.set(true);
    this.errorMessage.set(null);

    this.attendanceService.checkInWithQr({
      qrToken: token,
      branchId: branchId
    }).subscribe({
      next: (result) => {
        this.isScanning.set(false);
        this.qrInput.set('');
        this.lastScanResult.set(result);
        this.refreshDashboard();
      },
      error: (err) => {
        this.isScanning.set(false);
        this.errorMessage.set(err.error?.message || 'QR verification failed');
      }
    });
  }

  checkOut(attendanceId: string): void {
    this.attendanceService.checkOut(attendanceId).subscribe({
      next: () => {
        this.refreshDashboard();
      },
      error: (err) => {
        console.error('Checkout failed', err);
      }
    });
  }

  switchTab(tab: 'live' | 'history'): void {
    this.activeTab.set(tab);
    if (tab === 'history') {
      this.loadHistory();
    }
  }

  loadHistory(page: number = 0): void {
    this.historyPage.set(page);
    this.isLoading.set(true);

    this.attendanceService.searchAttendance({
      branchId: this.selectedBranchId() || undefined,
      status: this.selectedStatusFilter() || undefined,
      page: page,
      size: 15
    }).subscribe({
      next: (res: PageResponse<Attendance>) => {
        this.historyItems.set(res.items);
        this.historyTotalPages.set(res.totalPages);
        this.historyTotalElements.set(res.totalElements);
        this.isLoading.set(false);
      },
      error: (err) => {
        console.error('Failed to load attendance history', err);
        this.isLoading.set(false);
      }
    });
  }

  filterByStatus(status: AttendanceStatus | ''): void {
    this.selectedStatusFilter.set(status);
    this.loadHistory(0);
  }

  dismissScanResult(): void {
    this.lastScanResult.set(null);
  }
}

