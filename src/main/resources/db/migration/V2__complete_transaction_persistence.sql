-- Upgrade the existing minimal schema; V1 remains byte-for-byte unchanged.
CREATE TABLE contracte (
                           persistence_id bigint PRIMARY KEY,
                           domain_id integer NOT NULL UNIQUE CHECK (domain_id > 0),
                           version bigint,
                           created_at timestamptz NOT NULL,
                           updated_at timestamptz NOT NULL,
                           tip_contract varchar(255) NOT NULL CHECK (tip_contract IN ('VANZARE', 'INCHIRIERE')),
                           pret_negociat numeric(19,2) NOT NULL CHECK (pret_negociat > 0),
                           metoda_plata varchar(255),
                           avans numeric(19,2) NOT NULL DEFAULT 0 CHECK (avans >= 0),
                           avans_platit boolean NOT NULL DEFAULT false,
                           grafic_plati varchar(2000),
                           clauze varchar(2000),
                           data_inceput date,
                           data_sfarsit date,
                           data_semnare date,
                           stare varchar(255) NOT NULL CHECK (stare IN
                                                              ('CIORNA', 'IN_NEGOCIERE', 'CONVENIT', 'SEMNAT', 'ACTIV', 'FINALIZAT', 'REZILIAT')),
                           motiv_reziliere varchar(2000),
                           CHECK (tip_contract <> 'VANZARE' OR avans <= pret_negociat),
                           CHECK (data_sfarsit IS NULL OR data_inceput IS NULL OR data_sfarsit > data_inceput)
);

CREATE TABLE propuneri_pret (
                                persistence_id bigint PRIMARY KEY,
                                domain_id integer NOT NULL CHECK (domain_id > 0),
                                version bigint,
                                created_at timestamptz NOT NULL,
                                updated_at timestamptz NOT NULL,
                                rezultat_id bigint NOT NULL REFERENCES rezultate(persistence_id),
                                suma numeric(19,2) NOT NULL CHECK (suma > 0),
                                parte varchar(255) NOT NULL CHECK (parte IN ('CUMPARATOR', 'PROPRIETAR')),
                                data_propunere date NOT NULL,
                                observatii varchar(2000),
                                stare varchar(255) NOT NULL CHECK (stare IN
                                                                   ('IN_ASTEPTARE', 'ACCEPTATA', 'RESPINSA', 'CONTRAPROPUSA')),
                                UNIQUE (rezultat_id, domain_id)
);

-- Result owns this optional unique association. Existing V1 rows keep a null contract.
ALTER TABLE rezultate ADD COLUMN contract_id bigint UNIQUE REFERENCES contracte(persistence_id);
ALTER TABLE rezultate DROP CONSTRAINT ck_rezultat_minimal;
ALTER TABLE rezultate ADD CONSTRAINT ck_rezultat_stare CHECK (stare IN
                                                              ('INITIAT', 'NEGOCIERE', 'CONVENIT', 'PREGATIRE_CONTRACT', 'SEMNAT', 'FINALIZAT', 'ANULAT'));
ALTER TABLE rezultate ADD CONSTRAINT ck_rezultat_pret CHECK (pret_convenit IS NULL OR pret_convenit > 0);
ALTER TABLE rezultate ADD CONSTRAINT ck_rezultat_comisioane CHECK
    (comision_cumparator >= 0 AND comision_vanzator >= 0);
CREATE INDEX idx_rezultat_stare ON rezultate(stare);
CREATE INDEX idx_rezultat_agent ON rezultate(agent_responsabil_id);
CREATE INDEX idx_propunere_rezultat ON propuneri_pret(rezultat_id);
