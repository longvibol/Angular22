import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AuthService } from '../core/auth/auth.service';
import { Employee } from '../models/employee.model';
import { EmployeeService } from '../services/employee-service';

@Component({
  selector: 'app-employee-list',
  imports: [DecimalPipe, DatePipe, RouterLink],
  templateUrl: './employee-list.html',
  styleUrl: './employee-list.css',
})
export class EmployeeList implements OnInit {
  private readonly employeeService = inject(EmployeeService);
  readonly auth = inject(AuthService);

  employees: Employee[] = [];
  isLoading = true;

  ngOnInit(): void {
    this.isLoading = true;
    this.employeeService.getEmployees().subscribe({
      next: (data: Employee[]) => {
        this.employees = data;
        this.isLoading = false;
      },
      error: (error: unknown) => {
        console.error('Error fetching employees:', error);
        this.isLoading = false;
      },
    });
  }
}
