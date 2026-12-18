-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: localhost    Database: kindlink_db
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `kindlink_db`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `kindlink_db` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `kindlink_db`;

--
-- Table structure for table `borrowing_requests`
--

DROP TABLE IF EXISTS `borrowing_requests`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `borrowing_requests` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `borrower_returned` bit(1) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `credit_cost` int NOT NULL,
  `credit_reward` int NOT NULL,
  `expected_return_date` date NOT NULL,
  `message` varchar(500) DEFAULT NULL,
  `owner_confirmed_return` bit(1) NOT NULL,
  `returned_at` datetime(6) DEFAULT NULL,
  `status` varchar(25) NOT NULL,
  `borrower_id` bigint NOT NULL,
  `resource_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKonluypwaqke6k8xberwws4w7d` (`borrower_id`),
  KEY `FK6vp09lkpnl3ddqotwq2h9396h` (`resource_id`),
  CONSTRAINT `FK6vp09lkpnl3ddqotwq2h9396h` FOREIGN KEY (`resource_id`) REFERENCES `resource_listings` (`id`),
  CONSTRAINT `FKonluypwaqke6k8xberwws4w7d` FOREIGN KEY (`borrower_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `borrowing_requests`
--

LOCK TABLES `borrowing_requests` WRITE;
/*!40000 ALTER TABLE `borrowing_requests` DISABLE KEYS */;
INSERT INTO `borrowing_requests` VALUES (1,_binary '','2026-12-14 06:26:06.113970',5,10,'2026-12-14','i want that book',_binary '','2026-12-14 06:27:48.412073','RETURNED',6,4);
/*!40000 ALTER TABLE `borrowing_requests` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `categories`
--

DROP TABLE IF EXISTS `categories`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categories` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `module_type` varchar(30) NOT NULL,
  `name` varchar(80) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name_module` (`name`,`module_type`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `categories`
--

LOCK TABLES `categories` WRITE;
/*!40000 ALTER TABLE `categories` DISABLE KEYS */;
INSERT INTO `categories` VALUES (1,_binary '','Shopping, pharmacy pickup, and local errands','HELP','Grocery & Errands'),(2,_binary '','Minor repairs, gardening, moving assistance','HELP','Home & Garden'),(3,_binary '','Device setup, Wi-Fi troubleshooting, software help','HELP','Tech Support'),(4,_binary '','Homework support and exam preparation','HELP','Tutoring & Study'),(5,_binary '','Companionship, dog walking, check-ins','HELP','Elder & Pet Care'),(6,_binary '','Java, Python, Web Dev, Data Science','SKILL','Programming & Tech'),(7,_binary '','Graphic design, UI/UX, photography, video editing','SKILL','Design & Creative'),(8,_binary '','English, Spanish, French, communication coaching','SKILL','Languages'),(9,_binary '','Guitar, piano, sketching, crafts','SKILL','Music & Arts'),(10,_binary '','Resume review, interview prep, budgeting','SKILL','Career & Finance'),(11,_binary '','Textbooks, novels, study guides','RESOURCE','Books'),(12,_binary '','Projectors, multimeters, cameras, accessories','RESOURCE','Electronics'),(13,_binary '','Calculators, lab kits, drawing boards','RESOURCE','Educational Materials'),(14,_binary '','Badminton rackets, yoga mats, camping gear','RESOURCE','Sports Equipment'),(15,_binary '','Power drills, ladders, toolkits, gardening tools','RESOURCE','Household Tools'),(16,_binary '','Miscellaneous community-shared items','RESOURCE','Other Resources');
/*!40000 ALTER TABLE `categories` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `chat_messages`
--

DROP TABLE IF EXISTS `chat_messages`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `chat_messages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `attachment_url` varchar(255) DEFAULT NULL,
  `content` varchar(1500) DEFAULT NULL,
  `context_id` bigint DEFAULT NULL,
  `context_type` varchar(40) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `is_read` bit(1) NOT NULL,
  `recipient_id` bigint NOT NULL,
  `sender_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_chat_pair_created` (`sender_id`,`recipient_id`,`created_at`),
  KEY `idx_chat_recipient_read` (`recipient_id`,`is_read`),
  CONSTRAINT `FK9cy5qdbo924k3jflvj0y04s6y` FOREIGN KEY (`recipient_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKgiqeap8ays4lf684x7m0r2729` FOREIGN KEY (`sender_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `chat_messages`
--

LOCK TABLES `chat_messages` WRITE;
/*!40000 ALTER TABLE `chat_messages` DISABLE KEYS */;
/*!40000 ALTER TABLE `chat_messages` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `credit_rules`
--

DROP TABLE IF EXISTS `credit_rules`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `credit_rules` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `credit_amount` int NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `label` varchar(120) NOT NULL,
  `rule_key` varchar(60) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK3xw740xbowhgtpbkhu7xl1ped` (`rule_key`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `credit_rules`
--

LOCK TABLES `credit_rules` WRITE;
/*!40000 ALTER TABLE `credit_rules` DISABLE KEYS */;
INSERT INTO `credit_rules` VALUES (1,25,'Starter KindCredits awarded upon registration','New Member Starter Bonus','STARTER_BALANCE','2026-12-12 14:02:45.214283'),(2,5,'Credits spent when posting a community help request','Post a Help Request','HELP_REQUEST_COST','2026-12-12 14:02:45.226928'),(3,10,'Credits earned by volunteer after requester confirms completion','Complete a Help Request','HELP_COMPLETE_REWARD','2026-12-12 14:02:45.234445'),(4,10,'Credits spent by learner when requesting a skill session','Book a Skill Session','SKILL_BOOK_COST','2026-12-12 14:02:45.240692'),(5,15,'Credits earned by teacher after session completion','Teach a Skill Session','SKILL_COMPLETE_REWARD','2026-12-12 14:02:45.246802'),(6,5,'Credits spent when submitting a borrowing request','Borrow a Resource','RESOURCE_BORROW_COST','2026-12-12 14:02:45.252810'),(7,10,'Credits earned by owner after safe return confirmation','Lend a Resource','RESOURCE_LEND_REWARD','2026-12-12 14:02:45.257707');
/*!40000 ALTER TABLE `credit_rules` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `credit_transactions`
--

DROP TABLE IF EXISTS `credit_transactions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `credit_transactions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `amount` int NOT NULL,
  `balance_after` int NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `description` varchar(255) NOT NULL,
  `idempotency_key` varchar(120) NOT NULL,
  `reference_id` bigint NOT NULL,
  `reference_type` varchar(40) NOT NULL,
  `transaction_type` varchar(30) NOT NULL,
  `wallet_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK4wg34iev1q5oxinxibonpi4ab` (`idempotency_key`),
  KEY `idx_tx_wallet_created` (`wallet_id`,`created_at`),
  CONSTRAINT `FKmrmrid5hfbfgnuly8ganl9ohj` FOREIGN KEY (`wallet_id`) REFERENCES `credit_wallets` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `credit_transactions`
--

LOCK TABLES `credit_transactions` WRITE;
/*!40000 ALTER TABLE `credit_transactions` DISABLE KEYS */;
INSERT INTO `credit_transactions` VALUES (1,25,25,'2026-12-12 14:02:45.425782','Welcome starter KindCredits bonus','STARTER_USER_1',1,'USER_REGISTRATION','STARTER',1),(2,25,25,'2026-12-12 14:02:45.542415','Welcome starter KindCredits bonus','STARTER_USER_2',2,'USER_REGISTRATION','STARTER',2),(3,25,25,'2026-12-12 14:02:45.636843','Welcome starter KindCredits bonus','STARTER_USER_3',3,'USER_REGISTRATION','STARTER',3),(4,25,25,'2026-12-12 14:02:45.725548','Welcome starter KindCredits bonus','STARTER_USER_4',4,'USER_REGISTRATION','STARTER',4),(5,25,25,'2026-12-12 14:23:51.121602','Welcome starter KindCredits bonus','STARTER_USER_5',5,'USER_REGISTRATION','STARTER',5),(6,25,25,'2026-12-14 06:25:34.013798','Welcome starter KindCredits bonus','STARTER_USER_6',6,'USER_REGISTRATION','STARTER',6),(7,-5,20,'2026-12-14 06:26:06.148417','Requested to borrow: java','BORROW_REQ_1',1,'BORROW_REQUEST','SPEND',6),(8,10,35,'2026-12-14 06:27:48.415950','Successfully lent resource: java','BORROW_REWARD_1',1,'BORROW_REQUEST','EARN',2);
/*!40000 ALTER TABLE `credit_transactions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `credit_wallets`
--

DROP TABLE IF EXISTS `credit_wallets`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `credit_wallets` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `balance` int NOT NULL,
  `total_earned` int NOT NULL,
  `total_spent` int NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint DEFAULT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKywugbn6gv3cjy32me0wqokhp` (`user_id`),
  CONSTRAINT `FK3w94yauokhmok5a3cmx0yco2f` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `credit_wallets`
--

LOCK TABLES `credit_wallets` WRITE;
/*!40000 ALTER TABLE `credit_wallets` DISABLE KEYS */;
INSERT INTO `credit_wallets` VALUES (1,25,25,0,'2026-12-12 14:02:45.418885',0,1),(2,35,35,0,'2026-12-14 06:27:48.425932',1,2),(3,25,25,0,'2026-12-12 14:02:45.635838',0,3),(4,25,25,0,'2026-12-12 14:02:45.723549',0,4),(5,25,25,0,'2026-12-12 14:23:51.115834',0,5),(6,20,25,5,'2026-12-14 06:26:06.157801',1,6);
/*!40000 ALTER TABLE `credit_wallets` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `help_requests`
--

DROP TABLE IF EXISTS `help_requests`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `help_requests` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category` varchar(80) NOT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `credit_cost` int NOT NULL,
  `credit_reward` int NOT NULL,
  `description` text NOT NULL,
  `location` varchar(120) NOT NULL,
  `priority` varchar(20) NOT NULL,
  `requester_confirmed` bit(1) NOT NULL,
  `status` varchar(25) NOT NULL,
  `title` varchar(150) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `volunteer_marked_done` bit(1) NOT NULL,
  `assigned_volunteer_id` bigint DEFAULT NULL,
  `requester_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_help_status` (`status`),
  KEY `idx_help_category` (`category`),
  KEY `FKika8m9qodo3net3h1nngi0o46` (`assigned_volunteer_id`),
  KEY `FKq3mknlt4g85cyyvgh3tjclbo1` (`requester_id`),
  CONSTRAINT `FKika8m9qodo3net3h1nngi0o46` FOREIGN KEY (`assigned_volunteer_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKq3mknlt4g85cyyvgh3tjclbo1` FOREIGN KEY (`requester_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `help_requests`
--

LOCK TABLES `help_requests` WRITE;
/*!40000 ALTER TABLE `help_requests` DISABLE KEYS */;
INSERT INTO `help_requests` VALUES (1,'Home & Garden',NULL,'2026-12-12 14:02:45.729572',5,10,'Need an extra pair of hands for 45 minutes this weekend to assemble a flat-pack wooden study desk. Tools are available.','Greenwood District','MEDIUM',_binary '\0','OPEN','Help assembling a study desk','2026-12-12 14:02:45.729572',_binary '\0',NULL,2),(2,'Tech Support',NULL,'2026-12-12 14:02:45.733554',5,10,'My Windows laptop keeps disconnecting from home Wi-Fi after a recent update. Looking for someone tech-savvy to help diagnose.','Lakeside Block','HIGH',_binary '\0','OPEN','Laptop Wi-Fi driver troubleshooting','2026-12-12 14:02:45.733554',_binary '\0',NULL,4),(3,'Grocery & Errands',NULL,'2026-12-12 14:02:45.735553',5,10,'Looking for a volunteer to pick up a small bag of fresh produce from FreshMart and deliver it two blocks away.','Central Campus','URGENT',_binary '\0','PENDING','Grocery pickup for senior neighbor','2026-12-12 14:22:42.664159',_binary '\0',NULL,1);
/*!40000 ALTER TABLE `help_requests` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `notifications`
--

DROP TABLE IF EXISTS `notifications`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notifications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `message` varchar(400) NOT NULL,
  `notification_type` varchar(40) NOT NULL,
  `is_read` bit(1) NOT NULL,
  `reference_id` bigint DEFAULT NULL,
  `reference_type` varchar(40) DEFAULT NULL,
  `title` varchar(140) NOT NULL,
  `user_id` bigint NOT NULL,
  `actor_avatar_url` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_notif_user_read` (`user_id`,`is_read`),
  CONSTRAINT `FK9y21adhxn0ayjhfocscqox7bh` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `notifications`
--

LOCK TABLES `notifications` WRITE;
/*!40000 ALTER TABLE `notifications` DISABLE KEYS */;
INSERT INTO `notifications` VALUES (1,'2026-12-12 14:22:42.661869','Aanya Sharma offered to help with \"Grocery pickup for senior neighbor\".','VOLUNTEER_APPLIED',_binary '\0',3,'HELP_REQUEST','New Volunteer Application',1,NULL),(2,'2026-12-12 14:23:51.121602','Your account is ready with 25 starter KindCredits.','WELCOME',_binary '\0',5,'USER','Welcome to KindLink!',5,NULL),(3,'2026-12-14 06:25:34.019867','Your account is ready with 25 starter KindCredits.','WELCOME',_binary '\0',6,'USER','Welcome to KindLink!',6,NULL),(4,'2026-12-14 06:26:06.150416','Requested to borrow: java. New balance: 20 KindCredits.','CREDIT_SPENT',_binary '',1,'BORROW_REQUEST','KindCredits Deducted (-5)',6,NULL),(5,'2026-12-14 06:26:06.151417','Saniya requested to borrow \"java\" until 2026-12-14.','BORROW_REQUESTED',_binary '',1,'BORROW_REQUEST','New Borrowing Request',2,NULL),(6,'2026-12-14 06:27:38.073793','Aanya Sharma approved your request for \"java\". Expected return: 2026-12-14','BORROW_APPROVED',_binary '',1,'BORROW_REQUEST','Borrowing Request Approved!',6,NULL),(7,'2026-12-14 06:27:48.415950','Successfully lent resource: java. New balance: 35 KindCredits.','CREDIT_EARNED',_binary '',1,'BORROW_REQUEST','KindCredits Earned (+10)',2,NULL),(8,'2026-12-14 06:27:48.421085','Aanya Sharma confirmed safe return of \"java\". Thank you!','BORROW_RETURNED',_binary '',1,'BORROW_REQUEST','Resource Return Confirmed',6,NULL);
/*!40000 ALTER TABLE `notifications` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `reports`
--

DROP TABLE IF EXISTS `reports`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reports` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `admin_note` varchar(400) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `reason` varchar(500) NOT NULL,
  `resolved_at` datetime(6) DEFAULT NULL,
  `status` varchar(25) NOT NULL,
  `target_id` bigint NOT NULL,
  `target_type` varchar(40) NOT NULL,
  `reported_user_id` bigint DEFAULT NULL,
  `reporter_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKb3bqi44mjskbnwupr31nfq5ui` (`reported_user_id`),
  KEY `FKd3qiw2om5d2oh5xb7fbdcq225` (`reporter_id`),
  CONSTRAINT `FKb3bqi44mjskbnwupr31nfq5ui` FOREIGN KEY (`reported_user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKd3qiw2om5d2oh5xb7fbdcq225` FOREIGN KEY (`reporter_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `reports`
--

LOCK TABLES `reports` WRITE;
/*!40000 ALTER TABLE `reports` DISABLE KEYS */;
/*!40000 ALTER TABLE `reports` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `resource_listings`
--

DROP TABLE IF EXISTS `resource_listings`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `resource_listings` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `available` bit(1) NOT NULL,
  `category` varchar(80) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `description` text NOT NULL,
  `image_url` varchar(255) DEFAULT NULL,
  `item_condition` varchar(30) NOT NULL,
  `location` varchar(120) NOT NULL,
  `title` varchar(140) NOT NULL,
  `owner_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_res_category` (`category`),
  KEY `idx_res_available` (`available`),
  KEY `FKo16137gmsiag2l092cwbw482r` (`owner_id`),
  CONSTRAINT `FKo16137gmsiag2l092cwbw482r` FOREIGN KEY (`owner_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `resource_listings`
--

LOCK TABLES `resource_listings` WRITE;
/*!40000 ALTER TABLE `resource_listings` DISABLE KEYS */;
INSERT INTO `resource_listings` VALUES (1,_binary '',_binary '','Household Tools','2026-12-12 14:02:45.747569','18V cordless drill with full set of wood and masonry drill bits plus charger. Great for quick home projects.',NULL,'LIKE_NEW','Lakeside Block','Bosch Cordless Power Drill & Bit Set',4),(2,_binary '',_binary '','Books','2026-12-12 14:02:45.749575','Two essential software engineering reference books in crisp condition, available for 2-week student loans.',NULL,'GOOD','Greenwood District','Clean Code & Effective Java Book Bundle',2),(3,_binary '',_binary '','Electronics','2026-12-12 14:02:45.750570','Compact 1080p HDMI/USB projector suitable for study group presentations or backyard movie night.',NULL,'LIKE_NEW','Maple Avenue','Portable LED Mini Projector',3),(4,_binary '',_binary '','Books','2026-12-14 06:23:24.587028','good condition','/uploads/resources/522be5a6-c9eb-4fd5-b370-aa7daa9dcf6c.png','GOOD','Lakeside building','java',2);
/*!40000 ALTER TABLE `resource_listings` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `reviews`
--

DROP TABLE IF EXISTS `reviews`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reviews` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `comment` varchar(600) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `exchange_id` bigint NOT NULL,
  `exchange_type` varchar(30) NOT NULL,
  `rating` int NOT NULL,
  `reviewer_id` bigint NOT NULL,
  `target_user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_once` (`reviewer_id`,`exchange_type`,`exchange_id`),
  KEY `FKi1sktfpjrk7gqmcshcinv3m0j` (`target_user_id`),
  CONSTRAINT `FKd1isgfajhtdl8mgg29up6mofi` FOREIGN KEY (`reviewer_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKi1sktfpjrk7gqmcshcinv3m0j` FOREIGN KEY (`target_user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `reviews`
--

LOCK TABLES `reviews` WRITE;
/*!40000 ALTER TABLE `reviews` DISABLE KEYS */;
/*!40000 ALTER TABLE `reviews` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `roles`
--

DROP TABLE IF EXISTS `roles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `roles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` enum('ADMIN','USER','VOLUNTEER') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKofx66keruapi6vyqpv6f2or37` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `roles`
--

LOCK TABLES `roles` WRITE;
/*!40000 ALTER TABLE `roles` DISABLE KEYS */;
INSERT INTO `roles` VALUES (3,'ADMIN'),(1,'USER'),(2,'VOLUNTEER');
/*!40000 ALTER TABLE `roles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `skill_exchange_requests`
--

DROP TABLE IF EXISTS `skill_exchange_requests`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `skill_exchange_requests` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `completed_at` datetime(6) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `credit_cost` int NOT NULL,
  `credit_reward` int NOT NULL,
  `learner_confirmed` bit(1) NOT NULL,
  `message` varchar(500) DEFAULT NULL,
  `offered_skill_note` varchar(255) DEFAULT NULL,
  `scheduled_date` varchar(60) DEFAULT NULL,
  `status` varchar(25) NOT NULL,
  `teacher_marked_done` bit(1) NOT NULL,
  `learner_id` bigint NOT NULL,
  `skill_id` bigint NOT NULL,
  `preferred_mode` varchar(20) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK19ok4cfltoncdyyt7b1riwpw4` (`learner_id`),
  KEY `FKjxvawq4qvsdhqloft66lwm2o4` (`skill_id`),
  CONSTRAINT `FK19ok4cfltoncdyyt7b1riwpw4` FOREIGN KEY (`learner_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKjxvawq4qvsdhqloft66lwm2o4` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `skill_exchange_requests`
--

LOCK TABLES `skill_exchange_requests` WRITE;
/*!40000 ALTER TABLE `skill_exchange_requests` DISABLE KEYS */;
/*!40000 ALTER TABLE `skill_exchange_requests` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `skills`
--

DROP TABLE IF EXISTS `skills`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `skills` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `availability` varchar(120) DEFAULT NULL,
  `category` varchar(80) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `description` text NOT NULL,
  `proficiency_level` varchar(30) NOT NULL,
  `skills_wanted_in_return` varchar(255) DEFAULT NULL,
  `title` varchar(120) NOT NULL,
  `teacher_id` bigint NOT NULL,
  `session_duration` varchar(60) DEFAULT NULL,
  `teaching_language` varchar(80) DEFAULT NULL,
  `teaching_mode` varchar(20) NOT NULL,
  `video_thumbnail_url` varchar(255) DEFAULT NULL,
  `video_title` varchar(140) DEFAULT NULL,
  `video_url` varchar(255) DEFAULT NULL,
  `video_visible` bit(1) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_skill_category` (`category`),
  KEY `FKjkiul5ue62gwc9cpa3phvaeut` (`teacher_id`),
  CONSTRAINT `FKjkiul5ue62gwc9cpa3phvaeut` FOREIGN KEY (`teacher_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `skills`
--

LOCK TABLES `skills` WRITE;
/*!40000 ALTER TABLE `skills` DISABLE KEYS */;
INSERT INTO `skills` VALUES (1,_binary '','Weekends 10 AM - 4 PM','Programming & Tech','2026-12-12 14:02:45.740054','Hands-on 1-on-1 session covering OOP in Java, REST APIs with Spring Boot, and JPA database integration.','ADVANCED','Figma UI Design or Acoustic Guitar','Core Java & Spring Boot Fundamentals',2,'60 mins','English','BOTH',NULL,NULL,NULL,_binary '\0'),(2,_binary '','Tue & Thu Evenings','Design & Creative','2026-12-12 14:02:45.743574','Learn layout hierarchy, typography, and color harmony to design clean posters and modern web mockups.','EXPERT','Java Backend Basics','Graphic Design & Brand Posters in Figma',3,'60 mins','English','BOTH',NULL,NULL,NULL,_binary '\0'),(3,_binary '','Saturday Mornings','Music & Arts','2026-12-12 14:02:45.744571','Practical beginner workshop on growing herbs, soil mixes, and zero-waste kitchen composting.','INTERMEDIATE','Conversational Spanish','Urban Balcony Gardening & Composting',4,'60 mins','English','BOTH',NULL,NULL,NULL,_binary '\0');
/*!40000 ALTER TABLE `skills` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_blocks`
--

DROP TABLE IF EXISTS `user_blocks`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_blocks` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `blocked_id` bigint NOT NULL,
  `blocker_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_blocker_blocked` (`blocker_id`,`blocked_id`),
  KEY `FK7k3mfgb03bnmwh81vqb1u5h80` (`blocked_id`),
  CONSTRAINT `FK7k3mfgb03bnmwh81vqb1u5h80` FOREIGN KEY (`blocked_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKgvu85oyjrfafwttb7iphgmm0v` FOREIGN KEY (`blocker_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_blocks`
--

LOCK TABLES `user_blocks` WRITE;
/*!40000 ALTER TABLE `user_blocks` DISABLE KEYS */;
/*!40000 ALTER TABLE `user_blocks` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_profiles`
--

DROP TABLE IF EXISTS `user_profiles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_profiles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `avatar_url` varchar(255) DEFAULT NULL,
  `average_rating` double NOT NULL,
  `bio` varchar(600) DEFAULT NULL,
  `completed_contributions` int NOT NULL,
  `location` varchar(120) DEFAULT NULL,
  `phone` varchar(30) DEFAULT NULL,
  `skills_wanted` varchar(500) DEFAULT NULL,
  `total_reviews` int NOT NULL,
  `volunteer_enabled` bit(1) NOT NULL,
  `user_id` bigint NOT NULL,
  `availability` varchar(200) DEFAULT NULL,
  `languages` varchar(255) DEFAULT NULL,
  `skills_can_teach` varchar(500) DEFAULT NULL,
  `username` varchar(60) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKe5h89rk3ijvdmaiig4srogdc6` (`user_id`),
  UNIQUE KEY `UK5vlt12tabpccuckq0e84nhs4c` (`username`),
  CONSTRAINT `FKjcad5nfve11khsnpwj1mv8frj` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_profiles`
--

LOCK TABLES `user_profiles` WRITE;
/*!40000 ALTER TABLE `user_profiles` DISABLE KEYS */;
INSERT INTO `user_profiles` VALUES (1,NULL,0,'Platform administrator ensuring safe and fair community exchanges.',0,'Central Campus',NULL,'Community Moderation',0,_binary '',1,NULL,NULL,NULL,NULL),(2,NULL,0,'Computer science senior happy to teach Java and borrow design books.',1,'Greenwood District',NULL,'UI/UX Design, Guitar',0,_binary '',2,'Weekends 10 AM - 4 PM','English, Hindi','Java, Spring Boot','aanya_sharma'),(3,NULL,0,'Active neighborhood volunteer and graphic designer.',0,'Maple Avenue',NULL,'Java Programming, Photography',0,_binary '',3,NULL,NULL,NULL,NULL),(4,NULL,0,'DIY enthusiast sharing household tools and gardening help.',0,'Lakeside Block',NULL,'Spanish Conversation',0,_binary '',4,NULL,NULL,NULL,NULL),(5,NULL,0,NULL,0,'Greenhood dist',NULL,NULL,0,_binary '',5,NULL,NULL,NULL,NULL),(6,NULL,0,NULL,0,'Greenhood dist',NULL,NULL,0,_binary '',6,NULL,NULL,NULL,NULL);
/*!40000 ALTER TABLE `user_profiles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `email` varchar(150) NOT NULL,
  `full_name` varchar(100) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `role_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK6dotkott2kjsp8vw4d0m25fb7` (`email`),
  KEY `idx_users_email` (`email`),
  KEY `idx_users_active` (`active`),
  KEY `FKp56c1712k691lhsyewcssf40f` (`role_id`),
  CONSTRAINT `FKp56c1712k691lhsyewcssf40f` FOREIGN KEY (`role_id`) REFERENCES `roles` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,_binary '','2026-12-12 14:02:45.394786','admin@kindlink.org','Aarav Mehta (Admin)','$2a$10$VTvxMqx0xJUjg2CsRLSVaOk8Zytx8rChoFjSezMO1kxuAo4tWBrge','2026-12-12 14:02:45.394786',3),(2,_binary '','2026-12-12 14:02:45.531550','aanya@kindlink.org','Aanya Sharma','$2a$10$tCR7mOrDvp34/wj.ORKxOeojMDAmbzWFrqhltmutQSU6KlPvAgwui','2026-12-12 14:02:45.531550',1),(3,_binary '','2026-12-12 14:02:45.622721','rohan@kindlink.org','Rohan Verma','$2a$10$vhAJPnh/sC.am11jJbX/v.M4wsOov5ulRA4e9QYmle4WQuG8pqA3W','2026-12-12 14:02:45.622721',2),(4,_binary '','2026-12-12 14:02:45.712472','priya@kindlink.org','Priya Nair','$2a$10$bSeLv1Ts5TM7GZEdKgRhHOXy/7tSZDRIYIcVjUShEglq2bLR1Mk0i','2026-12-12 14:02:45.712472',1),(5,_binary '','2026-12-12 14:23:51.103852','chiluverumounika241@gmail.com','Mounika Chiluveru','$2a$10$juirf/N/fg3jnQBBfxrsieH9bf/bLjWkxH0tGdKPCfVhI87n3JaBC','2026-12-12 14:23:51.103852',1),(6,_binary '','2026-12-14 06:25:33.992869','saniya@gmail.com','Saniya','$2a$10$okj1usx9HqsSdLJxMRY2Oem28UFzTWxbw7/aRtQ3vF1Gc0aeeFE6W','2026-12-14 06:25:33.992869',1);
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `volunteer_applications`
--

DROP TABLE IF EXISTS `volunteer_applications`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `volunteer_applications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `message` varchar(500) DEFAULT NULL,
  `status` varchar(20) NOT NULL,
  `help_request_id` bigint NOT NULL,
  `volunteer_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_request_volunteer` (`help_request_id`,`volunteer_id`),
  KEY `FKsu7g2igs63bth6epqbs53wcu` (`volunteer_id`),
  CONSTRAINT `FKb5nn380bh3h529uy5fuuqhvbc` FOREIGN KEY (`help_request_id`) REFERENCES `help_requests` (`id`),
  CONSTRAINT `FKsu7g2igs63bth6epqbs53wcu` FOREIGN KEY (`volunteer_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `volunteer_applications`
--

LOCK TABLES `volunteer_applications` WRITE;
/*!40000 ALTER TABLE `volunteer_applications` DISABLE KEYS */;
INSERT INTO `volunteer_applications` VALUES (1,'2026-12-12 14:22:42.646106','hi! can i help now','PENDING',3,2);
/*!40000 ALTER TABLE `volunteer_applications` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'kindlink_db'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-14 18:44:24
