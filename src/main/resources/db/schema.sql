-- 服装在线商城 数据库脚本（shop2）
-- MySQL 8.0 / utf8mb4
-- 执行：mysql --default-character-set=utf8mb4 -uroot -p123456 < schema.sql

CREATE DATABASE IF NOT EXISTS shop2_mall
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE shop2_mall;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

--
-- Table structure for table `cart_items`
--

DROP TABLE IF EXISTS `cart_items`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cart_items` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `sku_id` bigint NOT NULL,
  `quantity` int NOT NULL DEFAULT '1',
  `selected` tinyint NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cart` (`user_id`,`sku_id`),
  KEY `fk_cart_sku` (`sku_id`),
  CONSTRAINT `fk_cart_sku` FOREIGN KEY (`sku_id`) REFERENCES `product_skus` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_cart_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='购物车';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cart_items`
--

LOCK TABLES `cart_items` WRITE;
/*!40000 ALTER TABLE `cart_items` DISABLE KEYS */;
/*!40000 ALTER TABLE `cart_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `categories`
--

DROP TABLE IF EXISTS `categories`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categories` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(50) NOT NULL,
  `parent_id` bigint NOT NULL DEFAULT '0' COMMENT '0 为一级分类',
  `sort` int NOT NULL DEFAULT '0',
  `deleted` tinyint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_cat_parent` (`parent_id`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品分类';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `categories`
--

LOCK TABLES `categories` WRITE;
/*!40000 ALTER TABLE `categories` DISABLE KEYS */;
INSERT INTO `categories` (`id`, `name`, `parent_id`, `sort`, `deleted`, `created_at`) VALUES (1,'女装',0,1,0,'2026-12-26 16:44:52');
INSERT INTO `categories` (`id`, `name`, `parent_id`, `sort`, `deleted`, `created_at`) VALUES (2,'男装',0,2,0,'2026-12-26 16:44:52');
INSERT INTO `categories` (`id`, `name`, `parent_id`, `sort`, `deleted`, `created_at`) VALUES (3,'鞋靴',0,3,0,'2026-12-26 16:44:52');
INSERT INTO `categories` (`id`, `name`, `parent_id`, `sort`, `deleted`, `created_at`) VALUES (4,'配饰',0,4,0,'2026-12-26 16:44:52');
INSERT INTO `categories` (`id`, `name`, `parent_id`, `sort`, `deleted`, `created_at`) VALUES (5,'上装',1,1,0,'2026-12-26 16:44:52');
INSERT INTO `categories` (`id`, `name`, `parent_id`, `sort`, `deleted`, `created_at`) VALUES (6,'裙装',1,2,0,'2026-12-26 16:44:52');
INSERT INTO `categories` (`id`, `name`, `parent_id`, `sort`, `deleted`, `created_at`) VALUES (7,'外套',1,3,0,'2026-12-26 16:44:52');
INSERT INTO `categories` (`id`, `name`, `parent_id`, `sort`, `deleted`, `created_at`) VALUES (8,'T恤',2,1,0,'2026-12-26 16:44:52');
INSERT INTO `categories` (`id`, `name`, `parent_id`, `sort`, `deleted`, `created_at`) VALUES (9,'裤装',2,2,0,'2026-12-26 16:44:52');
INSERT INTO `categories` (`id`, `name`, `parent_id`, `sort`, `deleted`, `created_at`) VALUES (10,'外套',2,3,0,'2026-12-26 16:44:52');
/*!40000 ALTER TABLE `categories` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `order_items`
--

DROP TABLE IF EXISTS `order_items`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `order_items` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL,
  `sku_id` bigint NOT NULL,
  `quantity` int NOT NULL,
  `price` decimal(10,2) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='璁㈠崟鏄庣粏(棰勭暀)';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `order_items`
--

LOCK TABLES `order_items` WRITE;
/*!40000 ALTER TABLE `order_items` DISABLE KEYS */;
/*!40000 ALTER TABLE `order_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `orders`
--

DROP TABLE IF EXISTS `orders`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `orders` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_no` varchar(40) NOT NULL,
  `user_id` bigint NOT NULL,
  `total_amount` decimal(10,2) NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='璁㈠崟(棰勭暀)';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `orders`
--

LOCK TABLES `orders` WRITE;
/*!40000 ALTER TABLE `orders` DISABLE KEYS */;
/*!40000 ALTER TABLE `orders` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `product_skus`
--

DROP TABLE IF EXISTS `product_skus`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `product_skus` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `product_id` bigint NOT NULL,
  `color` varchar(40) NOT NULL,
  `size` varchar(20) NOT NULL,
  `price` decimal(10,2) NOT NULL,
  `stock` int NOT NULL DEFAULT '0',
  `version` int NOT NULL DEFAULT '0' COMMENT '乐观锁版本',
  `deleted` tinyint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sku` (`product_id`,`color`,`size`),
  CONSTRAINT `fk_sku_prod` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=34 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品SKU';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `product_skus`
--

LOCK TABLES `product_skus` WRITE;
/*!40000 ALTER TABLE `product_skus` DISABLE KEYS */;
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (1,1,'白色','S',79.00,50,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (2,1,'白色','M',79.00,80,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (3,1,'白色','L',79.00,60,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (4,1,'白色','XL',79.00,30,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (5,1,'黑色','S',79.00,45,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (6,1,'黑色','M',79.00,90,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (7,1,'黑色','L',79.00,55,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (8,1,'黑色','XL',79.00,25,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (9,2,'蓝白条纹','S',159.00,30,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (10,2,'蓝白条纹','M',159.00,40,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (11,2,'蓝白条纹','L',159.00,35,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (12,3,'米色','S',189.00,25,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (13,3,'米色','M',189.00,35,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (14,3,'米色','L',189.00,20,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (15,3,'黑色','S',189.00,20,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (16,3,'黑色','M',189.00,30,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (17,3,'黑色','L',189.00,15,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (18,4,'浅蓝','28',219.00,40,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (19,4,'浅蓝','30',219.00,50,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (20,4,'浅蓝','32',219.00,45,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (21,4,'浅蓝','34',219.00,25,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (22,5,'藏青','M',299.00,30,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (23,5,'藏青','L',299.00,40,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (24,5,'藏青','XL',299.00,20,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (25,6,'米白','38',169.00,60,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (26,6,'米白','40',169.00,70,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (27,6,'米白','42',169.00,55,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (28,7,'燕麦色','S',259.00,20,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (29,7,'燕麦色','M',259.00,35,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (30,7,'燕麦色','L',259.00,25,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (31,8,'军绿色','M',329.00,25,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (32,8,'军绿色','L',329.00,30,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `product_skus` (`id`, `product_id`, `color`, `size`, `price`, `stock`, `version`, `deleted`, `created_at`, `updated_at`) VALUES (33,8,'军绿色','XL',329.00,15,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
/*!40000 ALTER TABLE `product_skus` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `products`
--

DROP TABLE IF EXISTS `products`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `products` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(120) NOT NULL,
  `subtitle` varchar(255) DEFAULT NULL,
  `description` text,
  `category_id` bigint NOT NULL,
  `price` decimal(10,2) NOT NULL COMMENT '售价',
  `original_price` decimal(10,2) DEFAULT NULL COMMENT '原价',
  `main_image` varchar(500) DEFAULT NULL,
  `images` text COMMENT 'JSON 数组',
  `sales` int NOT NULL DEFAULT '0',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '1上架 0下架',
  `featured` tinyint NOT NULL DEFAULT '0' COMMENT '1推荐',
  `deleted` tinyint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_prod_cat` (`category_id`),
  KEY `idx_prod_status` (`status`),
  CONSTRAINT `fk_prod_cat` FOREIGN KEY (`category_id`) REFERENCES `categories` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `products`
--

LOCK TABLES `products` WRITE;
/*!40000 ALTER TABLE `products` DISABLE KEYS */;
INSERT INTO `products` (`id`, `name`, `subtitle`, `description`, `category_id`, `price`, `original_price`, `main_image`, `images`, `sales`, `status`, `featured`, `deleted`, `created_at`, `updated_at`) VALUES (1,'纯棉基础圆领T恤','百搭通勤 · 亲肤透气','采用 100% 精梳棉，柔软亲肤不易变形，经典圆领剪裁，四季可穿。',8,79.00,129.00,'https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?w=600&q=80',NULL,328,1,1,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `products` (`id`, `name`, `subtitle`, `description`, `category_id`, `price`, `original_price`, `main_image`, `images`, `sales`, `status`, `featured`, `deleted`, `created_at`, `updated_at`) VALUES (2,'宽松落肩条纹衬衫','慵懒法式 · 复古蓝白','宽松落肩版型，蓝白细条纹，单穿或叠穿都好看，适合日常与通勤。',5,159.00,239.00,'https://images.unsplash.com/photo-1596755094514-f87e34085b2c?w=600&q=80',NULL,186,1,1,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `products` (`id`, `name`, `subtitle`, `description`, `category_id`, `price`, `original_price`, `main_image`, `images`, `sales`, `status`, `featured`, `deleted`, `created_at`, `updated_at`) VALUES (3,'高腰A字气质半身裙','显瘦高腰 · 垂感面料','高腰 A 字版型修饰腰线，垂坠感面料不易皱，搭配衬衫或针织都优雅。',6,189.00,269.00,'https://images.unsplash.com/photo-1583496661160-fb5886a0aaaa?w=600&q=80',NULL,142,1,1,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `products` (`id`, `name`, `subtitle`, `description`, `category_id`, `price`, `original_price`, `main_image`, `images`, `sales`, `status`, `featured`, `deleted`, `created_at`, `updated_at`) VALUES (4,'经典牛仔直筒裤','显腿直 · 四季百搭','中度水洗牛仔布，直筒微阔版型，舒适有型，男女同款。',9,219.00,299.00,'https://images.unsplash.com/photo-1542272604-787c3835535d?w=600&q=80',NULL,411,1,1,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `products` (`id`, `name`, `subtitle`, `description`, `category_id`, `price`, `original_price`, `main_image`, `images`, `sales`, `status`, `featured`, `deleted`, `created_at`, `updated_at`) VALUES (5,'轻薄防风连帽外套','春秋必备 · 轻量防风','轻薄尼龙面料，防风防泼水，可收纳连帽，通勤出游自在切换。',7,299.00,429.00,'https://images.unsplash.com/photo-1551028719-00167b16eac5?w=600&q=80',NULL,97,1,1,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `products` (`id`, `name`, `subtitle`, `description`, `category_id`, `price`, `original_price`, `main_image`, `images`, `sales`, `status`, `featured`, `deleted`, `created_at`, `updated_at`) VALUES (6,'简约帆布低帮板鞋','经典百搭 · 耐磨橡胶底','水洗帆布鞋面，加厚鞋垫，耐磨橡胶大底，轻便舒适。',3,169.00,229.00,'https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?w=600&q=80',NULL,256,1,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `products` (`id`, `name`, `subtitle`, `description`, `category_id`, `price`, `original_price`, `main_image`, `images`, `sales`, `status`, `featured`, `deleted`, `created_at`, `updated_at`) VALUES (7,'羊毛混纺针织开衫','软糯保暖 · 温柔色系','羊毛混纺材质，细腻柔软，宽松版型不挑身材，秋冬叠穿首选。',5,259.00,359.00,'https://images.unsplash.com/photo-1434389677669-e08b4cac3105?w=600&q=80',NULL,78,1,1,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `products` (`id`, `name`, `subtitle`, `description`, `category_id`, `price`, `original_price`, `main_image`, `images`, `sales`, `status`, `featured`, `deleted`, `created_at`, `updated_at`) VALUES (8,'复古工装多口袋夹克','街头风格 · 立体剪裁','多口袋工装设计，挺括面料，宽松廓形，男女皆可驾驭。',10,329.00,459.00,'https://images.unsplash.com/photo-1591047139829-d91aecb6caea?w=600&q=80',NULL,63,1,0,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `products` (`id`, `name`, `subtitle`, `description`, `category_id`, `price`, `original_price`, `main_image`, `images`, `sales`, `status`, `featured`, `deleted`, `created_at`, `updated_at`) VALUES (9,'自测商品-SMOKETEST',NULL,NULL,1,99.90,NULL,NULL,NULL,0,1,0,1,'2026-12-26 16:56:26','2026-12-26 16:56:26');
/*!40000 ALTER TABLE `products` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_addresses`
--

DROP TABLE IF EXISTS `user_addresses`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_addresses` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `receiver` varchar(50) NOT NULL COMMENT '收货人',
  `phone` varchar(20) NOT NULL,
  `province` varchar(50) NOT NULL,
  `city` varchar(50) NOT NULL,
  `district` varchar(50) DEFAULT NULL,
  `detail` varchar(255) NOT NULL,
  `is_default` tinyint NOT NULL DEFAULT '0',
  `deleted` tinyint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_addr_user` (`user_id`),
  CONSTRAINT `fk_addr_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收货地址';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_addresses`
--

LOCK TABLES `user_addresses` WRITE;
/*!40000 ALTER TABLE `user_addresses` DISABLE KEYS */;
INSERT INTO `user_addresses` (`id`, `user_id`, `receiver`, `phone`, `province`, `city`, `district`, `detail`, `is_default`, `deleted`, `created_at`, `updated_at`) VALUES (1,2,'张三','13900000001','浙江省','杭州市','余杭区','文一西路 100 号',1,0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `user_addresses` (`id`, `user_id`, `receiver`, `phone`, `province`, `city`, `district`, `detail`, `is_default`, `deleted`, `created_at`, `updated_at`) VALUES (2,2,'自测收货人','13900000001','浙江省','杭州市',NULL,'自测地址',0,1,'2026-12-26 16:56:26','2026-12-26 16:56:26');
/*!40000 ALTER TABLE `user_addresses` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL COMMENT '用户名',
  `password` varchar(100) NOT NULL COMMENT 'BCrypt 密码',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `nickname` varchar(50) DEFAULT NULL COMMENT '昵称',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像',
  `role` varchar(20) NOT NULL DEFAULT 'USER' COMMENT 'USER / ADMIN',
  `deleted` tinyint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `username` (`username`),
  UNIQUE KEY `phone` (`phone`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` (`id`, `username`, `password`, `phone`, `nickname`, `avatar`, `role`, `deleted`, `created_at`, `updated_at`) VALUES (1,'admin','$2a$10$Ry4BHY7TBXLjjlT0YemBOOrbdPUb.rMAFWyR89NsBN8uMQKuzY5JS','13800000000','店长',NULL,'ADMIN',0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
INSERT INTO `users` (`id`, `username`, `password`, `phone`, `nickname`, `avatar`, `role`, `deleted`, `created_at`, `updated_at`) VALUES (2,'zhangsan','$2a$10$Ry4BHY7TBXLjjlT0YemBOOrbdPUb.rMAFWyR89NsBN8uMQKuzY5JS','13900000001','张三',NULL,'USER',0,'2026-12-26 16:44:52','2026-12-26 16:44:52');
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;


--
-- Table structure for table `try_on_tasks`
--

DROP TABLE IF EXISTS `try_on_tasks`;
CREATE TABLE `try_on_tasks` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `product_id` bigint NOT NULL,
  `person_image_url` varchar(500) NOT NULL COMMENT '用户上传的人像图 URL',
  `cloth_image_url` varchar(500) DEFAULT NULL COMMENT '商品服饰图 URL',
  `cloth_type` varchar(40) DEFAULT NULL COMMENT 'AiTryOn 品类：tops/outwear/bottoms/dresses/shoes/hats/bags',
  `status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/RUNNING/SUCCESS/FAILED',
  `result_image_url` varchar(500) DEFAULT NULL COMMENT '试穿结果图 URL',
  `provider` varchar(30) NOT NULL DEFAULT 'mock' COMMENT 'mock / aliyun_aidge',
  `cost` decimal(10,2) DEFAULT NULL COMMENT '本次调用费用(元)',
  `error_msg` varchar(500) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `expires_at` datetime DEFAULT NULL COMMENT '到期清理时间',
  PRIMARY KEY (`id`),
  KEY `idx_tryon_user` (`user_id`),
  KEY `idx_tryon_product` (`product_id`),
  KEY `idx_tryon_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='一键试穿任务';

--
-- AI 问答相关表：会话 / 消息 / 知识库 / 反馈
--

DROP TABLE IF EXISTS `ai_conversations`;
CREATE TABLE `ai_conversations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `title` varchar(200) NOT NULL DEFAULT '新对话',
  `product_id` bigint DEFAULT NULL COMMENT '从商品详情页进入时的商品上下文',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ai_conv_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 问答会话';

DROP TABLE IF EXISTS `ai_messages`;
CREATE TABLE `ai_messages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `conversation_id` bigint NOT NULL,
  `role` varchar(20) NOT NULL COMMENT 'user / assistant',
  `content` text NOT NULL,
  `tokens_in` int DEFAULT NULL,
  `tokens_out` int DEFAULT NULL,
  `model` varchar(60) DEFAULT NULL,
  `latency_ms` int DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ai_msg_conv` (`conversation_id`),
  KEY `idx_ai_msg_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 问答消息';

DROP TABLE IF EXISTS `ai_knowledge`;
CREATE TABLE `ai_knowledge` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `type` varchar(30) NOT NULL DEFAULT 'faq' COMMENT 'faq / guide / size',
  `title` varchar(120) NOT NULL,
  `content` text NOT NULL,
  `keywords` varchar(255) DEFAULT NULL COMMENT '逗号分隔关键词',
  `enabled` tinyint NOT NULL DEFAULT 1,
  `sort` int NOT NULL DEFAULT 0,
  `updated_by` bigint DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ai_knowledge_enabled` (`enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 知识库（FAQ/说明）';

DROP TABLE IF EXISTS `ai_feedback`;
CREATE TABLE `ai_feedback` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `message_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `rating` tinyint NOT NULL COMMENT '1 有用 / -1 没用',
  `reason` varchar(255) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ai_feedback` (`message_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 回答反馈';

INSERT INTO `ai_knowledge` (`type`, `title`, `content`, `keywords`, `enabled`, `sort`) VALUES
('faq','配送与运费','全场满 199 元包邮；未满 199 元订单在结算时计算运费。付款后 48 小时内发货，全国主要城市 2-4 天送达。','运费,包邮,配送,多久到,几天到,发货,物流',1,1),
('faq','退换货政策','支持 7 天无理由退换：商品吊牌完好、不影响二次销售。非质量问题退回运费由买家承担。换货请先确认尺码后寄回。','退货,换货,退换,无理由,七天,7天',1,2),
('faq','尺码怎么选','每个商品详情页都有尺码表。建议按身高体重对照选择；不确定时可以把身高、体重和偏好的版型告诉 AI 助手，帮你推荐。','尺码,多大,码数,身高,体重,尺码表,几码',1,3),
('faq','支付方式','演示商城支持模拟支付：下单后在订单页确认支付即可（当前项目未开放真实支付通道）。','支付,付款,怎么付,支付宝,微信,银行卡',1,4),
('faq','优惠活动','注册即享首单立减 20% 专属优惠；新品上新与满减活动以首页公告和商品详情页为准。','优惠,折扣,立减,活动,满减,新人,20%',1,5),
('faq','一键试穿怎么用','进入任意商品详情页，点击「一键试穿」上传正面清晰人像照，AI 会生成试穿效果供参考；结果仅作预览，7 天后自动清理。','试穿,一键试穿,虚拟试穿,试衣',1,6),
('guide','面料与洗护建议','纯棉/针织类建议 30℃ 以下冷水轻柔机洗或手洗，避免暴晒；牛仔类反面清洗减少掉色；外套类按水洗标干洗或手洗。','洗,洗护,面料,缩水,保养,机洗',1,7);

--
-- 商品评价表
--

DROP TABLE IF EXISTS `product_reviews`;
CREATE TABLE `product_reviews` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `product_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `rating` tinyint NOT NULL COMMENT '1-5 星',
  `content` varchar(1000) NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_user_product` (`user_id`, `product_id`),
  KEY `idx_review_product` (`product_id`),
  KEY `idx_review_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品评价';

SET FOREIGN_KEY_CHECKS = 1;
