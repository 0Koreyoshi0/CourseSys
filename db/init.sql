-- ============================================================
-- 高校选课系统 · 数据库初始化脚本
-- 适用：MySQL 8.0+
-- 执行：mysql -u root -p < init.sql
--
-- 重复执行说明：
--   CREATE DATABASE IF NOT EXISTS / CREATE TABLE IF NOT EXISTS 均可重复执行；
--   INSERT 使用 ON DUPLICATE KEY UPDATE，重复执行会把实验数据恢复到统一值，
--   不会产生重复行，也不会影响库中其他表。
-- ============================================================

CREATE DATABASE IF NOT EXISTS course_system
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;

USE course_system;

-- ------------------------------------------------------------
-- 学生账号表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS student (
  student_id   VARCHAR(20)  NOT NULL COMMENT '学号',
  student_name VARCHAR(50)  NOT NULL COMMENT '姓名',
  password     VARCHAR(64)  NOT NULL COMMENT '实验用明文密码（仅教学简化）',
  PRIMARY KEY (student_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci;

-- ------------------------------------------------------------
-- 课程表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS course (
  course_id    VARCHAR(10)  NOT NULL COMMENT '课程编号',
  course_name  VARCHAR(100) NOT NULL COMMENT '课程名称',
  teacher_name VARCHAR(50)  NOT NULL COMMENT '教师姓名',
  credits      INT          NOT NULL COMMENT '学分',
  capacity     INT          NOT NULL COMMENT '课程容量',
  remaining    INT          NOT NULL COMMENT '剩余名额',
  PRIMARY KEY (course_id),
  CONSTRAINT chk_course_remaining CHECK (remaining >= 0 AND remaining <= capacity)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci;

-- ------------------------------------------------------------
-- 统一实验数据（指南 6.2，所有学生完全一致）
-- ------------------------------------------------------------
INSERT INTO student (student_id, student_name, password) VALUES
  ('20260001', '张三', 'demo123'),
  ('20260002', '李四', 'demo456')
AS new
ON DUPLICATE KEY UPDATE
  student_name = new.student_name,
  password     = new.password;

INSERT INTO course (course_id, course_name, teacher_name, credits, capacity, remaining) VALUES
  ('CS001', 'Web应用开发', '王老师', 3, 40, 15),
  ('CS002', '计算机网络',  '李老师', 4, 50,  8),
  ('CS003', '数据库原理',  '张老师', 3, 40,  0),
  ('CS004', '操作系统',    '刘老师', 4, 60, 20)
AS new
ON DUPLICATE KEY UPDATE
  course_name  = new.course_name,
  teacher_name = new.teacher_name,
  credits      = new.credits,
  capacity     = new.capacity,
  remaining    = new.remaining;

-- ------------------------------------------------------------
-- 应用专用账号（避免用 root 运行 Web 应用）
-- 密码请自行修改后执行，不要提交真实密码到仓库
-- ------------------------------------------------------------
CREATE USER IF NOT EXISTS 'course_app'@'localhost' IDENTIFIED BY 'CHANGE_ME';
GRANT SELECT ON course_system.* TO 'course_app'@'localhost';
FLUSH PRIVILEGES;
