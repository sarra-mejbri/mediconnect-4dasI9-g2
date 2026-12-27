-- Données de test MS4 (INSERT IGNORE : pas de doublons au redémarrage)
-- Dates relatives à aujourd'hui (CURRENT_DATE) : la démo reste vivante quel que soit le jour.
-- Le patient P001 a deux traitements : un patient peut avoir plusieurs traitements.
-- medicament_id = id d'un medicament existant dans MS1 (1 Paracetamol, 2 Amoxicilline, 3 Ibuprofene, 4 Omeprazole...)
-- Les prises passées encore PREVUE seront passées en OUBLIEE par le PriseScheduler.

INSERT IGNORE INTO traitement (id, patient_id, medecin_id, date_debut, date_fin, statut) VALUES
(1, 'P001', 'M001', DATE_SUB(CURRENT_DATE, INTERVAL 55 DAY), DATE_SUB(CURRENT_DATE, INTERVAL 46 DAY), 'TERMINE'),
(2, 'P001', 'M002', DATE_SUB(CURRENT_DATE, INTERVAL 10 DAY), DATE_ADD(CURRENT_DATE, INTERVAL 20 DAY), 'EN_COURS'),
(3, 'P002', 'M001', DATE_SUB(CURRENT_DATE, INTERVAL 3 DAY), DATE_ADD(CURRENT_DATE, INTERVAL 4 DAY), 'EN_COURS'),
(4, 'P003', 'M003', DATE_SUB(CURRENT_DATE, INTERVAL 80 DAY), DATE_SUB(CURRENT_DATE, INTERVAL 76 DAY), 'ANNULE');

INSERT IGNORE INTO prescription (id, medicament_id, posologie, frequence_par_jour, heures_prise, traitement_id) VALUES
(1, 1, '1 comprimé de 1000 mg', 3, '08:00,14:00,20:00', 1),
(2, 4, '1 gélule avant le petit-déjeuner', 1, '08:00', 2),
(3, 3, '2 comprimés pendant le repas', 2, '09:00,21:00', 2),
(4, 1, '1 comprimé de 1 g', 2, '08:00,20:00', 3),
(5, 2, '1 gélule de 500 mg', 3, '08:00,13:00,19:00', 4);

-- Historique (confirmées / oubliées) + prises à venir d'aujourd'hui et demain
INSERT IGNORE INTO prise (id, date_prevue, date_prise, statut, prescription_id) VALUES
(1,  TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 3 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 3 DAY), '08:05:00'), 'CONFIRMEE', 2),
(2,  TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 2 DAY), '08:00:00'), NULL, 'OUBLIEE', 2),
(3,  TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 1 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 1 DAY), '08:12:00'), 'CONFIRMEE', 2),
(4,  TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 2 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 2 DAY), '09:10:00'), 'CONFIRMEE', 3),
(5,  TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 2 DAY), '21:00:00'), NULL, 'OUBLIEE', 3),
(6,  TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 1 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 1 DAY), '09:02:00'), 'CONFIRMEE', 3),
(7,  TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 1 DAY), '21:00:00'), TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 1 DAY), '21:20:00'), 'CONFIRMEE', 3),
(8,  TIMESTAMP(CURRENT_DATE, '08:00:00'), NULL, 'PREVUE', 2),
(9,  TIMESTAMP(CURRENT_DATE, '09:00:00'), NULL, 'PREVUE', 3),
(10, TIMESTAMP(CURRENT_DATE, '21:00:00'), NULL, 'PREVUE', 3),
(11, TIMESTAMP(DATE_ADD(CURRENT_DATE, INTERVAL 1 DAY), '08:00:00'), NULL, 'PREVUE', 2),
(12, TIMESTAMP(DATE_ADD(CURRENT_DATE, INTERVAL 1 DAY), '09:00:00'), NULL, 'PREVUE', 3),
(13, TIMESTAMP(DATE_ADD(CURRENT_DATE, INTERVAL 1 DAY), '21:00:00'), NULL, 'PREVUE', 3),
(14, TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 1 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 1 DAY), '08:30:00'), 'CONFIRMEE', 4),
(15, TIMESTAMP(CURRENT_DATE, '20:00:00'), NULL, 'PREVUE', 4),
(16, TIMESTAMP(DATE_ADD(CURRENT_DATE, INTERVAL 1 DAY), '08:00:00'), NULL, 'PREVUE', 4);

INSERT IGNORE INTO rappel (id, patient_id, type, date_envoi, message, envoye, prise_id) VALUES
(1, 'P001', 'RESULTAT', TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 2 DAY), '16:00:00'), 'Votre résultat d''analyse est disponible : le résultat est normal.', true, NULL),
(2, 'P002', 'RENDEZ_VOUS', TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL 1 DAY), '18:00:00'), 'Votre rendez-vous de demain à 10:00 est confirmé. Pensez à apporter votre traitement en cours.', true, NULL);
