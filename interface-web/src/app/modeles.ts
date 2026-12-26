/** Les mêmes objets que ceux envoyés par le service Java et par l'agent IA. */

export interface Ligne {
  designation: string;
  quantite: number;
  prixUnitaireHt: number;
  tauxTva: number;
}

/** Une facture reçue peut être incomplète : tout sauf le numéro peut manquer. */
export interface Facture {
  numero: string;
  dateEmission: string | null;
  vendeur: string | null;
  sirenVendeur: string | null;
  client: string | null;
  sirenClient: string | null;
  adresseClient: string | null;
  categorieOperation: string | null;
  lignes: Ligne[] | null;
  totalHt: number | null;
  totalTva: number | null;
  totalTtc: number | null;
}

export interface Anomalie {
  code: string;
  message: string;
  valeurAttendue: string | null;
}

export interface ResultatControle {
  numero: string;
  conforme: boolean;
  anomalies: Anomalie[];
}

export interface FactureControlee {
  facture: Facture;
  controle: ResultatControle;
}

export interface ReponseIa {
  reponse: string;
  outils: { outil: string; arguments: unknown; resultat: unknown }[];
}
