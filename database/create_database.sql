
-- Run once as the PostgreSQL superuser.
-- Set the revanth user's password separately.

CREATE ROLE revanth LOGIN;

CREATE DATABASE revanthassure
    OWNER revanth
    ENCODING 'UTF8'
    TEMPLATE template0;

CREATE DATABASE revanthassure_test
    OWNER revanth
    ENCODING 'UTF8'
    TEMPLATE template0;
