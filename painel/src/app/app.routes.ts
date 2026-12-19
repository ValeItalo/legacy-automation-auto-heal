import { Routes } from '@angular/router';
import { authGuard } from './services/auth.guard';
import { LoginComponent } from './components/login/login.component';
import { DashboardComponent } from './components/dashboard/dashboard.component';
import { NewRunComponent } from './components/new-run/new-run.component';
import { RunDetailComponent } from './components/run-detail/run-detail.component';
import { HealEventsComponent } from './components/heal-events/heal-events.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'dashboard', component: DashboardComponent, canActivate: [authGuard] },
  { path: 'runs/new', component: NewRunComponent, canActivate: [authGuard] },
  { path: 'runs/:id', component: RunDetailComponent, canActivate: [authGuard] },
  { path: 'heal-events', component: HealEventsComponent, canActivate: [authGuard] },
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  { path: '**', redirectTo: 'dashboard' }
];
