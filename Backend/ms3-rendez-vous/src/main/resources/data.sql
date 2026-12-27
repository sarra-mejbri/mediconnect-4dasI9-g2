-- Identifiant applicatif du medecin de demonstration.
INSERT IGNORE INTO medecins (user_id, nom, specialite, ville, version)
VALUES ('medecin-demo', 'Dr Sami Ben Ali', 'Cardiologie', 'Tunis', 0);

INSERT IGNORE INTO creneaux (id, debut, fin, disponible, medecin_id, version)
SELECT 900001,
       TIMESTAMP(DATE_ADD(CURRENT_DATE, INTERVAL 7 DAY), '09:00:00'),
       TIMESTAMP(DATE_ADD(CURRENT_DATE, INTERVAL 7 DAY), '09:30:00'),
       TRUE, medecin.id, 0
FROM medecins medecin
WHERE medecin.user_id = 'medecin-demo';

INSERT IGNORE INTO creneaux (id, debut, fin, disponible, medecin_id, version)
SELECT 900002,
       TIMESTAMP(DATE_ADD(CURRENT_DATE, INTERVAL 7 DAY), '10:00:00'),
       TIMESTAMP(DATE_ADD(CURRENT_DATE, INTERVAL 7 DAY), '10:30:00'),
       TRUE, medecin.id, 0
FROM medecins medecin
WHERE medecin.user_id = 'medecin-demo';

-- Créneau stable pour tester POST /api/appointments dans Swagger.
INSERT IGNORE INTO creneaux (id, debut, fin, disponible, medecin_id, version)
SELECT 900003, '2030-01-01 09:00:00', '2030-01-01 09:30:00', TRUE, medecin.id, 0
FROM medecins medecin
WHERE medecin.user_id = 'medecin-demo';
