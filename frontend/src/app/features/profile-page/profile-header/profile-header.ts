import { PhotoMenu } from '../../reports/photo-menu';
import { Component, input, output } from '@angular/core';

import { UserProfile } from '../../../core/models/profile.models';

@Component({
  imports: [PhotoMenu],
  selector: 'app-profile-header',
  templateUrl: './profile-header.html',
  styleUrl: './profile-header.css',
})
export class ProfileHeader {
  readonly profile = input.required<UserProfile>();
  readonly isOwnProfile = input(false);
  readonly edit = output<void>();
  readonly logout = output<void>();
}
