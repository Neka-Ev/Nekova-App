-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- 主机： 127.0.0.1
-- 生成日期： 2026-04-16 12:23:28
-- 服务器版本： 10.4.32-MariaDB
-- PHP 版本： 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- 数据库： `it_web_db`
--

-- --------------------------------------------------------

--
-- 表的结构 `ai_conversations`
--

CREATE TABLE `ai_conversations` (
  `id` bigint(20) NOT NULL COMMENT '会话ID',
  `user_id` bigint(20) NOT NULL COMMENT '关联用户ID',
  `title` varchar(100) DEFAULT '新对话' COMMENT '会话标题 (可由AI自动总结生成)',
  `is_deleted` tinyint(1) DEFAULT 0 COMMENT '逻辑删除标记 0:正常 1:删除',
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI对话会话表';

-- --------------------------------------------------------

--
-- 表的结构 `ai_messages`
--

CREATE TABLE `ai_messages` (
  `id` bigint(20) NOT NULL COMMENT '消息ID',
  `conversation_id` bigint(20) NOT NULL COMMENT '所属会话ID',
  `sender_role` varchar(20) NOT NULL COMMENT '消息发送者角色: USER, ASSISTANT',
  `content` text NOT NULL COMMENT '消息内容 (建议使用TEXT或LONGTEXT存储长文本)',
  `created_at` timestamp NOT NULL DEFAULT current_timestamp() COMMENT '发送时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI详细消息记录表';

-- --------------------------------------------------------

--
-- 表的结构 `analytics_agg_checkpoint`
--

CREATE TABLE `analytics_agg_checkpoint` (
  `job_name` varchar(64) NOT NULL,
  `last_aggregated_id` bigint(20) NOT NULL,
  `updated_at` datetime(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `comments`
--

CREATE TABLE `comments` (
  `id` bigint(20) NOT NULL,
  `content` text NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `like_count` int(11) DEFAULT 0,
  `author_id` bigint(20) NOT NULL,
  `parent_comment_id` bigint(20) DEFAULT NULL,
  `post_id` bigint(20) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- 表的结构 `developer_abilities`
--

CREATE TABLE `developer_abilities` (
  `id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `coding` int(11) NOT NULL DEFAULT 0,
  `ai` int(11) NOT NULL DEFAULT 0,
  `system_design` int(11) NOT NULL DEFAULT 0,
  `theory` int(11) NOT NULL DEFAULT 0,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `developer_profiles`
--

CREATE TABLE `developer_profiles` (
  `id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `level` int(11) NOT NULL DEFAULT 1,
  `total_xp` int(11) NOT NULL DEFAULT 0,
  `current_level_xp` int(11) NOT NULL DEFAULT 0,
  `next_level_xp` int(11) NOT NULL DEFAULT 100,
  `max_level` int(11) NOT NULL DEFAULT 60,
  `rule_version` varchar(255) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `knowledge_playgrounds`
--

CREATE TABLE `knowledge_playgrounds` (
  `id` bigint(20) NOT NULL,
  `knowledge_key` varchar(255) NOT NULL,
  `skill_id` bigint(20) DEFAULT NULL,
  `title` varchar(255) NOT NULL,
  `description` text DEFAULT NULL,
  `source_type` varchar(255) NOT NULL,
  `source_generated_by` varchar(255) NOT NULL,
  `source_files_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`source_files_json`)),
  `source_documents_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`source_documents_json`)),
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `knowledge_questions`
--

CREATE TABLE `knowledge_questions` (
  `id` bigint(20) NOT NULL,
  `knowledge_id` bigint(20) NOT NULL,
  `question_no` int(11) NOT NULL,
  `question_type` varchar(255) NOT NULL,
  `title` varchar(255) NOT NULL,
  `description` text DEFAULT NULL,
  `options_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`options_json`)),
  `answer_key_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`answer_key_json`)),
  `code_template` text DEFAULT NULL,
  `code_language` varchar(255) DEFAULT NULL,
  `rubric_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`rubric_json`)),
  `rubric_hint` varchar(255) DEFAULT NULL,
  `points` decimal(6,2) NOT NULL DEFAULT 1.00,
  `is_required` tinyint(1) NOT NULL DEFAULT 1,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `knowledge_question_references`
--

CREATE TABLE `knowledge_question_references` (
  `id` bigint(20) NOT NULL,
  `question_id` bigint(20) NOT NULL,
  `ref_no` int(11) NOT NULL,
  `title` varchar(255) DEFAULT NULL,
  `file_path` varchar(255) DEFAULT NULL,
  `anchor` varchar(255) DEFAULT NULL,
  `line_start` int(11) DEFAULT NULL,
  `line_end` int(11) DEFAULT NULL,
  `snippet` text DEFAULT NULL,
  `source_url` varchar(255) DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `posts`
--

CREATE TABLE `posts` (
  `id` bigint(20) NOT NULL,
  `comment_count` int(11) DEFAULT 0,
  `content` longtext NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `like_count` int(11) DEFAULT 0,
  `title` varchar(255) NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `view_count` int(11) DEFAULT 0,
  `author_id` bigint(20) NOT NULL,
  `image_urls_json` longtext DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- 表的结构 `post_collections`
--

CREATE TABLE `post_collections` (
  `id` bigint(20) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `post_id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `post_likes`
--

CREATE TABLE `post_likes` (
  `id` bigint(20) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `post_id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `private_messages`
--

CREATE TABLE `private_messages` (
  `id` bigint(20) NOT NULL,
  `content` text NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `receiver_id` bigint(20) NOT NULL,
  `sender_id` bigint(20) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- 表的结构 `projects`
--

CREATE TABLE `projects` (
  `id` bigint(20) NOT NULL,
  `project_key` varchar(255) NOT NULL,
  `skill_id` bigint(20) DEFAULT NULL,
  `name` varchar(255) NOT NULL,
  `difficulty` int(11) NOT NULL,
  `description` text DEFAULT NULL,
  `demo_type` varchar(255) NOT NULL,
  `tags_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`tags_json`)),
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

--
-- 转存表中的数据 `projects`
--

INSERT INTO `projects` (`id`, `project_key`, `skill_id`, `name`, `difficulty`, `description`, `demo_type`, `tags_json`, `is_active`, `created_at`, `updated_at`) VALUES
(1, 'python', 1, 'Python 知识训练副本', 1, NULL, 'none', '[\"Python\",\"Knowledge\",\"Training\"]', 1, '2026-03-26 11:35:50', '2026-03-26 11:35:50'),
(2, 'fastapi', 2, 'FastAPI 知识训练副本', 2, NULL, 'fastapi', '[\"FastAPI\",\"Knowledge\",\"Training\"]', 1, '2026-03-26 11:35:50', '2026-03-26 14:37:02'),
(3, 'rag', 3, 'RAG 知识训练副本', 3, NULL, 'rag', '[\"RAG\",\"Knowledge\",\"Training\"]', 1, '2026-03-26 11:35:50', '2026-03-26 14:37:16'),
(4, 'agent', 4, 'Agent 知识训练副本', 3, NULL, 'agent', '[\"Agent\",\"Knowledge\",\"Training\"]', 1, '2026-03-26 11:35:50', '2026-03-26 14:37:29');

-- --------------------------------------------------------

--
-- 表的结构 `project_steps`
--

CREATE TABLE `project_steps` (
  `id` bigint(20) NOT NULL,
  `project_id` bigint(20) NOT NULL,
  `step_no` int(11) NOT NULL,
  `title` varchar(150) NOT NULL,
  `step_type` enum('decision','ordering','system_design','api_check') NOT NULL,
  `description` text DEFAULT NULL,
  `payload_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`payload_json`)),
  `correct_answer_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`correct_answer_json`)),
  `prerequisite_state` varchar(255) DEFAULT NULL,
  `transition_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`transition_json`)),
  `reward_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`reward_json`)),
  `is_required` tinyint(1) NOT NULL DEFAULT 1,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `reward_ledger`
