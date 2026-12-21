import { ReportContent } from './features/reports/report-content';
import { NotificationCenter } from './shared/notifications/notification-center';
import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, NotificationCenter, ReportContent],
  templateUrl: './app.html',
})
export class App {}
