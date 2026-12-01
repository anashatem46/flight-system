SELECT 'CREATE DATABASE flight_user_db'
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'flight_user_db')
\gexec

SELECT 'CREATE DATABASE flight_search_db'
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'flight_search_db')
\gexec
