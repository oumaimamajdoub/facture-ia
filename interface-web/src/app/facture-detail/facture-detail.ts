import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';

import { Facture, ResultatControle } from '../modeles';

const CATEGORIES: Record<string, string> = {
  LB: 'Livraison de biens',
  PS: 'Prestation de services',
  LBPS: 'Biens et services',
};

@Component({
  selector: 'app-facture-detail',
  imports: [CurrencyPipe, DatePipe, DecimalPipe],
  templateUrl: './facture-detail.html',
  styleUrl: './facture-detail.css',
})
export class FactureDetail {
  readonly facture = input.required<Facture>();
  readonly controle = input.required<ResultatControle>();

  protected readonly categorie = computed(() => {
    const code = this.facture().categorieOperation;
    return code ? (CATEGORIES[code] ?? code) : null;
  });

  /** Les totaux lus sur la facture, avec la valeur attendue quand le service Java la trouve fausse. */
  protected readonly totaux = computed(() => {
    const f = this.facture();
    return [
      { nom: 'Total HT', lu: f.totalHt, attendu: this.attendu('TOTAL_HT') },
      { nom: 'TVA', lu: f.totalTva, attendu: this.attendu('TOTAL_TVA') },
      { nom: 'Total TTC', lu: f.totalTtc, attendu: this.attendu('TOTAL_TTC') },
    ];
  });

  private attendu(code: string): string | null {
    const anomalie = this.controle().anomalies.find((a) => a.code.startsWith(code));
    return anomalie?.valeurAttendue ?? null;
  }
}
