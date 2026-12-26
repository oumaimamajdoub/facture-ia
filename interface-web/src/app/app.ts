import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';

import { FactureDetail } from './facture-detail/facture-detail';
import { FacturesService } from './factures.service';
import { FactureControlee } from './modeles';
import { QuestionIa } from './question-ia/question-ia';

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
  }

  protected charger(): void {
    this.etat.set('chargement');
    this.service.lister().subscribe({
      next: (factures) => {
        this.factures.set(factures);
        // On ouvre d'abord une facture à corriger : c'est la plus utile à regarder.
        const premiere = factures.find((f) => !f.controle.conforme) ?? factures[0];
        this.numeroChoisi.set(premiere?.facture.numero ?? null);
        this.etat.set('pret');
      },
      error: () => this.etat.set('erreur'),
    });
  }
}
