import { Component, computed, inject, input } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

import { AuthSession } from '../../core/services/auth-session';

interface NavigationItem {
  readonly label: string;
  readonly icon: string;
  /** Items without a path are shown as disabled until their page exists. */
  readonly path?: string;
}

import { NotificationBell } from '../../shared/notifications/notification-center';

@Component({
  selector: 'app-site-navigation',
  imports: [NotificationBell, RouterLink, RouterLinkActive],
  templateUrl: './site-navigation.html',
  styleUrl: './site-navigation.css',
})
export class SiteNavigation {
  readonly showMobileNavigation = input(true);

  private readonly session = inject(AuthSession);

  protected readonly navigation = computed<readonly NavigationItem[]>(() => [
    { label: 'Home', icon: 'home.png', path: '/' },
    { label: 'Map', icon: 'map.svg', path: '/map' },
    { label: 'My Ingredients', icon: 'ingredients.svg', path: '/my-ingredients' },
    { label: 'Groceries', icon: 'groceries.png', path: '/groceries' },
    this.session.isLoggedIn()
      ? { label: 'Account', icon: 'account.png', path: '/profile' }
      : { label: 'Log in', icon: 'account.png', path: '/login' },
  ]);
}
