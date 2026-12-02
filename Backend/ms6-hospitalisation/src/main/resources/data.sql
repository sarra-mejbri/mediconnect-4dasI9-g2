INSERT INTO chambre (id, numero, service, type) VALUES
(1, '101', 'Cardiologie', 'SIMPLE'),
(2, '102', 'Cardiologie', 'SIMPLE'),
(3, '103', 'Cardiologie', 'SOINS_INTENSIFS'),
(4, '201', 'Pneumologie', 'SIMPLE'),
(5, '202', 'Pneumologie', 'SIMPLE'),
(6, '301', 'Reanimation', 'SOINS_INTENSIFS')
ON CONFLICT DO NOTHING;

INSERT INTO admission (id, patient_id, medecin_id, date_admission, motif, type, statut) VALUES
(1, 'P001', 'M001', '2026-11-28 08:30:00', 'Douleur thoracique', 'URGENCE', 'EN_COURS'),
(2, 'P002', 'M002', '2026-11-25 10:00:00', 'Pneumonie', 'PROGRAMMEE', 'EN_COURS'),
(3, 'P003', 'M001', '2026-11-20 14:00:00', 'Bilan cardiaque', 'PROGRAMMEE', 'TERMINE'),
(4, 'P004', 'M003', '2026-12-01 07:45:00', 'Insuffisance respiratoire', 'URGENCE', 'EN_COURS')
ON CONFLICT DO NOTHING;

INSERT INTO sejour (id, date_debut, date_fin, statut, admission_id, chambre_id) VALUES
(1, '2026-11-28 09:00:00', NULL, 'EN_COURS', 1, 1),
(2, '2026-11-25 10:30:00', NULL, 'EN_COURS', 2, 4),
(3, '2026-11-20 14:30:00', '2026-11-23 11:00:00', 'TERMINE', 3, 2)
ON CONFLICT DO NOTHING;

INSERT INTO sortie (id, date_sortie, observation, type, admission_id) VALUES
(1, '2026-11-23 11:00:00', 'Bilan normal, suivi en consultation', 'DOMICILE', 3)
ON CONFLICT DO NOTHING;

SELECT setval(pg_get_serial_sequence('chambre', 'id'), (SELECT MAX(id) FROM chambre));
SELECT setval(pg_get_serial_sequence('admission', 'id'), (SELECT MAX(id) FROM admission));
SELECT setval(pg_get_serial_sequence('sejour', 'id'), (SELECT MAX(id) FROM sejour));
SELECT setval(pg_get_serial_sequence('sortie', 'id'), (SELECT MAX(id) FROM sortie));
