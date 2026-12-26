-- Recruiters and delivery managers, and a change log that holds old and new values.
-- No row is changed or removed. The app's login needs no rights taken away here: it
-- was never allowed to delete or empty users, or to change, delete or empty history.

-- MEMBER stays allowed, for the rows that have it.
ALTER TABLE users
  DROP CONSTRAINT users_role_check,
  ADD CONSTRAINT users_role_check
    CHECK (role IN ('ADMIN', 'MEMBER', 'RECRUITER', 'DELIVERY_MANAGER')),
  ADD CONSTRAINT users_name_length CHECK (length(name) <= 100),
  ADD CONSTRAINT users_email_length CHECK (length(email) <= 254);

CREATE UNIQUE INDEX users_email_any_case ON users (lower(email));

-- An empty actor_id means that the system did it. The new columns stay empty in the
-- lines that are there already.
ALTER TABLE history
  ALTER COLUMN actor_id DROP NOT NULL,
  ADD COLUMN who_name text,
  ADD COLUMN kind text,
  ADD COLUMN record_id uuid,
  ADD COLUMN record_name text,
  ADD COLUMN field text,
  ADD COLUMN old_value text,
  ADD COLUMN new_value text;
