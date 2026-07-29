import { Routes } from '@angular/router';
import {EmployeeList} from './employee-list/employee-list';
import { adminGuard } from './core/auth/admin.guard';
import { UserManagementComponent } from './users/user-management.component';

export const routes: Routes = [

  {
    path: 'login',
    loadComponent: () =>
      import('./features/auth/login/login.component')
      .then(c => c.LoginComponent)
  },

  {
    path: 'employees',
    component: EmployeeList
  },

  {
    path: 'admin/users',
    canActivate: [adminGuard],
    component: UserManagementComponent
  },

  {
    path: '',
    redirectTo: 'login',
    pathMatch: 'full'
  },

  {
    path: '**',
    redirectTo: 'login'
  }

];