--

CREATE TABLE `reward_ledger` (
  `id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `source_type` varchar(255) NOT NULL,
  `source_id` varchar(255) NOT NULL,
  `reward_payload_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL CHECK (json_valid(`reward_payload_json`)),
  `idempotency_key` varchar(255) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `skill_dependencies`
--

CREATE TABLE `skill_dependencies` (
  `id` bigint(20) NOT NULL,
  `skill_id` bigint(20) NOT NULL,
  `depends_on_skill_id` bigint(20) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

--
-- 转存表中的数据 `skill_dependencies`
--

INSERT INTO `skill_dependencies` (`id`, `skill_id`, `depends_on_skill_id`, `created_at`) VALUES
(1, 2, 1, '2026-03-26 11:35:50'),
(2, 3, 2, '2026-03-26 11:35:50'),
(3, 4, 2, '2026-03-26 11:35:50');

-- --------------------------------------------------------

--
-- 表的结构 `skill_nodes`
--

CREATE TABLE `skill_nodes` (
  `id` bigint(20) NOT NULL,
  `skill_key` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `level_rank` int(11) NOT NULL DEFAULT 1,
  `description` text DEFAULT NULL,
  `unlock_condition_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`unlock_condition_json`)),
  `ability_weight_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`ability_weight_json`)),
  `resources_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`resources_json`)),
  `pos_x` int(11) DEFAULT NULL,
  `pos_y` int(11) DEFAULT NULL,
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- 转存表中的数据 `skill_nodes`
--

INSERT INTO `skill_nodes` (`id`, `skill_key`, `name`, `level_rank`, `description`, `unlock_condition_json`, `ability_weight_json`, `resources_json`, `pos_x`, `pos_y`, `is_active`, `created_at`, `updated_at`) VALUES
(1, 'python', 'Python', 1, 'Python 基础语法与工程实践。', '{}', '{\"coding\":0.6,\"theory\":0.4}', '[]', 12, 25, 1, '2026-03-26 11:35:50', '2026-04-04 06:46:46'),
(2, 'fastapi', 'FastAPI', 2, '后端接口开发与联调流程。', '{\"coding\":20}', '{\"coding\":0.5,\"system\":0.3,\"ai\":0.2}', '[]', 34, 25, 1, '2026-03-26 11:35:50', '2026-04-04 06:46:46'),
(3, 'rag', 'RAG', 3, '检索增强生成流程与文档问答。', '{\"ai\":25}', '{\"ai\":0.5,\"system\":0.3,\"theory\":0.2}', '[]', 56, 37, 1, '2026-03-26 11:35:50', '2026-04-04 06:46:46'),
(4, 'agent', 'Agent', 3, 'Agent 任务编排与工具调用。', '{\"ai\":30,\"coding\":25}', '{\"ai\":0.4,\"coding\":0.3,\"system\":0.3}', '[]', 56, 15, 1, '2026-03-26 11:35:50', '2026-04-04 06:46:46');

-- --------------------------------------------------------

--
-- 表的结构 `users`
--

CREATE TABLE `users` (
  `id` bigint(20) NOT NULL COMMENT '用户主键ID',
  `email` varchar(255) DEFAULT NULL COMMENT '邮箱 (唯一，登录用)',
  `password_hash` varchar(255) DEFAULT NULL COMMENT '加密后的密码 (BCrypt加密，OAuth用户可为空)',
  `nickname` varchar(255) NOT NULL,
  `avatar_url` longtext DEFAULT NULL,
  `cover_url` longtext DEFAULT NULL COMMENT '头图URL或Base64',
  `bio` varchar(1000) DEFAULT NULL COMMENT '个人简介',
  `location` varchar(64) DEFAULT NULL COMMENT '居住地',
  `industry` varchar(64) DEFAULT NULL COMMENT '所在行业',
  `education` varchar(128) DEFAULT NULL COMMENT '教育经历',
  `ip_address` varchar(64) DEFAULT NULL COMMENT '最近访问IP',
  `github_id` varchar(255) DEFAULT NULL,
  `role` varchar(20) NOT NULL DEFAULT 'LEARNER' COMMENT '用户身份: LEARNER(学习者), DEVELOPER(开发者), RESEARCHER(研究者)',
  `created_at` timestamp NOT NULL DEFAULT current_timestamp() COMMENT '注册时间',
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp() COMMENT '更新时间',
  `ip_location` varchar(64) DEFAULT NULL,
  `github_profile_url` varchar(500) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户信息表';

-- --------------------------------------------------------

--
-- 表的结构 `user_behavior_daily_stats`
--

CREATE TABLE `user_behavior_daily_stats` (
  `id` bigint(20) NOT NULL,
  `comment_count` int(11) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `like_count` int(11) NOT NULL,
  `login_count` int(11) NOT NULL,
  `online_seconds` int(11) NOT NULL,
  `post_count` int(11) NOT NULL,
  `stat_date` date NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `user_id` bigint(20) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `user_behavior_events`
--

CREATE TABLE `user_behavior_events` (
  `id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `session_id` varchar(64) DEFAULT NULL,
  `event_name` varchar(64) NOT NULL,
  `page_path` varchar(255) DEFAULT NULL,
  `duration_seconds` int(11) NOT NULL DEFAULT 0,
  `event_time` datetime NOT NULL,
  `event_date` date NOT NULL,
  `props_json` longtext DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- 表的结构 `user_follows`
--

CREATE TABLE `user_follows` (
  `id` bigint(20) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `follower_id` bigint(20) NOT NULL,
  `following_id` bigint(20) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `user_knowledge_answers`
--

CREATE TABLE `user_knowledge_answers` (
  `id` bigint(20) NOT NULL,
  `session_id` bigint(20) NOT NULL,
  `question_id` bigint(20) NOT NULL,
  `answer_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`answer_json`)),
  `is_correct` tinyint(1) DEFAULT NULL,
  `score` decimal(38,2) DEFAULT NULL,
  `feedback` text DEFAULT NULL,
  `suggestions_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`suggestions_json`)),
  `evaluation_meta_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`evaluation_meta_json`)),
  `evaluated_at` timestamp NULL DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `user_knowledge_sessions`
--

CREATE TABLE `user_knowledge_sessions` (
  `id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `knowledge_id` bigint(20) NOT NULL,
  `status` varchar(255) NOT NULL,
  `current_question_no` int(11) DEFAULT NULL,
  `score` decimal(38,2) NOT NULL,
  `passed_count` int(11) NOT NULL DEFAULT 0,
  `total_count` int(11) NOT NULL DEFAULT 0,
  `started_at` timestamp NULL DEFAULT NULL,
  `submitted_at` timestamp NULL DEFAULT NULL,
  `evaluated_at` timestamp NULL DEFAULT NULL,
  `last_interacted_at` timestamp NULL DEFAULT NULL,
  `rule_version` varchar(255) DEFAULT NULL,
  `session_state_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`session_state_json`)),
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `user_project_sessions`
--

CREATE TABLE `user_project_sessions` (
  `id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `project_id` bigint(20) NOT NULL,
  `status` varchar(255) NOT NULL,
  `current_step_no` int(11) DEFAULT NULL,
  `score` decimal(38,2) NOT NULL,
  `started_at` timestamp NULL DEFAULT NULL,
  `submitted_at` timestamp NULL DEFAULT NULL,
  `last_interacted_at` timestamp NULL DEFAULT NULL,
  `session_state_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`session_state_json`)),
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `user_project_step_attempts`
--

CREATE TABLE `user_project_step_attempts` (
  `id` bigint(20) NOT NULL,
  `session_id` bigint(20) NOT NULL,
  `step_id` bigint(20) NOT NULL,
  `attempt_no` int(11) NOT NULL,
  `answer_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`answer_json`)),
  `passed` tinyint(1) NOT NULL DEFAULT 0,
  `reward_applied` tinyint(1) NOT NULL DEFAULT 0,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `user_skill_progress`
