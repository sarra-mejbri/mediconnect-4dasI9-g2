import { Injectable, inject } from '@angular/core';
import { LocalNotification } from '../models/mediconnect.models';
import { DemoDataService } from '../data/demo-data.service';
import { ApiClient } from './api-client.service';
import { ResourceService } from './resource.service';

@Injectable({ providedIn: 'root' })
export class NotificationService extends ResourceService<LocalNotification> {
  constructor() { super(inject(DemoDataService).notifications, inject(ApiClient).resource<LocalNotification>('/api/notifications')); }
}
