import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { AuthApi } from '../../../../core/services/auth-api';
import { TextField } from '../../../../shared/components/text-field/text-field';
import { FormValidators } from '../../../../shared/validators/form-validators';
import { AuthLayout } from '../../components/auth-layout/auth-layout';

@Component({
  selector: 'app-forgot-password',
  imports: [AuthLayout, ReactiveFormsModule, RouterLink, TextField],
  templateUrl: './forgot-password.html',
  styleUrl: '../../auth-form.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ForgotPassword {
  private readonly formBuilder = inject(FormBuilder);
  private readonly authApi = inject(AuthApi);

  protected readonly form = this.formBuilder.nonNullable.group({
    email: ['', [Validators.required, FormValidators.email]],
  });

  protected readonly submitting = signal(false);
  protected readonly sentTo = signal<string | null>(null);
  protected readonly errorMessage = signal<string | null>(null);

  protected onSubmit(): void {
    if (this.form.invalid || this.submitting()) {
      this.form.markAllAsTouched();
      return;
    }

    const email = this.form.getRawValue().email.trim();
    this.submitting.set(true);
    this.errorMessage.set(null);

    this.authApi
      .requestPasswordReset(email)
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: () => this.sentTo.set(email),
        error: () => this.errorMessage.set('Could not send the reset link. Please try again later.'),
      });
  }
}
