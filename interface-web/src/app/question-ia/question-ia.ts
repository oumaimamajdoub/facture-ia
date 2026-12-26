import { JsonPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subscription } from 'rxjs';

import { FacturesService } from '../factures.service';
import { ReponseIa } from '../modeles';

@Component({
  selector: 'app-question-ia',
  imports: [FormsModule, JsonPipe],
  templateUrl: './question-ia.html',
  styleUrl: './question-ia.css',
})
export class QuestionIa {
  readonly numero = input.required<string>();

  private readonly service = inject(FacturesService);

  protected readonly question = signal('');
  protected readonly enCours = signal(false);
  protected readonly reponse = signal<ReponseIa | null>(null);
  protected readonly erreur = signal<string | null>(null);

  constructor() {
    // Quand on change de facture, on repart de zéro et on abandonne la question en cours :
    // la réponse d'une ancienne facture ne doit pas s'afficher sous une autre.
    effect((onCleanup) => {
      this.question.set(`Vérifie la facture ${this.numero()} et explique ses erreurs`);
      this.enCours.set(false);
      this.reponse.set(null);
      this.erreur.set(null);
      onCleanup(() => this.requete?.unsubscribe());
    });
  }

  private requete?: Subscription;

  protected envoyer(): void {
    const question = this.question().trim();
    if (!question || this.enCours()) {
      return;
    }
    this.enCours.set(true);
    this.reponse.set(null);
    this.erreur.set(null);

    this.requete = this.service.demander(question).subscribe({
      next: (reponse) => {
        this.reponse.set(reponse);
        this.enCours.set(false);
      },
      error: (e: HttpErrorResponse) => {
        this.erreur.set(
          e.error?.erreur ??
            "L'agent IA ne répond pas. Au premier lancement, il attend la fin du téléchargement du modèle.",
        );
        this.enCours.set(false);
      },
    });
  }
}
