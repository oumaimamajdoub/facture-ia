import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { vi } from 'vitest';

import { App } from './app';
import { Facture, ResultatControle } from './modeles';

const facture = (numero: string, totalTva: number): Facture => ({
  numero,
  dateEmission: '2026-12-01',
  vendeur: 'Exemple Services SARL',
  sirenVendeur: '123456782',
  client: 'Client Fictif SAS',
  sirenClient: '987654324',
  adresseClient: "1 rue de l'Exemple, 75000 Paris",
  categorieOperation: 'PS',
  lignes: [{ designation: 'Audit', quantite: 2, prixUnitaireHt: 500, tauxTva: 20 }],
  totalHt: 1000,
  totalTva,
  totalTtc: 1200,
});

const CONFORME: ResultatControle = { numero: 'F-1', conforme: true, anomalies: [] };
const TVA_FAUSSE: ResultatControle = {
  numero: 'F-2',
  conforme: false,
  anomalies: [{ code: 'TOTAL_TVA_FAUX', message: 'La TVA est fausse.', valeurAttendue: '200.00' }],
};

describe('Facture IA', () => {
  let fixture: ComponentFixture<App>;
  let http: HttpTestingController;
  let page: HTMLElement;

  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
    TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(App);
    page = fixture.nativeElement;
  });

  afterEach(() => {
    http.verify();
    vi.useRealTimers();
  });

  async function chargerLesFactures() {
    http.expectOne('/api/factures').flush([facture('F-1', 200), facture('F-2', 180)]);
    http.expectOne('/api/factures/F-1/controle').flush(CONFORME);
    http.expectOne('/api/factures/F-2/controle').flush(TVA_FAUSSE);
    await fixture.whenStable();
  }

  async function envoyerLaQuestion() {
    page.querySelector<HTMLButtonElement>('form button')!.click();
    await fixture.whenStable();
    return http.expectOne('/api/question');
  }

  it('affiche le statut de chaque facture', async () => {
    await chargerLesFactures();
    const statuts = [...page.querySelectorAll('nav .statut')].map((s) => s.textContent?.trim());
    expect(statuts).toEqual(['Conforme', '1 erreur']);
  });

  it('ouvre la facture à corriger et montre le montant attendu', async () => {
    await chargerLesFactures();
    expect(page.querySelector('article h2')?.textContent).toContain('F-2');
    expect(page.querySelector('tfoot s')?.textContent).toContain('180');
    expect(page.querySelector('tfoot strong')?.textContent).toContain('200');
    expect(page.querySelector('article li')?.textContent).toBe('La TVA est fausse.');
  });

  it("affiche un message si le service Java est arrêté", async () => {
    http.expectOne('/api/factures').flush(null, { status: 502, statusText: 'Bad Gateway' });
    await fixture.whenStable();
    expect(page.querySelector('[role=alert]')?.textContent).toContain('ne répond pas');
  });

  it("envoie la question et affiche la réponse de l'agent", async () => {
    await chargerLesFactures();
    const requete = await envoyerLaQuestion();
    expect(requete.request.body.question).toContain('F-2');
    requete.flush({ reponse: 'La TVA doit être de 200 €.', outils: [] });
    await fixture.whenStable();
    expect(page.querySelector('.reponse')?.textContent).toBe('La TVA doit être de 200 €.');
  });

  it("affiche l'erreur envoyée par l'agent", async () => {
    await chargerLesFactures();
    const requete = await envoyerLaQuestion();
    requete.flush({ erreur: "L'IA ne répond pas." }, { status: 503, statusText: 'Indisponible' });
    await fixture.whenStable();
    expect(page.querySelector('app-question-ia .erreur')?.textContent).toBe("L'IA ne répond pas.");
  });

  it('abandonne la question quand on change de facture', async () => {
    await chargerLesFactures();
    const requete = await envoyerLaQuestion();
    page.querySelector<HTMLButtonElement>('nav button')!.click();
    await fixture.whenStable();
    expect(requete.cancelled).toBe(true);
    expect(page.querySelector('.reponse')).toBeNull();
    expect(page.querySelector<HTMLButtonElement>('form button')!.disabled).toBe(false);
  });

  it('affiche une facture arrivée par Kafka sans changer la facture ouverte', async () => {
    await chargerLesFactures();
    page.querySelector<HTMLButtonElement>('nav button')!.click();

    vi.advanceTimersByTime(5000);
    http.expectOne('/api/factures').flush([facture('F-1', 200), facture('F-3', 200)]);
    http.expectOne('/api/factures/F-1/controle').flush(CONFORME);
    http.expectOne('/api/factures/F-3/controle').flush({ ...CONFORME, numero: 'F-3' });
    await fixture.whenStable();

    const numeros = [...page.querySelectorAll('nav .numero')].map((n) => n.textContent);
    expect(numeros).toEqual(['F-1', 'F-3']);
    expect(page.querySelector('article h2')?.textContent).toContain('F-1');
  });

  it("garde les factures à l'écran si une actualisation échoue", async () => {
    await chargerLesFactures();
    vi.advanceTimersByTime(5000);
    http.expectOne('/api/factures').flush(null, { status: 502, statusText: 'Bad Gateway' });
    await fixture.whenStable();
    expect(page.querySelectorAll('nav button').length).toBe(2);

    // L'actualisation continue après l'erreur.
    vi.advanceTimersByTime(5000);
    await chargerLesFactures();
  });
});
