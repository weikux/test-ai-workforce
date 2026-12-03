--liquibase formatted sql

--changeset weik:2
--comment: init comment
SET MODE oracle;

create schema `odb`;
create tablespace `cdb`;
