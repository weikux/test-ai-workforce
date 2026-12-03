--liquibase formatted sql

--changeset weik:2
--comment: init comment

create tablespace `odb`;
CREATE TABLE `odb`.`auction_commission` (
  `id` varchar(50) NOT NULL ,
  `seller_name` varchar(50) DEFAULT NULL,
  `user_id` varchar(50) DEFAULT NULL,
  `seller_tel` varchar(50) NULL DEFAULT NULL,
  `starting_price` decimal(19,2) DEFAULT NULL,
  `create_user` varchar(50) DEFAULT NULL,
  `update_user` varchar(50) DEFAULT NULL,
  `created_time` timestamp NULL DEFAULT NULL,
  `updated_time` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
);
-- rollback drop table `auction_commission`;
