import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';

import { environment } from '../../../../environments/environment';
import { AuthService } from '../../../core/auth/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LoginComponent {
  private readonly formBuilder = inject(FormBuilder).nonNullable;
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  readonly loginForm = this.formBuilder.group({
    username: ['', [Validators.required, Validators.maxLength(150)]],
    password: ['', [Validators.required, Validators.maxLength(200)]],
  });

  loading = false;
  showPassword = false;
  errorMessage = '';

  constructor() {
    if (this.route.snapshot.queryParamMap.get('reason') === 'missing-role') {
      this.errorMessage = this.missingRoleMessage();
    }

    if (!this.authService.isAuthenticated()) {
      return;
    }

    if (this.hasAllowedRole()) {
      void this.router.navigate(['/employees']);
      return;
    }

    this.authService.clearSession();
    this.errorMessage = this.missingRoleMessage();
  }

  submit(): void {
    this.errorMessage = '';

    if (this.loginForm.invalid || this.loading) {
      this.loginForm.markAllAsTouched();
      return;
    }

    const { username, password } = this.loginForm.getRawValue();

    this.loading = true;

    this.authService.login(username.trim(), password).subscribe({
      next: () => {
        this.loading = false;

        if (!this.hasAllowedRole()) {
          console.warn(
            `Authenticated user does not have any allowed role for ` +
              `${environment.keycloak.apiClientId}. Required roles: ` +
              `${environment.keycloak.allowedRoles.join(', ')}.`,
          );

          this.authService.clearSession();
          this.errorMessage = this.missingRoleMessage();
          return;
        }

        const returnUrl =
          this.route.snapshot.queryParamMap.get('returnUrl');

        void this.router.navigateByUrl(
          returnUrl?.startsWith('/') ? returnUrl : '/employees',
        );
      },

      error: (error: HttpErrorResponse) => {
        this.loading = false;
        this.errorMessage = this.resolveErrorMessage(error);
      },
    });
  }

  togglePassword(): void {
    this.showPassword = !this.showPassword;
  }

  private hasAllowedRole(): boolean {
    return environment.keycloak.allowedRoles.some((role) =>
      this.authService.hasRole(role),
    );
  }

  private missingRoleMessage(): string {
    return (
      `Your account does not have an allowed role for ` +
      `${environment.keycloak.apiClientId}. Required role: ` +
      `${environment.keycloak.allowedRoles.join(' or ')}. ` +
      'Confirm the Keycloak role mapping and sign in again.'
    );
  }

  private resolveErrorMessage(error: HttpErrorResponse): string {
    const keycloakError = error.error?.error as string | undefined;
    const description = error.error?.error_description as string | undefined;

    if (keycloakError === 'invalid_grant') {
      return description === 'Account is not fully set up'
        ? 'The account has an unfinished required action or a temporary password.'
        : 'Invalid username or password.';
    }

    if (keycloakError === 'unauthorized_client') {
      return 'Direct Access Grants are not enabled for employee-web.';
    }

    if (keycloakError === 'invalid_client') {
      return 'The employee-web client configuration is invalid.';
    }

    if (description) {
      return description;
    }

    if (error.status === 0) {
      return 'Cannot connect to Keycloak. Check Web Origins and confirm Keycloak is running.';
    }

    return 'Login failed. Please try again.';
  }
}