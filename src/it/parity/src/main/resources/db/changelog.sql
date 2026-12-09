--liquibase formatted sql

--changeset example:create-widget
CREATE TABLE ${tableName} (id bigint PRIMARY KEY, name text);
CREATE INDEX widget_name_idx ON ${tableName} (name);
