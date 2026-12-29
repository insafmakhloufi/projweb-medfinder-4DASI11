-- Données de démo de pharmacy-service, insérées seulement si la table est vide.
-- Mêmes identifiants que dans stock-service ; propriétaires = utilisateurs du realm Keycloak.
INSERT INTO pharmacies (id, name, address, city, phone, latitude, longitude, on_duty, pharmacist_username, active)
SELECT v.id, v.name, v.address, v.city, v.phone, v.latitude, v.longitude, v.on_duty, v.pharmacist_username, v.active
FROM (
  SELECT 1 AS id, 'Pharmacie Centrale' AS name, 'Avenue Habib Bourguiba' AS address, 'Tunis' AS city,
         '71000001' AS phone, 36.8008 AS latitude, 10.1815 AS longitude, TRUE AS on_duty,
         'pharmacien1' AS pharmacist_username, TRUE AS active
  UNION ALL
  SELECT 2, 'Pharmacie du Lac', 'Rue du Lac Victoria', 'Tunis', '71000002', 36.8380, 10.2410, FALSE, 'pharmacien2', TRUE
  UNION ALL
  SELECT 3, 'Pharmacie Ennasr', 'Avenue Hédi Nouira', 'Ariana', '71000003', 36.8570, 10.1650, FALSE, 'pharmacien2', FALSE
) AS v
WHERE NOT EXISTS (SELECT 1 FROM pharmacies);
