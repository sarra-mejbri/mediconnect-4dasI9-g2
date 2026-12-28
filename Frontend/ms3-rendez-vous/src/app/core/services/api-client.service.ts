import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Observable, catchError, map, throwError } from 'rxjs';
import { EntityId, Page, Query } from '../models/mediconnect.models';

@Injectable({ providedIn: 'root' })
export class ApiClient {
  private readonly http = inject(HttpClient);
  resource<T>(path: string): ApiResource<T> { return new ApiResource<T>(this.http, path); }
}
export class ApiResource<T> {
  constructor(private readonly http: HttpClient, private readonly path: string) {}
  list(query: Query = {}): Observable<Page<T>> {
    let params = new HttpParams();
    Object.entries(query).forEach(([key, value]) => { if (value !== undefined) params = params.set(key, String(value)); });
    return this.handle(this.http.get<Page<T> | T[]>(this.path, { params })).pipe(map(result => {
      if (!Array.isArray(result)) return result;
      const size = Math.max(1, Number(query.size) || result.length || 1);
      const page = Math.max(0, Number(query.page) || 0);
      return { content: result.slice(page * size, (page + 1) * size), totalElements: result.length,
        totalPages: Math.ceil(result.length / size), number: page, size };
    }));
  }
  get(id: EntityId): Observable<T> { return this.handle(this.http.get<T>(this.path + '/' + encodeURIComponent(id))); }
  getList<R>(suffix: string): Observable<R[]> { return this.handle(this.http.get<R[]>(this.path + suffix)); }
  create(value: Omit<T, 'id'>): Observable<T> { return this.handle(this.http.post<T>(this.path, value)); }
  update(id: EntityId, value: Partial<Omit<T, 'id'>>): Observable<T> {
    return this.handle(this.http.put<T>(this.path + '/' + encodeURIComponent(id), value));
  }
  remove(id: EntityId): Observable<void> { return this.handle(this.http.delete<void>(this.path + '/' + encodeURIComponent(id))); }
  postAction<R>(suffix: string, body: unknown = {}): Observable<R> {
    return this.handle(this.http.post<R>(this.path + suffix, body));
  }
  patchAction<R>(suffix: string, body: unknown = {}): Observable<R> {
    return this.handle(this.http.patch<R>(this.path + suffix, body));
  }
  private handle<R>(request: Observable<R>): Observable<R> {
    return request.pipe(catchError((error: HttpErrorResponse) => {
      const body = error.error as { detail?: unknown; message?: unknown; title?: unknown } | null;
      const detail = typeof body?.detail === 'string' ? body.detail
        : typeof body?.message === 'string' ? body.message
          : typeof body?.title === 'string' ? body.title : '';
      return throwError(() => new Error(error.status === 0
        ? 'Service MS3 indisponible. Démarrez le backend et vérifiez le port 8083.'
        : detail || 'La requête MS3 a échoué (' + error.status + ').'));
    }));
  }
}
