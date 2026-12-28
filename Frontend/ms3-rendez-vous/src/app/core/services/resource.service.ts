import { computed } from '@angular/core';
import { LocalCollection } from '../data/demo-data.service';
import { Entity, EntityId } from '../models/mediconnect.models';
import { ApiResource } from './api-client.service';

export class ResourceService<T extends Entity> {
  readonly items = computed(() => this.local.items());
  constructor(protected readonly local: LocalCollection<T>, readonly api: ApiResource<T>) {}
  find(id: EntityId): T | undefined { return this.local.find(id); }
  create(value: Omit<T, 'id'>): T { return this.local.add(value); }
  update(id: EntityId, value: Partial<Omit<T, 'id'>>): void { this.local.update(id, value); }
  remove(id: EntityId): void { this.local.remove(id); }
}
