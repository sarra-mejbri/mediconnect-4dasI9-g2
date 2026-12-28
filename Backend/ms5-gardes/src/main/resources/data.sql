INSERT INTO zones (id, nom, ville, latitude, longitude) VALUES
(1, 'Centre-ville', 'Tunis', 36.8008, 10.1800),
(2, 'Les Berges du Lac', 'Tunis', 36.8400, 10.2500),
(3, 'Centre-ville', 'Sousse', 35.8256, 10.6360)
ON CONFLICT DO NOTHING;

INSERT INTO services_urgence (id, nom, type, adresse, latitude, longitude, telephone, ouvert24h, zone_id) VALUES
(1, 'Hopital Charles Nicolle', 'HOPITAL', 'Boulevard du 9 Avril, Tunis', 36.7989, 10.1647, '71 578 000', true, 1),
(2, 'Clinique Les Berges du Lac', 'CLINIQUE', 'Rue du Lac Biwa, Tunis', 36.8410, 10.2505, '71 960 000', true, 2),
(3, 'Protection Civile de Sousse', 'PROTECTION_CIVILE', 'Avenue Habib Bourguiba, Sousse', 35.8270, 10.6380, '73 225 000', true, 3)
ON CONFLICT DO NOTHING;

INSERT INTO gardes (id, pharmacie_id, date, heure_debut, heure_fin, zone_id) VALUES
(1, 1, '2026-12-05', '08:00:00', '20:00:00', 1),
(2, 2, '2026-12-05', '20:00:00', '08:00:00', 2),
(3, 4, '2026-12-06', '08:00:00', '20:00:00', 3)
ON CONFLICT DO NOTHING;

-- Corriger uniquement les anciennes lignes de démonstration strictement identiques.
UPDATE gardes SET pharmacie_id = 1
WHERE (id, pharmacie_id, date, heure_debut, heure_fin, zone_id) =
      (1, 101, DATE '2026-12-05', TIME '08:00', TIME '20:00', 1);
UPDATE gardes SET pharmacie_id = 2
WHERE (id, pharmacie_id, date, heure_debut, heure_fin, zone_id) =
      (2, 102, DATE '2026-12-05', TIME '20:00', TIME '08:00', 2);
UPDATE gardes SET pharmacie_id = 4
WHERE (id, pharmacie_id, date, heure_debut, heure_fin, zone_id) =
      (3, 201, DATE '2026-12-06', TIME '08:00', TIME '20:00', 3);

SELECT setval(pg_get_serial_sequence('zones', 'id'), (SELECT MAX(id) FROM zones));
SELECT setval(pg_get_serial_sequence('services_urgence', 'id'), (SELECT MAX(id) FROM services_urgence));
SELECT setval(pg_get_serial_sequence('gardes', 'id'), (SELECT MAX(id) FROM gardes));