--

CREATE TABLE `user_skill_progress` (
  `id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `skill_id` bigint(20) NOT NULL,
  `status` varchar(255) NOT NULL,
  `progress_percent` decimal(5,2) NOT NULL DEFAULT 0.00,
  `unlocked_at` timestamp NULL DEFAULT NULL,
  `completed_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_general_ci;

-- --------------------------------------------------------

--
-- 表的结构 `verification_codes`
--

CREATE TABLE `verification_codes` (
  `id` bigint(20) NOT NULL,
  `email` varchar(255) NOT NULL,
  `code` varchar(10) NOT NULL,
  `expires_at` datetime NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- 表的结构 `xp_logs`
--

CREATE TABLE `xp_logs` (
  `id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `change_amount` int(11) NOT NULL,
  `reason` varchar(255) DEFAULT NULL,
  `source_type` varchar(255) NOT NULL,
  `source_id` varchar(255) DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- 转储表的索引
--

--
-- 表的索引 `ai_conversations`
--
ALTER TABLE `ai_conversations`
  ADD PRIMARY KEY (`id`),
  ADD KEY `user_id` (`user_id`);

--
-- 表的索引 `ai_messages`
--
ALTER TABLE `ai_messages`
  ADD PRIMARY KEY (`id`),
  ADD KEY `conversation_id` (`conversation_id`);

--
-- 表的索引 `analytics_agg_checkpoint`
--
ALTER TABLE `analytics_agg_checkpoint`
  ADD PRIMARY KEY (`job_name`);

--
-- 表的索引 `comments`
--
ALTER TABLE `comments`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FKn2na60ukhs76ibtpt9burkm27` (`author_id`),
  ADD KEY `FK7h839m3lkvhbyv3bcdv7sm4fj` (`parent_comment_id`),
  ADD KEY `FKh4c7lvsc298whoyd4w9ta25cr` (`post_id`);

--
-- 表的索引 `developer_abilities`
--
ALTER TABLE `developer_abilities`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_developer_abilities_user` (`user_id`);

--
-- 表的索引 `developer_profiles`
--
ALTER TABLE `developer_profiles`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_developer_profiles_user` (`user_id`);

--
-- 表的索引 `knowledge_playgrounds`
--
ALTER TABLE `knowledge_playgrounds`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_knowledge_playgrounds_key` (`knowledge_key`),
  ADD KEY `idx_knowledge_playgrounds_skill` (`skill_id`),
  ADD KEY `idx_knowledge_playgrounds_active` (`is_active`);

--
-- 表的索引 `knowledge_questions`
--
ALTER TABLE `knowledge_questions`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_knowledge_questions_knowledge_no` (`knowledge_id`,`question_no`),
  ADD KEY `idx_knowledge_questions_type` (`question_type`);

--
-- 表的索引 `knowledge_question_references`
--
ALTER TABLE `knowledge_question_references`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_knowledge_question_references_q_ref` (`question_id`,`ref_no`),
  ADD KEY `idx_knowledge_question_references_question` (`question_id`);

--
-- 表的索引 `posts`
--
ALTER TABLE `posts`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FK6xvn0811tkyo3nfjk2xvqx6ns` (`author_id`);

--
-- 表的索引 `post_collections`
--
ALTER TABLE `post_collections`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `UKoyq3m8nr4l3f007odj9r9matc` (`user_id`,`post_id`),
  ADD KEY `FK9j3flfovcrqn52ie2x8wquyr1` (`post_id`);

--
-- 表的索引 `post_likes`
--
ALTER TABLE `post_likes`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `UK5l2rj28vw5oj6f7ox746grokg` (`user_id`,`post_id`),
  ADD KEY `FKa5wxsgl4doibhbed9gm7ikie2` (`post_id`);

--
-- 表的索引 `private_messages`
--
ALTER TABLE `private_messages`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FKohfx6x8sqhg2mehdc6pnadejw` (`receiver_id`),
  ADD KEY `FK1kix63i73ln942n697wudh9sj` (`sender_id`);

--
-- 表的索引 `projects`
--
ALTER TABLE `projects`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_projects_key` (`project_key`),
  ADD KEY `idx_projects_skill` (`skill_id`),
  ADD KEY `idx_projects_difficulty` (`difficulty`),
  ADD KEY `idx_projects_active` (`is_active`);

--
-- 表的索引 `project_steps`
--
ALTER TABLE `project_steps`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_project_steps_project_step_no` (`project_id`,`step_no`),
  ADD KEY `idx_project_steps_project` (`project_id`),
  ADD KEY `idx_project_steps_type` (`step_type`);

--
-- 表的索引 `reward_ledger`
--
ALTER TABLE `reward_ledger`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_reward_ledger_idempotency` (`idempotency_key`),
  ADD KEY `idx_reward_ledger_user` (`user_id`),
  ADD KEY `idx_reward_ledger_source` (`source_type`,`source_id`);

--
-- 表的索引 `skill_dependencies`
--
ALTER TABLE `skill_dependencies`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_skill_dependencies_pair` (`skill_id`,`depends_on_skill_id`),
  ADD KEY `idx_skill_dependencies_skill` (`skill_id`),
  ADD KEY `idx_skill_dependencies_depends_on` (`depends_on_skill_id`);

--
-- 表的索引 `skill_nodes`
--
ALTER TABLE `skill_nodes`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_skill_nodes_key` (`skill_key`),
  ADD KEY `idx_skill_nodes_level_rank` (`level_rank`),
  ADD KEY `idx_skill_nodes_active` (`is_active`);

--
-- 表的索引 `users`
--
ALTER TABLE `users`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `email` (`email`),
  ADD UNIQUE KEY `github_id` (`github_id`);

--
-- 表的索引 `user_behavior_daily_stats`
--
ALTER TABLE `user_behavior_daily_stats`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_daily_user_date` (`user_id`,`stat_date`);

--
-- 表的索引 `user_behavior_events`
--
ALTER TABLE `user_behavior_events`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_behavior_user_event_date` (`user_id`,`event_name`,`event_date`),
  ADD KEY `idx_behavior_user_time` (`user_id`,`event_time`),
  ADD KEY `idx_behavior_session` (`session_id`);

--
-- 表的索引 `user_follows`
--
ALTER TABLE `user_follows`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `UKac5tvpn8oynln4njypmqycil3` (`follower_id`,`following_id`),
  ADD KEY `FKp1rxuw1ulwo6mu84qaajuttrk` (`following_id`);

--
-- 表的索引 `user_knowledge_answers`
--
ALTER TABLE `user_knowledge_answers`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_user_knowledge_answers_session_question` (`session_id`,`question_id`),
  ADD KEY `idx_user_knowledge_answers_session` (`session_id`),
  ADD KEY `idx_user_knowledge_answers_question` (`question_id`);

--
-- 表的索引 `user_knowledge_sessions`
--
ALTER TABLE `user_knowledge_sessions`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_user_knowledge_sessions_user` (`user_id`),
  ADD KEY `idx_user_knowledge_sessions_knowledge` (`knowledge_id`),
  ADD KEY `idx_user_knowledge_sessions_status` (`status`);

--
-- 表的索引 `user_project_sessions`
--
ALTER TABLE `user_project_sessions`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_user_project_sessions_user` (`user_id`),
  ADD KEY `idx_user_project_sessions_project` (`project_id`),
  ADD KEY `idx_user_project_sessions_status` (`status`);

--
-- 表的索引 `user_project_step_attempts`
--
ALTER TABLE `user_project_step_attempts`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_user_project_step_attempts_unique` (`session_id`,`step_id`,`attempt_no`),
  ADD KEY `idx_user_project_step_attempts_session` (`session_id`),
  ADD KEY `idx_user_project_step_attempts_step` (`step_id`);

--
-- 表的索引 `user_skill_progress`
--
ALTER TABLE `user_skill_progress`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_user_skill_progress_user_skill` (`user_id`,`skill_id`),
  ADD KEY `idx_user_skill_progress_user` (`user_id`),
  ADD KEY `idx_user_skill_progress_status` (`status`),
  ADD KEY `fk_user_skill_progress_skill` (`skill_id`);

--
-- 表的索引 `verification_codes`
--
ALTER TABLE `verification_codes`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `email` (`email`);

--
-- 表的索引 `xp_logs`
--
ALTER TABLE `xp_logs`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_xp_logs_user` (`user_id`),
  ADD KEY `idx_xp_logs_source` (`source_type`,`source_id`);

--
-- 在导出的表使用AUTO_INCREMENT
--

--
-- 使用表AUTO_INCREMENT `ai_conversations`
--
ALTER TABLE `ai_conversations`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '会话ID';

--
-- 使用表AUTO_INCREMENT `ai_messages`
--
ALTER TABLE `ai_messages`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '消息ID';

--
-- 使用表AUTO_INCREMENT `comments`
--
ALTER TABLE `comments`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `developer_abilities`
--
ALTER TABLE `developer_abilities`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `developer_profiles`
--
ALTER TABLE `developer_profiles`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `knowledge_playgrounds`
--
ALTER TABLE `knowledge_playgrounds`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `knowledge_questions`
--
ALTER TABLE `knowledge_questions`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `knowledge_question_references`
--
ALTER TABLE `knowledge_question_references`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `posts`
--
ALTER TABLE `posts`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `post_collections`
--
ALTER TABLE `post_collections`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `post_likes`
--
ALTER TABLE `post_likes`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `private_messages`
--
ALTER TABLE `private_messages`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `projects`
--
ALTER TABLE `projects`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- 使用表AUTO_INCREMENT `project_steps`
--
ALTER TABLE `project_steps`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `reward_ledger`
--
ALTER TABLE `reward_ledger`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `skill_dependencies`
--
ALTER TABLE `skill_dependencies`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=4;

--
-- 使用表AUTO_INCREMENT `skill_nodes`
--
ALTER TABLE `skill_nodes`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- 使用表AUTO_INCREMENT `users`
--
ALTER TABLE `users`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '用户主键ID';

--
-- 使用表AUTO_INCREMENT `user_behavior_daily_stats`
--
ALTER TABLE `user_behavior_daily_stats`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `user_behavior_events`
--
ALTER TABLE `user_behavior_events`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `user_follows`
--
ALTER TABLE `user_follows`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `user_knowledge_answers`
--
ALTER TABLE `user_knowledge_answers`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `user_knowledge_sessions`
--
ALTER TABLE `user_knowledge_sessions`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `user_project_sessions`
--
ALTER TABLE `user_project_sessions`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `user_project_step_attempts`
--
ALTER TABLE `user_project_step_attempts`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `user_skill_progress`
--
ALTER TABLE `user_skill_progress`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `verification_codes`
--
ALTER TABLE `verification_codes`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 使用表AUTO_INCREMENT `xp_logs`
--
ALTER TABLE `xp_logs`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- 限制导出的表
--

--
-- 限制表 `ai_conversations`
--
ALTER TABLE `ai_conversations`
  ADD CONSTRAINT `ai_conversations_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE;

--
-- 限制表 `ai_messages`
--
ALTER TABLE `ai_messages`
  ADD CONSTRAINT `ai_messages_ibfk_1` FOREIGN KEY (`conversation_id`) REFERENCES `ai_conversations` (`id`) ON DELETE CASCADE;

--
-- 限制表 `comments`
--
ALTER TABLE `comments`
  ADD CONSTRAINT `FK7h839m3lkvhbyv3bcdv7sm4fj` FOREIGN KEY (`parent_comment_id`) REFERENCES `comments` (`id`),
  ADD CONSTRAINT `FKh4c7lvsc298whoyd4w9ta25cr` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`),
  ADD CONSTRAINT `FKn2na60ukhs76ibtpt9burkm27` FOREIGN KEY (`author_id`) REFERENCES `users` (`id`);

--
-- 限制表 `developer_abilities`
--
ALTER TABLE `developer_abilities`
  ADD CONSTRAINT `fk_developer_abilities_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE;

--
-- 限制表 `developer_profiles`
--
ALTER TABLE `developer_profiles`
  ADD CONSTRAINT `fk_developer_profiles_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE;

--
-- 限制表 `knowledge_playgrounds`
--
ALTER TABLE `knowledge_playgrounds`
  ADD CONSTRAINT `fk_knowledge_playgrounds_skill` FOREIGN KEY (`skill_id`) REFERENCES `skill_nodes` (`id`) ON DELETE SET NULL;

--
-- 限制表 `knowledge_questions`
--
ALTER TABLE `knowledge_questions`
  ADD CONSTRAINT `fk_knowledge_questions_knowledge` FOREIGN KEY (`knowledge_id`) REFERENCES `knowledge_playgrounds` (`id`) ON DELETE CASCADE;

--
-- 限制表 `knowledge_question_references`
--
ALTER TABLE `knowledge_question_references`
  ADD CONSTRAINT `fk_knowledge_question_references_question` FOREIGN KEY (`question_id`) REFERENCES `knowledge_questions` (`id`) ON DELETE CASCADE;

--
-- 限制表 `posts`
--
ALTER TABLE `posts`
  ADD CONSTRAINT `FK6xvn0811tkyo3nfjk2xvqx6ns` FOREIGN KEY (`author_id`) REFERENCES `users` (`id`);

--
-- 限制表 `post_collections`
--
ALTER TABLE `post_collections`
  ADD CONSTRAINT `FK7q6u0br6n9ynauvagmldjh9ql` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  ADD CONSTRAINT `FK9j3flfovcrqn52ie2x8wquyr1` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`);

--
-- 限制表 `post_likes`
--
ALTER TABLE `post_likes`
  ADD CONSTRAINT `FKa5wxsgl4doibhbed9gm7ikie2` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`),
  ADD CONSTRAINT `FKkgau5n0nlewg6o9lr4yibqgxj` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);

