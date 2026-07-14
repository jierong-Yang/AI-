-- ----------------------------
-- Schema for Student Grade Management System
-- Database: sgms_db
-- ----------------------------
DROP DATABASE IF EXISTS sgms_db;
CREATE DATABASE sgms_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE sgms_db;

-- ----------------------------
-- Table structure for sys_user
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` varchar(50) NOT NULL COMMENT '用户名',
  `password` varchar(100) NOT NULL COMMENT '密码(BCrypt加密)',
  `role` varchar(20) NOT NULL COMMENT '角色: ADMIN, TEACHER, STUDENT',
  `name` varchar(50) DEFAULT NULL COMMENT '真实姓名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- ----------------------------
-- Table structure for student
-- ----------------------------
DROP TABLE IF EXISTS `student`;
CREATE TABLE `student` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `student_no` varchar(20) NOT NULL COMMENT '学号',
  `name` varchar(50) NOT NULL COMMENT '姓名',
  `gender` tinyint DEFAULT 1 COMMENT '性别 1:男 2:女',
  `age` int DEFAULT NULL COMMENT '年龄',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `class_name` varchar(50) DEFAULT NULL COMMENT '班级名称',
  `user_id` bigint DEFAULT NULL COMMENT '关联的用户ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_student_no` (`student_no`),
  KEY `idx_class_name` (`class_name`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生信息表';

-- ----------------------------
-- Table structure for course
-- ----------------------------
DROP TABLE IF EXISTS `course`;
CREATE TABLE `course` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `course_no` varchar(20) NOT NULL COMMENT '课程编号',
  `name` varchar(50) NOT NULL COMMENT '课程名称',
  `teacher_name` varchar(50) DEFAULT NULL COMMENT '任课教师',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_course_no` (`course_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程信息表';

-- ----------------------------
-- Table structure for grade
-- ----------------------------
DROP TABLE IF EXISTS `grade`;
CREATE TABLE `grade` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `student_id` bigint NOT NULL COMMENT '学生ID',
  `course_id` bigint NOT NULL COMMENT '课程ID',
  `score` decimal(5,2) NOT NULL COMMENT '成绩',
  `exam_date` date DEFAULT NULL COMMENT '考试日期',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stu_course` (`student_id`, `course_id`),
  KEY `idx_course_id` (`course_id`),
  CONSTRAINT `fk_grade_student` FOREIGN KEY (`student_id`) REFERENCES `student` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_grade_course` FOREIGN KEY (`course_id`) REFERENCES `course` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成绩记录表';

-- ----------------------------
-- Table structure for ai_memory
-- ----------------------------
DROP TABLE IF EXISTS `ai_memory`;
CREATE TABLE `ai_memory` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role` varchar(20) DEFAULT NULL COMMENT '角色',
  `type` varchar(20) NOT NULL COMMENT '类型: user/assistant/system',
  `content` text NOT NULL COMMENT '内容',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_ai_memory_user_id` (`user_id`),
  KEY `idx_ai_memory_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI记忆表';

-- ----------------------------
-- Table structure for ai_knowledge
-- ----------------------------
DROP TABLE IF EXISTS `ai_knowledge`;
CREATE TABLE `ai_knowledge` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `title` varchar(200) DEFAULT NULL COMMENT '标题',
  `source` varchar(200) DEFAULT NULL COMMENT '来源',
  `content` longtext NOT NULL COMMENT '内容',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_ai_knowledge_title` (`title`),
  KEY `idx_ai_knowledge_source` (`source`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI知识库表';

-- ----------------------------
-- Initial Data
-- Password is '123456' encrypted with BCrypt
-- ----------------------------
INSERT INTO `sys_user` (`username`, `password`, `role`, `name`) VALUES 
('admin', '$2a$10$NfNgZN6KFSVTPvYgrdFoQul8tuV7WegIBRCd0tQ.0SFERUapjwlh2', 'ADMIN', '超级管理员'),
('teacher', '$2a$10$NfNgZN6KFSVTPvYgrdFoQul8tuV7WegIBRCd0tQ.0SFERUapjwlh2', 'TEACHER', '张老师'),
('student', '$2a$10$NfNgZN6KFSVTPvYgrdFoQul8tuV7WegIBRCd0tQ.0SFERUapjwlh2', 'STUDENT', '李同学');

INSERT INTO `student` (`student_no`, `name`, `gender`, `age`, `phone`, `class_name`, `user_id`) VALUES
('S2024001', '李同学', 1, 20, '13800138000', '计算机1班', 3),
('S2024002', '王小明', 1, 21, '13900139000', '计算机1班', NULL),
('S2024003', '赵小红', 2, 19, '13700137000', '计算机2班', NULL);

INSERT INTO `course` (`course_no`, `name`, `teacher_name`) VALUES
('C1001', 'Java程序设计', '张老师'),
('C1002', '数据结构', '王教授'),
('C1003', '计算机网络', '李博士');

INSERT INTO `grade` (`student_id`, `course_id`, `score`, `exam_date`) VALUES
(1, 1, 95.0, '2024-01-10'),
(1, 2, 88.5, '2024-01-12'),
(2, 1, 78.0, '2024-01-10');
