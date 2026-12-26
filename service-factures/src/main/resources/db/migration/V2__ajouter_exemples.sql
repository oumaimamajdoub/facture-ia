-- Les entreprises et les numéros SIREN sont fictifs.

insert into facture (numero, date_emission, vendeur, siren_vendeur, client, siren_client,
                     adresse_client, categorie_operation, total_ht, total_tva, total_ttc)
values
    -- Facture correcte : 2 x 500 = 1000 HT, TVA 20 % = 200
    ('F-2026-001', '2026-12-01', 'Exemple Services SARL', '123456782', 'Client Fictif SAS', '987654324',
     '1 rue de l''Exemple, 75000 Paris', 'PS', 1000.00, 200.00, 1200.00),
    -- SIREN du client absent, TVA et total TTC faux
    ('F-2026-002', '2026-12-01', 'Exemple Services SARL', '123456782', 'Client Fictif SAS', null,
     '1 rue de l''Exemple, 75000 Paris', 'PS', 1000.00, 180.00, 1180.00),
    -- SIREN du client invalide, catégorie absente, TVA et total TTC faux (deux taux de TVA)
    ('F-2026-003', '2026-12-01', 'Exemple Services SARL', '123456782', 'Client Fictif SAS', '111222333',
     '1 rue de l''Exemple, 75000 Paris', null, 250.00, 31.00, 281.00);

insert into ligne_facture (facture_id, rang, designation, quantite, prix_unitaire_ht, taux_tva)
select f.id, l.rang, l.designation, l.quantite, l.prix, l.taux
from (values
    ('F-2026-001', 0, 'Développement web (jour)', 2, 500.00, 20),
    ('F-2026-002', 0, 'Audit informatique (jour)', 2, 500.00, 20),
    ('F-2026-003', 0, 'Clavier', 4, 30.00, 20),
    ('F-2026-003', 1, 'Livre technique', 5, 26.00, 5.5)
) as l (numero, rang, designation, quantite, prix, taux)
join facture f on f.numero = l.numero;
