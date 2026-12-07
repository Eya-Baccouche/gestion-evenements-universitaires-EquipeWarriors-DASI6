-- ============================================================
-- Microservice Planning des Salles - Donnees de test
-- Script REJOUABLE : peut etre execute a chaque demarrage sans erreur ni doublon
--   - batiment / salle / table_salle : ON CONFLICT DO NOTHING (cles uniques du schema)
--   - reservation_salle : dates relatives a CURRENT_DATE + NOT EXISTS sur le titre
-- ============================================================

-- ------------------------------------------------------------
-- 3 batiments
-- ------------------------------------------------------------
INSERT INTO batiment (nom, adresse, nb_etages) VALUES
    ('Bâtiment A - Sciences',    'Campus Principal, Rue des Sciences',      4),
    ('Bâtiment B - Technologie', 'Campus Principal, Avenue de la Tech',     3),
    ('Bâtiment C - Lettres',     'Campus Nord, Boulevard des Lettres',      2)
ON CONFLICT (nom) DO NOTHING;

-- ------------------------------------------------------------
-- 10 salles
-- ------------------------------------------------------------
INSERT INTO salle (nom, type_salle, capacite, etage, batiment_id, equipements, statut, description)
SELECT v.nom, v.type_salle, v.capacite, v.etage, b.id, v.equipements, v.statut, v.description
FROM (VALUES
    ('Amphi A',             'AMPHI',         300, 0, 'Bâtiment A - Sciences',    'Projecteur, sonorisation, Wi-Fi',          'DISPONIBLE',     'Grand amphithéâtre'),
    ('Amphi B',             'AMPHI',         200, 0, 'Bâtiment A - Sciences',    'Projecteur, sonorisation, Wi-Fi',          'DISPONIBLE',     'Amphithéâtre moyen'),
    ('Salle A101',          'SALLE_COURS',    40, 1, 'Bâtiment A - Sciences',    'Tableau, projecteur',                      'DISPONIBLE',     'Salle de cours'),
    ('Salle A102',          'SALLE_COURS',    35, 1, 'Bâtiment A - Sciences',    'Tableau, projecteur',                      'EN_MAINTENANCE', 'Peinture en cours'),
    ('Laboratoire Info 1',  'LABORATOIRE',    30, 1, 'Bâtiment B - Technologie', '30 ordinateurs, projecteur, Wi-Fi',        'DISPONIBLE',     'Laboratoire informatique'),
    ('Laboratoire Info 2',  'LABORATOIRE',    30, 1, 'Bâtiment B - Technologie', '30 ordinateurs, projecteur, Wi-Fi',        'DISPONIBLE',     'Laboratoire informatique'),
    ('Salle TP Réseaux',    'SALLE_TP',       24, 2, 'Bâtiment B - Technologie', 'Switchs, routeurs, ordinateurs',           'DISPONIBLE',     'Travaux pratiques réseaux'),
    ('Salle de réunion B3', 'SALLE_REUNION',  15, 2, 'Bâtiment B - Technologie', 'Écran, visioconférence',                  'DISPONIBLE',     'Réunions et soutenances'),
    ('Salle C01',           'SALLE_COURS',    50, 0, 'Bâtiment C - Lettres',     'Tableau, projecteur',                      'DISPONIBLE',     'Salle de cours'),
    ('Salle de conférence', 'SALLE_REUNION', 120, 1, 'Bâtiment C - Lettres',     'Sonorisation, projecteur, visioconférence', 'FERME',          'Fermée pour rénovation')
) AS v(nom, type_salle, capacite, etage, batiment_nom, equipements, statut, description)
JOIN batiment b ON b.nom = v.batiment_nom
ON CONFLICT (nom, batiment_id) DO NOTHING;

-- ------------------------------------------------------------
-- Tables individuelles dans le laboratoire Info 1
-- ------------------------------------------------------------
INSERT INTO table_salle (numero, capacite, salle_id, statut, description)
SELECT v.numero, v.capacite, s.id, 'DISPONIBLE', v.description
FROM (VALUES
    ('T1', 4, 'Laboratoire Info 1', 'Table près de la fenêtre'),
    ('T2', 4, 'Laboratoire Info 1', 'Table centrale'),
    ('T3', 6, 'Laboratoire Info 1', 'Grande table de projet'),
    ('T4', 6, 'Salle de réunion B3', 'Table de réunion')
) AS v(numero, capacite, salle_nom, description)
JOIN salle s ON s.nom = v.salle_nom
ON CONFLICT (numero, salle_id) DO NOTHING;

-- ------------------------------------------------------------
-- 5 reservations de test (dates relatives : toujours dans le futur proche)
-- ------------------------------------------------------------
INSERT INTO reservation_salle
    (salle_id, titre, description, date_reservation, heure_debut, heure_fin,
     statut, demande_par, role_demandeur, evenement_id, nombre_personnes)
SELECT s.id, v.titre, v.description, CURRENT_DATE + v.jour, v.heure_debut, v.heure_fin,
       v.statut, v.demande_par, v.role_demandeur, v.evenement_id, v.nombre_personnes
FROM (VALUES
    ('Conférence sur l''intelligence artificielle', 'Conférence ouverte à tous les étudiants',
     'Amphi A', 3, TIME '09:00', TIME '11:00', 'CONFIRMEE', 'admin', 'ADMIN', 101::bigint, 250),
    ('Hackathon universitaire', 'Compétition de programmation de 4 heures',
     'Laboratoire Info 1', 5, TIME '14:00', TIME '18:00', 'EN_ATTENTE', 'organisateur1', 'ORGANISATEUR', 102::bigint, 28),
    ('Soutenance de projets de fin d''études', 'Soutenances de la promotion',
     'Salle de réunion B3', 7, TIME '08:30', TIME '12:30', 'CONFIRMEE', 'organisateur1', 'ORGANISATEUR', NULL::bigint, 12),
    ('Atelier réseaux', 'Atelier pratique sur les routeurs',
     'Salle TP Réseaux', 10, TIME '10:00', TIME '12:00', 'REFUSEE', 'organisateur2', 'ORGANISATEUR', NULL::bigint, 20),
    ('Séminaire annulé', 'Séminaire reporté à une date ultérieure',
     'Amphi B', 12, TIME '15:00', TIME '17:00', 'ANNULEE', 'organisateur2', 'ORGANISATEUR', 103::bigint, 150)
) AS v(titre, description, salle_nom, jour, heure_debut, heure_fin, statut, demande_par, role_demandeur, evenement_id, nombre_personnes)
JOIN salle s ON s.nom = v.salle_nom
WHERE NOT EXISTS (SELECT 1 FROM reservation_salle r WHERE r.titre = v.titre)
ON CONFLICT DO NOTHING;

UPDATE reservation_salle
   SET motif_refus = 'Salle déjà prévue pour une maintenance du matériel'
 WHERE titre = 'Atelier réseaux' AND statut = 'REFUSEE' AND motif_refus IS NULL;
