import { Component, inject } from '@angular/core';
import { KeycloakService } from '../../../core/auth/keycloak.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss'
})
export class LoginComponent {
  private readonly keycloakService = inject(KeycloakService);

  login(): void {
    void this.keycloakService.login();
  }
}