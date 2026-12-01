import { Component, ElementRef, inject, input, output, signal, viewChild } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { LocationOption, ProfileChanges, UserProfile } from '../../../core/models/profile.models';

const BIO_MAX_LENGTH = 300;
const AVATAR_MAX_BYTES = 2 * 1024 * 1024;
const AVATAR_TYPES = ['image/jpeg', 'image/png', 'image/webp', 'image/gif'];

@Component({
  selector: 'app-profile-edit-dialog',
  imports: [ReactiveFormsModule],
  templateUrl: './profile-edit-dialog.html',
  styleUrl: './profile-edit-dialog.css',
})
export class ProfileEditDialog {
  readonly profile = input.required<UserProfile>();
  readonly locations = input<LocationOption[]>([]);
  readonly saved = output<ProfileChanges>();

  protected readonly bioMaxLength = BIO_MAX_LENGTH;
  protected readonly avatarPreview = signal<string | null>(null);
  protected readonly avatarError = signal<string | null>(null);

  protected readonly form = inject(FormBuilder).group({
    locationId: [null as number | null],
    bio: ['', Validators.maxLength(BIO_MAX_LENGTH)],
  });

  /** `undefined` while the photo is unchanged. */
  private avatarChange: File | null | undefined;
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  open(): void {
    const { avatarUrl, location, bio } = this.profile();
    this.form.reset({ locationId: location?.id ?? null, bio: bio ?? '' });
    this.avatarChange = undefined;
    this.setPreview(avatarUrl);
    this.avatarError.set(null);
    this.dialog().nativeElement.showModal();
  }

  protected close(): void {
    this.dialog().nativeElement.close();
  }

  protected onAvatarSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) {
      return;
    }
    if (!AVATAR_TYPES.includes(file.type)) {
      this.avatarError.set('Choose a JPG, PNG, WebP or GIF image.');
      return;
    }
    if (file.size > AVATAR_MAX_BYTES) {
      this.avatarError.set('The image must be smaller than 2 MB.');
      return;
    }
    this.avatarError.set(null);
    this.avatarChange = file;
    this.setPreview(URL.createObjectURL(file));
  }

  protected removeAvatar(): void {
    this.avatarChange = null;
    this.setPreview(null);
  }

  // Object URLs for local previews stay in memory until they are revoked.
  private setPreview(url: string | null): void {
    const previous = this.avatarPreview();
    if (previous?.startsWith('blob:')) {
      URL.revokeObjectURL(previous);
    }
    this.avatarPreview.set(url);
  }

  protected save(): void {
    if (this.form.invalid) {
      return;
    }
    const { locationId, bio } = this.form.getRawValue();
    this.saved.emit({
      locationId: locationId ?? null,
      bio: bio?.trim() || null,
      avatar: this.avatarChange,
    });
    this.close();
  }
}
