-- Jeu de données de démonstration, inséré seulement si la table est vide
-- pharmacy_id -> MS1, medicine_id -> MS2 (références par identifiant)
INSERT INTO stocks (pharmacy_id, medicine_id, medicine_name, quantity, price, alert_threshold, created_at, updated_at)
SELECT v.pharmacy_id, v.medicine_id, v.medicine_name, v.quantity, v.price, v.alert_threshold, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM (VALUES
  (1, 1, 'Doliprane 1000 mg', 40, 2.350, 10),
  (1, 2, 'Augmentin 1 g',      5, 4.800, 10),
  (1, 3, 'Ventoline 100 µg',   0, 12.500, 5),
  (2, 1, 'Doliprane 1000 mg', 15, 2.200, 10),
  (2, 3, 'Ventoline 100 µg',   8, 12.900, 5),
  (3, 1, 'Doliprane 1000 mg',  0, 2.400, 10)
) AS v (pharmacy_id, medicine_id, medicine_name, quantity, price, alert_threshold)
WHERE NOT EXISTS (SELECT 1 FROM stocks);

-- Mouvement INITIAL des lignes sans historique
INSERT INTO stock_movements (stock_id, movement_type, quantity, created_at)
SELECT s.id, 'INITIAL', s.quantity, CURRENT_TIMESTAMP
FROM stocks s
WHERE NOT EXISTS (SELECT 1 FROM stock_movements m WHERE m.stock_id = s.id);
