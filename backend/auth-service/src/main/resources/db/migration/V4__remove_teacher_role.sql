-- Keep former teachers as ordinary users unless they already have other roles.
INSERT INTO account_roles (account_id, role)
SELECT account_id, 'USER'
FROM account_roles
WHERE role = 'TEACHER'
ON CONFLICT (account_id, role) DO NOTHING;

DELETE FROM account_roles
WHERE role = 'TEACHER';
