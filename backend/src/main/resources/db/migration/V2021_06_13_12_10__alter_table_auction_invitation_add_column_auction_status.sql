--liquibase formatted sql

--changeset 20231229:4
--comment: init comment
alter table `cdb`.`auction_invitation` add column `auction_status` varchar(10) NULL DEFAULT NULL;
-- rollback alter table `auction_invitation` drop column `auction_status`;
