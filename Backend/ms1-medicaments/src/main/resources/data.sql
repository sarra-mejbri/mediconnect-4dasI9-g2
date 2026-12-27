-- Donnees de test MS1 (INSERT IGNORE : pas de doublons au redemarrage)

-- 1. Pharmacies
INSERT IGNORE INTO pharmacie (id, nom, adresse, ville, telephone) VALUES
(1, 'Pharmacie Centrale', '14 Avenue Habib Bourguiba', 'Tunis', '71234567'),
(2, 'Pharmacie El Manar', 'Rue de la Republique, El Manar 2', 'Tunis', '71876543'),
(3, 'Pharmacie de la Liberte', '52 Avenue de la Liberte', 'Ariana', '70112233'),
(4, 'Pharmacie El Kantaoui', 'Zone Touristique El Kantaoui', 'Sousse', '73445566');

-- 2. Medicaments
INSERT IGNORE INTO medicament (id, nom, dosage, forme, sur_ordonnance) VALUES
(1, 'Paracetamol', '1000mg', 'Comprime', false),
(2, 'Amoxicilline', '500mg', 'Gelule', true),
(3, 'Ibuprofene', '400mg', 'Comprime', false),
(4, 'Omeprazole', '20mg', 'Gelule', true),
(5, 'Ventoline', '100ug/dose', 'Aerosol', true),
(6, 'Vitamine C', '1000mg', 'Comprime effervescent', false),
(7, 'Augmentin', '1g', 'Comprime', true),
(8, 'Metformine', '850mg', 'Comprime', true),
(9, 'Loratadine', '10mg', 'Comprime', false),
(10, 'Spasfon', '80mg', 'Comprime', false),
(11, 'Smecta', '3g', 'Sachet', false),
(12, 'Amlodipine', '5mg', 'Gelule', true);

-- 3. Stocks par pharmacie (inclut des stocks sous seuil d'alerte et en rupture)
INSERT IGNORE INTO stock (id, quantite, seuil_alerte, maj_le, pharmacie_id, medicament_id) VALUES
(1, 150, 20, '2026-11-20 09:00:00', 1, 1),
(2, 45, 10, '2026-11-20 09:00:00', 1, 2),
(3, 8, 15, '2026-11-20 09:00:00', 1, 3),
(4, 0, 5, '2026-11-20 09:00:00', 1, 5),
(5, 80, 20, '2026-11-20 09:00:00', 2, 1),
(6, 60, 15, '2026-11-20 09:00:00', 2, 3),
(7, 25, 10, '2026-11-20 09:00:00', 2, 4),
(8, 5, 15, '2026-11-20 09:00:00', 3, 2),
(9, 40, 10, '2026-11-20 09:00:00', 2, 7),
(10, 30, 10, '2026-11-20 09:00:00', 3, 8),
(11, 55, 15, '2026-11-20 09:00:00', 1, 9),
(12, 70, 15, '2026-11-20 09:00:00', 2, 10),
(13, 12, 10, '2026-11-20 09:00:00', 4, 10),
(14, 90, 20, '2026-11-20 09:00:00', 4, 11),
(15, 6, 10, '2026-11-20 09:00:00', 3, 12),
(16, 100, 20, '2026-11-20 09:00:00', 1, 6);

-- 4. Reservations
INSERT IGNORE INTO reservation (id, patient_id, quantite, cree_le, statut, stock_id) VALUES
(1, 'P001', 2, '2026-11-20 10:30:00', 'CONFIRMEE', 1),
(2, 'P002', 1, '2026-11-20 11:15:00', 'EN_ATTENTE', 2),
(3, 'P003', 3, '2026-11-19 16:00:00', 'RETIREE', 5);
