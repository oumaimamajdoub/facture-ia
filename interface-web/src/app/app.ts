import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, catchError, exhaustMap, interval } from 'rxjs';

import { FactureDetail } from './facture-detail/facture-detail';
import { FacturesService } from './factures.service';
import { FactureControlee } from './modeles';
import { QuestionIa } from './question-ia/question-ia';

/** Une facture peut arriver à tout moment par Kafka : on relit la liste régulièrement. */
const ACTUALISATION_MS = 5000;

@Component({
  selector: 'app-root',
  imports: [CurrencyPipe, FactureDetail, QuestionIa],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly service = inject(FacturesService);

  protected readonly factures = signal<FactureControlee[]>([]);
  protected readonly etat = signal<'chargement' | 'pret' | 'erreur'>('chargement');
  protected readonly numeroChoisi = signal<string | null>(null);
  protected readonly choisie = computed(() =>
    this.factures().find((f) => f.facture.numero === this.numeroChoisi()),
  );

  constructor() {
    this.charger();

    interval(ACTUALISATION_MS)
      .pipe(
        // exhaustMap : pas de nouvelle demande tant que la précédente n'est pas finie.
        // Une erreur passagère ne vide pas l'écran, on réessaie au tour suivant.
        exhaustMap(() => this.service.lister().pipe(catchError(() => EMPTY))),
        takeUntilDestroyed(),
      )
      .subscribe((factures) => this.afficher(factures));
  }

  protected charger(): void {
    this.etat.set('chargement');
    this.service.lister().subscribe({
      next: (factures) => this.afficher(factures),
      error: () => this.etat.set('erreur'),
    });
  }

  private afficher(factures: FactureControlee[]): void {
    this.factures.set(factures);
    if (!this.choisie()) {
      // On ouvre d'abord une facture à corriger : c'est la plus utile à regarder.
      const premiere = factures.find((f) => !f.controle.conforme) ?? factures[0];
      this.numeroChoisi.set(premiere?.facture.numero ?? null);
    }
    this.etat.set('pret');
  }
}
