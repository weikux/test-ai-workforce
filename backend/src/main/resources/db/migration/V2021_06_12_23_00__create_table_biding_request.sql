--liquibase formatted sql

--changeset 20231229:3
--comment: init comment
CREATE TABLE `odb`.`biding_requisition` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT,
  `invitation_id` varchar(50) DEFAULT NULL,
  `user_id` varchar(50) DEFAULT NULL,
  `earnest_money` decimal(19,2)  NULL DEFAULT NULL,
  `bidder_tel` varchar(50) NULL DEFAULT NULL,
  `status` varchar(50) NULL DEFAULT NULL,
  `create_user` varchar(50) DEFAULT NULL,
  `update_user` varchar(50) DEFAULT NULL,
  `created_time` timestamp NULL DEFAULT NULL,
  `updated_time` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
)DEFAULT CHARACTER SET utf8mb4;

-- rollback drop table `biding_requisition`;
