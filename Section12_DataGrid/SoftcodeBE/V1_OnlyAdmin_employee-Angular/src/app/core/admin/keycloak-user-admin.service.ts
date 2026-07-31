import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export type EmployeeRole = 'EMPLOYEE_READER' | 'EMPLOYEE_ADMIN';
export interface CreateUserRequest {
  username: string;
  email: string;
  firstName: string;
  lastName: string;
  password: string;
  temporaryPassword: boolean;
  role: EmployeeRole;
}
export interface CreatedUserResponse {
  id: string;
  username: string;
  email: string;
  role: EmployeeRole;
}

@Injectable({ providedIn: 'root' })
export class KeycloakUserAdminService {
  private readonly http = inject(HttpClient);
  createUser(request: CreateUserRequest): Observable<CreatedUserResponse> {
    return this.http.post<CreatedUserResponse>(`${environment.apiUrl}/api/admin/users`, request);
  }
}
