-- Positions to be filled and the one list of skills that they ask for. The keys are made
-- by the app, because the database's own lower() depends on how a server is set up.

CREATE TABLE skills (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies,
  name text NOT NULL CHECK (length(name) BETWEEN 1 AND 50 AND name = btrim(name)),
  name_key text NOT NULL CHECK (name_key <> ''),
  UNIQUE (company_id, name_key),
  UNIQUE (company_id, id)
);

-- number tells which position was added first.
CREATE TABLE positions (
  id uuid PRIMARY KEY,
  number bigint GENERATED ALWAYS AS IDENTITY,
  company_id uuid NOT NULL REFERENCES companies,
  code_name text NOT NULL CHECK (length(code_name) BETWEEN 1 AND 60),
  title text NOT NULL CHECK (length(title) BETWEEN 1 AND 100),
  location text NOT NULL
    CHECK (length(location) BETWEEN 1 AND 100 AND location = btrim(location)),
  location_key text NOT NULL CHECK (location_key <> ''),
  status text NOT NULL CHECK (status IN ('OPEN', 'ON_HOLD', 'FILLED', 'CANCELLED')),
  opened_on date NOT NULL,
  version int NOT NULL DEFAULT 1,
  UNIQUE (company_id, id)
);

-- The database checks a foreign key without row level security, so the links include
-- company_id: a position can't be joined to another company's skill.
CREATE TABLE position_skills (
  company_id uuid NOT NULL,
  position_id uuid NOT NULL,
  skill_id uuid NOT NULL,
  PRIMARY KEY (position_id, skill_id),
  FOREIGN KEY (company_id, position_id) REFERENCES positions (company_id, id),
  FOREIGN KEY (company_id, skill_id) REFERENCES skills (company_id, id)
);

ALTER TABLE skills ENABLE ROW LEVEL SECURITY;
ALTER TABLE positions ENABLE ROW LEVEL SECURITY;
ALTER TABLE position_skills ENABLE ROW LEVEL SECURITY;

CREATE POLICY own_company ON skills
  USING (company_id = current_company()) WITH CHECK (company_id = current_company());
CREATE POLICY own_company ON positions
  USING (company_id = current_company()) WITH CHECK (company_id = current_company());
CREATE POLICY own_company ON position_skills
  USING (company_id = current_company()) WITH CHECK (company_id = current_company());

-- Positions and skills are never deleted. A skill can be taken off a position.
GRANT SELECT, INSERT, UPDATE ON skills, positions TO ${appUser};
GRANT SELECT, INSERT, DELETE ON position_skills TO ${appUser};
