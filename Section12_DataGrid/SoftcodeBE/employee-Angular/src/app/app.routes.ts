import { Routes } from '@angular/router';

import { authGuard } from './core/auth/admin.guard';
import { EmployeeList } from './employee-list/employee-list';
import { LoginComponent } from './features/auth/login/login.component';
import { UserManagementComponent } from './users/user-management.component';

export const routes: Routes = [
  {
    path: 'login',
    component: LoginComponent,
  },
  {
    path: 'employees',
    canActivate: [authGuard],
    component: EmployeeList,
  },
  {
    path: 'admin/users',
    canActivate: [authGuard],
    component: UserManagementComponent,
  },
  {
    path: '',
    redirectTo: 'login',
    pathMatch: 'full',
  },
  {
    path: '**',
    redirectTo: 'login',
  },
];