--
-- 限制表 `private_messages`
--
ALTER TABLE `private_messages`
  ADD CONSTRAINT `FK1kix63i73ln942n697wudh9sj` FOREIGN KEY (`sender_id`) REFERENCES `users` (`id`),
  ADD CONSTRAINT `FKohfx6x8sqhg2mehdc6pnadejw` FOREIGN KEY (`receiver_id`) REFERENCES `users` (`id`);

--
-- 限制表 `projects`
--
ALTER TABLE `projects`
  ADD CONSTRAINT `fk_projects_skill` FOREIGN KEY (`skill_id`) REFERENCES `skill_nodes` (`id`) ON DELETE SET NULL;

--
-- 限制表 `project_steps`
--
ALTER TABLE `project_steps`
  ADD CONSTRAINT `fk_project_steps_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`) ON DELETE CASCADE;

--
-- 限制表 `reward_ledger`
--
ALTER TABLE `reward_ledger`
  ADD CONSTRAINT `fk_reward_ledger_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE;

--
-- 限制表 `skill_dependencies`
--
ALTER TABLE `skill_dependencies`
  ADD CONSTRAINT `fk_skill_dependencies_depends_on` FOREIGN KEY (`depends_on_skill_id`) REFERENCES `skill_nodes` (`id`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_skill_dependencies_skill` FOREIGN KEY (`skill_id`) REFERENCES `skill_nodes` (`id`) ON DELETE CASCADE;

