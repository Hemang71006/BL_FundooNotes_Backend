-- Project: Fundoo Notes Backend
-- Module: Database cleanup
-- Author: Hemang
-- Date: 29-11-2026
-- Description: Removes only known synthetic E2E/integration accounts and their
--              dependent rows. Back up the database before running this script.

-- Example backup:
-- mysqldump -u root -p --single-transaction --routines --triggers --hex-blob fundoo_notes_db > fundoo_notes_db_backup.sql

START TRANSACTION;

DROP TEMPORARY TABLE IF EXISTS e2e_cleanup_users;
CREATE TEMPORARY TABLE e2e_cleanup_users (
    id BIGINT PRIMARY KEY
);

INSERT INTO e2e_cleanup_users (id)
SELECT id
FROM users
WHERE email REGEXP '^(jms\\.test\\.|integration-|smoke-probe@|fundooit-|feature10\\.user|browser10\\.user|feature11\\.user|final-e2e-|feat18-|fe12-|audit-|e2e-|pwreset-|expired-|batch-other-)';

-- Inspect this count before proceeding. Unexpected values mean the pattern has
-- changed and the cleanup should not be applied.
SELECT COUNT(*) AS users_to_remove FROM e2e_cleanup_users;

-- Delete children first so no foreign key has to be disabled.
DELETE tokens
FROM email_verification_tokens tokens
INNER JOIN e2e_cleanup_users cleanup ON cleanup.id = tokens.user_id;

DELETE tokens
FROM password_reset_tokens tokens
INNER JOIN e2e_cleanup_users cleanup ON cleanup.id = tokens.user_id;

DELETE links
FROM note_labels links
INNER JOIN notes note ON note.id = links.note_id
INNER JOIN e2e_cleanup_users cleanup ON cleanup.id = note.user_id;

DELETE links
FROM note_labels links
INNER JOIN labels label ON label.id = links.label_id
INNER JOIN e2e_cleanup_users cleanup ON cleanup.id = label.user_id;

DELETE reminders
FROM reminders
INNER JOIN e2e_cleanup_users cleanup ON cleanup.id = reminders.user_id;

DELETE reminders
FROM reminders
INNER JOIN notes note ON note.id = reminders.note_id
INNER JOIN e2e_cleanup_users cleanup ON cleanup.id = note.user_id;

DELETE labels
FROM labels
INNER JOIN e2e_cleanup_users cleanup ON cleanup.id = labels.user_id;

DELETE notes
FROM notes
INNER JOIN e2e_cleanup_users cleanup ON cleanup.id = notes.user_id;

DELETE users
FROM users
INNER JOIN e2e_cleanup_users cleanup ON cleanup.id = users.id;

COMMIT;

SELECT COUNT(*) AS remaining_matching_users
FROM users
WHERE email REGEXP '^(jms\\.test\\.|integration-|smoke-probe@|fundooit-|feature10\\.user|browser10\\.user|feature11\\.user|final-e2e-|feat18-|fe12-|audit-|e2e-|pwreset-|expired-|batch-other-)';

SELECT COUNT(*) AS remaining_users FROM users;
