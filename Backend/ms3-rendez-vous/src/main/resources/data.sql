-- Remplacer demo-doctor-sub par le claim sub ou userId du compte Keycloak médecin de démonstration.
INSERT IGNORE INTO medecins (user_id, nom, specialite, ville, version)
VALUES ('demo-doctor-sub', 'Dr Sami Ben Ali', 'Cardiologie', 'Tunis', 0);

INSERT IGNORE INTO creneaux (id, debut, fin, disponible, medecin_id, version)
SELECT 900001,
       TIMESTAMP(DATE_ADD(CURRENT_DATE, INTERVAL 7 DAY), '09:00:00'),
       TIMESTAMP(DATE_ADD(CURRENT_DATE, INTERVAL 7 DAY), '09:30:00'),
       TRUE, medecin.id, 0
FROM medecins medecin
WHERE medecin.user_id = 'demo-doctor-sub';

INSERT IGNORE INTO creneaux (id, debut, fin, disponible, medecin_id, version)
SELECT 900002,
       TIMESTAMP(DATE_ADD(CURRENT_DATE, INTERVAL 7 DAY), '10:00:00'),
       TIMESTAMP(DATE_ADD(CURRENT_DATE, INTERVAL 7 DAY), '10:30:00'),
       TRUE, medecin.id, 0
FROM medecins medecin
WHERE medecin.user_id = 'demo-doctor-sub';
