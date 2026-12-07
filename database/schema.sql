-- Thème 12 : portefeuille électronique (simulation de mobile money)
-- Script de création de la base MySQL 8. Facultatif : l'application crée aussi ces tables
-- (spring.jpa.hibernate.ddl-auto=update). Les comptes de test sont créés par l'application
-- au premier démarrage (mots de passe chiffrés avec BCrypt par Spring Security).

CREATE DATABASE IF NOT EXISTS momo_wallet CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE momo_wallet;

CREATE TABLE IF NOT EXISTS utilisateurs (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    nom           VARCHAR(80)  NOT NULL,
    prenom        VARCHAR(80)  NOT NULL,
    telephone     VARCHAR(20)  NOT NULL UNIQUE,
    email         VARCHAR(120),
    mot_de_passe  VARCHAR(255) NOT NULL,
    role          VARCHAR(10)  NOT NULL,
    actif         BIT(1)       NOT NULL DEFAULT 1,
    date_creation DATETIME(6)  NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS comptes (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    numero         VARCHAR(20)   NOT NULL UNIQUE,
    solde          DECIMAL(15,2) NOT NULL DEFAULT 0,
    type           VARCHAR(10)   NOT NULL,
    bloque         BIT(1)        NOT NULL DEFAULT 0,
    utilisateur_id BIGINT        NOT NULL UNIQUE,
    date_creation  DATETIME(6)   NOT NULL,
    CONSTRAINT chk_solde_positif CHECK (solde >= 0),
    CONSTRAINT fk_compte_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateurs(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS agents (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    code_agent      VARCHAR(20)  NOT NULL UNIQUE,
    zone            VARCHAR(100),
    taux_commission DECIMAL(5,2) NOT NULL DEFAULT 40.00,
    utilisateur_id  BIGINT       NOT NULL UNIQUE,
    CONSTRAINT fk_agent_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateurs(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS transactions (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    reference             VARCHAR(40)   NOT NULL UNIQUE,
    cle_idempotence       VARCHAR(64)   NOT NULL UNIQUE,
    type                  VARCHAR(20)   NOT NULL,
    montant               DECIMAL(15,2) NOT NULL,
    frais                 DECIMAL(15,2) NOT NULL DEFAULT 0,
    commission_agent      DECIMAL(15,2) NOT NULL DEFAULT 0,
    compte_source_id      BIGINT        NOT NULL,
    compte_destination_id BIGINT        NOT NULL,
    agent_id              BIGINT,
    date_transaction      DATETIME(6)   NOT NULL,
    INDEX idx_tx_date (date_transaction),
    INDEX idx_tx_source (compte_source_id),
    INDEX idx_tx_dest (compte_destination_id),
    CONSTRAINT fk_tx_source FOREIGN KEY (compte_source_id) REFERENCES comptes(id),
    CONSTRAINT fk_tx_dest FOREIGN KEY (compte_destination_id) REFERENCES comptes(id),
    CONSTRAINT fk_tx_agent FOREIGN KEY (agent_id) REFERENCES agents(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bareme_frais (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    type_transaction VARCHAR(20)   NOT NULL,
    montant_min      DECIMAL(15,2) NOT NULL,
    montant_max      DECIMAL(15,2) NOT NULL,
    frais            DECIMAL(15,2) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS plafonds (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    type_compte        VARCHAR(10)   NOT NULL,
    type_transaction   VARCHAR(20)   NOT NULL,
    montant_journalier DECIMAL(15,2) NOT NULL,
    UNIQUE KEY uk_plafond (type_compte, type_transaction)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS journal_actions (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    auteur      VARCHAR(60) NOT NULL,
    action      VARCHAR(60) NOT NULL,
    details     VARCHAR(500),
    date_action DATETIME(6) NOT NULL
) ENGINE=InnoDB;