--
-- 限制表 `user_behavior_events`
--
ALTER TABLE `user_behavior_events`
  ADD CONSTRAINT `fk_behavior_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE;

--
-- 限制表 `user_follows`
--
ALTER TABLE `user_follows`
  ADD CONSTRAINT `FKp1rxuw1ulwo6mu84qaajuttrk` FOREIGN KEY (`following_id`) REFERENCES `users` (`id`),
  ADD CONSTRAINT `FKqx9mu1fniaua5jfe1cdyspxdt` FOREIGN KEY (`follower_id`) REFERENCES `users` (`id`);

--
-- 限制表 `user_knowledge_answers`
--
ALTER TABLE `user_knowledge_answers`
  ADD CONSTRAINT `fk_user_knowledge_answers_question` FOREIGN KEY (`question_id`) REFERENCES `knowledge_questions` (`id`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_user_knowledge_answers_session` FOREIGN KEY (`session_id`) REFERENCES `user_knowledge_sessions` (`id`) ON DELETE CASCADE;

--
-- 限制表 `user_knowledge_sessions`
--
ALTER TABLE `user_knowledge_sessions`
  ADD CONSTRAINT `fk_user_knowledge_sessions_knowledge` FOREIGN KEY (`knowledge_id`) REFERENCES `knowledge_playgrounds` (`id`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_user_knowledge_sessions_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE;

--
-- 限制表 `user_project_sessions`
--
ALTER TABLE `user_project_sessions`
  ADD CONSTRAINT `fk_user_project_sessions_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_user_project_sessions_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE;

--
-- 限制表 `user_project_step_attempts`
--
ALTER TABLE `user_project_step_attempts`
  ADD CONSTRAINT `fk_user_project_step_attempts_session` FOREIGN KEY (`session_id`) REFERENCES `user_project_sessions` (`id`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_user_project_step_attempts_step` FOREIGN KEY (`step_id`) REFERENCES `project_steps` (`id`) ON DELETE CASCADE;

--
-- 限制表 `user_skill_progress`
--
ALTER TABLE `user_skill_progress`
  ADD CONSTRAINT `fk_user_skill_progress_skill` FOREIGN KEY (`skill_id`) REFERENCES `skill_nodes` (`id`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_user_skill_progress_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE;

--
-- 限制表 `xp_logs`
--
ALTER TABLE `xp_logs`
  ADD CONSTRAINT `fk_xp_logs_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
