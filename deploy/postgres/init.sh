#!/bin/sh
set -eu
psql --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" --set=ON_ERROR_STOP=1 <<'SQL'
\getenv auth_password AUTH_DB_PASSWORD
\getenv profile_password PROFILE_DB_PASSWORD
\getenv organization_password ORGANIZATION_DB_PASSWORD
\getenv project_password PROJECT_DB_PASSWORD
\getenv access_password ACCESS_DB_PASSWORD
\getenv repository_password REPOSITORY_DB_PASSWORD
\getenv implementation_password IMPLEMENTATION_DB_PASSWORD
\getenv review_password REVIEW_DB_PASSWORD
\getenv transfer_password TRANSFER_DB_PASSWORD
\getenv notification_password NOTIFICATION_DB_PASSWORD
\getenv gitea_password GITEA_DB_PASSWORD
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', role, password)
FROM (VALUES ('auth', :'auth_password'), ('profile', :'profile_password'),
             ('organization', :'organization_password'), ('project', :'project_password'),
             ('access', :'access_password'), ('repository', :'repository_password'),
             ('implementation', :'implementation_password'), ('review', :'review_password'),
             ('transfer', :'transfer_password'), ('notification', :'notification_password'),
             ('gitea', :'gitea_password')) AS roles(role, password)
\gexec
SELECT format('CREATE DATABASE %I OWNER %I', CASE WHEN role = 'gitea' THEN role ELSE 'mdh_' || role END, role)
FROM (VALUES ('auth'), ('profile'), ('organization'), ('project'), ('access'),
             ('repository'), ('implementation'), ('review'), ('transfer'), ('notification'), ('gitea')) AS roles(role)
\gexec
SELECT format('REVOKE ALL ON DATABASE %I FROM PUBLIC', CASE WHEN role = 'gitea' THEN role ELSE 'mdh_' || role END)
FROM (VALUES ('auth'), ('profile'), ('organization'), ('project'), ('access'),
             ('repository'), ('implementation'), ('review'), ('transfer'), ('notification'), ('gitea')) AS roles(role)
\gexec
SQL
