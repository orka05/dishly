import { NotificationCenter } from './shared/notifications/notification-center';
import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, NotificationCenter],
  templateUrl: './app.html',
})
export class App {}
