import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { EmployeeRole, KeycloakUserAdminService } from '../core/admin/keycloak-user-admin.service';

@Component({
  selector: 'app-user-management',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './user-management.component.html',
  styleUrl: './user-management.component.scss',
})
export class UserManagementComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(KeycloakUserAdminService);
  readonly busy = signal(false);
  readonly message = signal<string | null>(null);
  readonly error = signal<string | null>(null);
  readonly form = this.fb.nonNullable.group({
    username: ['', [Validators.required, Validators.minLength(3)]],
    email: ['', [Validators.required, Validators.email]],
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    password: ['', [Validators.required, Validators.minLength(12)]],
    role: ['EMPLOYEE_READER' as EmployeeRole, Validators.required],
    temporaryPassword: [true],
  });

  submit(): void {
    this.message.set(null);
    this.error.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.api.createUser(this.form.getRawValue()).subscribe({
      next: (u) => {
        this.busy.set(false);
        this.message.set(`User ${u.username} created.`);
        this.form.reset({
          role: 'EMPLOYEE_READER',
          temporaryPassword: true,
          username: '',
          email: '',
          firstName: '',
          lastName: '',
          password: '',
        });
      },
      error: (e) => {
        this.busy.set(false);
        this.error.set(e.error?.message ?? 'Could not create user.');
      },
    });
  }
}
