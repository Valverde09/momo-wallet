-- Données de démonstration de paramétrage : barème de frais et plafonds journaliers.
-- À exécuter APRES schema.sql et AVANT le premier démarrage de l'application (ou ne pas l'exécuter :
-- l'application insère les mêmes valeurs si les tables sont vides).
-- Les utilisateurs et leurs soldes de départ sont créés par l'application au premier démarrage
-- (DataInitializer) : admin 060000001, agent 077000001, clients 066000001 et 066000002.
USE momo_wallet;

INSERT INTO bareme_frais (type_transaction, montant_min, montant_max, frais) VALUES
('DEPOT',      0,      10000000,    0),
('RETRAIT',    0,      5000,      100),
('RETRAIT',    5001,   25000,     300),
('RETRAIT',    25001,  100000,    700),
('RETRAIT',    100001, 10000000, 1500),
('TRANSFERT',  0,      5000,       50),
('TRANSFERT',  5001,   25000,     150),
('TRANSFERT',  25001,  100000,    400),
('TRANSFERT',  100001, 10000000,  900);

INSERT INTO plafonds (type_compte, type_transaction, montant_journalier) VALUES
('CLIENT', 'DEPOT',      1000000),
('CLIENT', 'RETRAIT',     300000),
('CLIENT', 'TRANSFERT',   500000),
('AGENT',  'DEPOT',      3000000),
('AGENT',  'RETRAIT',    3000000);
