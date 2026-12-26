import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, forkJoin, map, of, switchMap } from 'rxjs';

import { Facture, FactureControlee, ReponseIa, ResultatControle } from './modeles';

@Injectable({ providedIn: 'root' })
export class FacturesService {
  private readonly http = inject(HttpClient);

  /** Lit toutes les factures, puis demande le contrôle de chacune au service Java. */
  lister(): Observable<FactureControlee[]> {
    return this.http.get<Facture[]>('/api/factures').pipe(
      switchMap((factures) =>
        factures.length ? forkJoin(factures.map((f) => this.controler(f))) : of([]),
      ),
    );
  }

  demander(question: string): Observable<ReponseIa> {
    return this.http.post<ReponseIa>('/api/question', { question });
  }

  private controler(facture: Facture): Observable<FactureControlee> {
    const numero = encodeURIComponent(facture.numero);
    return this.http
      .get<ResultatControle>(`/api/factures/${numero}/controle`)
      .pipe(map((controle) => ({ facture, controle })));
  }
}
