import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Basis, ChangeSet, Preview, Saved } from './model';

/** The backend, through the frontend under /api (contracts/policy-api.openapi.yaml). */
@Injectable({ providedIn: 'root' })
export class PolicyApi {
  private readonly http = inject(HttpClient);

  getBasis(): Observable<Basis> {
    return this.http.get<Basis>('/api/v1/basis');
  }

  getYaml(): Observable<string> {
    return this.http.get('/api/v1/basis/yaml', { responseType: 'text' });
  }

  preview(changes: ChangeSet): Observable<Preview> {
    return this.http.post<Preview>('/api/v1/preview', changes);
  }

  save(changes: ChangeSet): Observable<Saved> {
    return this.http.post<Saved>('/api/v1/changes', changes);
  }
}
