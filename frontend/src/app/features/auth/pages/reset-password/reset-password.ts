import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { ApiProblem } from '../../../../core/models/auth.models';
import { AuthApi } from '../../../../core/services/auth-api';
import { TextField } from '../../../../shared/components/text-field/text-field';
import { FormValidators } from '../../../../shared/validators/form-validators';
import { AuthLayout } from '../../components/auth-layout/auth-layout';

/** Opened from the password reset email: /reset-password?token=... */
@Component({
  selector: 'app-reset-password',
  imports: [AuthLayout, ReactiveFormsModule, RouterLink, TextField],
  templateUrl: './reset-password.html',
  styleUrls: ['../../auth-form.css', './reset-password.css'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ResetPassword {
  private readonly formBuilder = inject(FormBuilder);
  private readonly authApi = inject(AuthApi);
  private readonly router = inject(Router);
  private readonly successDialog = viewChild.required<ElementRef<HTMLDialogElement>>('success');

  protected readonly token = inject(ActivatedRoute).snapshot.queryParamMap.get('token');

  protected readonly form = this.formBuilder.nonNullable.group({
    password: ['', [Validators.required, FormValidators.password]],
    confirmPassword: ['', [Validators.required, FormValidators.matches('password')]],
  });

  protected readonly submitting = signal(false);
  protected readonly linkError = signal<string | null>(
    this.token ? null : 'This password reset link is invalid.',
  );
  protected readonly errorMessage = signal<string | null>(null);

  constructor() {
    const { password, confirmPassword } = this.form.controls;
    password.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe(() => confirmPassword.updateValueAndValidity());
  }

  protected onSubmit(): void {
    if (!this.token || this.form.invalid || this.submitting()) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.errorMessage.set(null);

    this.authApi
      .resetPassword(this.token, this.form.getRawValue().password)
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: () => this.successDialog().nativeElement.showModal(),
        error: (error: HttpErrorResponse) => this.handleError(error),
      });
  }

  protected goToLogin(): void {
    this.router.navigateByUrl('/login', { replaceUrl: true });
  }

  private handleError(error: HttpErrorResponse): void {
    const problem = error.error as ApiProblem | null;
    // 400 without field errors: the link is unknown, expired or already used.
    if (error.status === 400 && !problem?.errors) {
      this.linkError.set(problem?.detail ?? 'This password reset link is invalid.');
      return;
    }
    this.errorMessage.set('Could not change the password. Please try again later.');
  }
}
