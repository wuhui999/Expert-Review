SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS expert_review CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE expert_review;

-- 用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码(BCrypt)',
    real_name VARCHAR(50) DEFAULT '' COMMENT '真实姓名',
    email VARCHAR(100) DEFAULT '' COMMENT '邮箱',
    phone VARCHAR(20) DEFAULT '' COMMENT '手机号',
    avatar VARCHAR(255) DEFAULT '' COMMENT '头像URL',
    role VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '角色: ADMIN-管理员, EXPERT-专家, USER-普通用户',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0-禁用, 1-启用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username),
    INDEX idx_role (role),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- 项目表
CREATE TABLE IF NOT EXISTS review_project (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL COMMENT '项目名称',
    description TEXT COMMENT '项目描述',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT-草稿, ACTIVE-进行中, COMPLETED-已完成, ARCHIVED-已归档',
    start_time DATETIME COMMENT '开始时间',
    end_time DATETIME COMMENT '结束时间',
    create_user_id BIGINT COMMENT '创建人ID',
    is_template TINYINT NOT NULL DEFAULT 0 COMMENT '是否为模板: 0-否, 1-是',
    template_name VARCHAR(200) DEFAULT '' COMMENT '模板名称',
    total_score DECIMAL(10,2) DEFAULT 100.00 COMMENT '总分',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_status (status),
    INDEX idx_create_user (create_user_id),
    INDEX idx_template (is_template)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评审项目表';

-- 评分项配置表
CREATE TABLE IF NOT EXISTS score_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL COMMENT '项目ID',
    name VARCHAR(200) NOT NULL COMMENT '评分项名称',
    description VARCHAR(500) DEFAULT '' COMMENT '评分项描述',
    max_score DECIMAL(10,2) NOT NULL DEFAULT 10.00 COMMENT '最高分',
    weight DECIMAL(5,2) NOT NULL DEFAULT 1.00 COMMENT '权重',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_project (project_id),
    FOREIGN KEY (project_id) REFERENCES review_project(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评分项配置表';

-- 项目-专家关联表
CREATE TABLE IF NOT EXISTS project_expert (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL COMMENT '项目ID',
    expert_id BIGINT NOT NULL COMMENT '专家ID',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING-待评审, IN_PROGRESS-评审中, COMPLETED-已完成',
    assign_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',
    complete_time DATETIME COMMENT '完成时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_project_expert (project_id, expert_id),
    INDEX idx_expert (expert_id),
    INDEX idx_status (status),
    FOREIGN KEY (project_id) REFERENCES review_project(id) ON DELETE CASCADE,
    FOREIGN KEY (expert_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='项目专家关联表';

-- 评分记录表
CREATE TABLE IF NOT EXISTS score_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL COMMENT '项目ID',
    score_item_id BIGINT NOT NULL COMMENT '评分项ID',
    expert_id BIGINT NOT NULL COMMENT '专家ID',
    score DECIMAL(10,2) COMMENT '评分',
    comment VARCHAR(1000) DEFAULT '' COMMENT '评语',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT-草稿, SUBMITTED-已提交, APPROVED-已审核, REJECTED-已驳回',
    submit_time DATETIME COMMENT '提交时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_score (project_id, score_item_id, expert_id),
    INDEX idx_project (project_id),
    INDEX idx_expert (expert_id),
    INDEX idx_status (status),
    FOREIGN KEY (project_id) REFERENCES review_project(id) ON DELETE CASCADE,
    FOREIGN KEY (score_item_id) REFERENCES score_item(id) ON DELETE CASCADE,
    FOREIGN KEY (expert_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评分记录表';

-- 评分修改历史表
CREATE TABLE IF NOT EXISTS score_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    score_record_id BIGINT NOT NULL COMMENT '评分记录ID',
    old_score DECIMAL(10,2) COMMENT '原分数',
    new_score DECIMAL(10,2) COMMENT '新分数',
    old_comment VARCHAR(1000) DEFAULT '' COMMENT '原评语',
    new_comment VARCHAR(1000) DEFAULT '' COMMENT '新评语',
    change_reason VARCHAR(500) DEFAULT '' COMMENT '修改原因',
    operator_id BIGINT NOT NULL COMMENT '操作人ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_record (score_record_id),
    FOREIGN KEY (score_record_id) REFERENCES score_record(id) ON DELETE CASCADE,
    FOREIGN KEY (operator_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评分修改历史表';

-- 系统通知表
CREATE TABLE IF NOT EXISTS sys_notification (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '接收用户ID',
    title VARCHAR(200) NOT NULL COMMENT '通知标题',
    content VARCHAR(1000) NOT NULL COMMENT '通知内容',
    type VARCHAR(20) NOT NULL DEFAULT 'INFO' COMMENT '类型: INFO-信息, WARNING-警告, ERROR-异常',
    is_read TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读: 0-未读, 1-已读',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id),
    INDEX idx_read (is_read),
    FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统通知表';

-- ======================== 种子数据 ========================

-- 插入管理员 (密码将由DataInitializer在运行时用BCrypt重新加密)
INSERT INTO sys_user (username, password, real_name, email, phone, role, status) VALUES
('admin', '$2a$10$placeholder', '系统管理员', 'admin@example.com', '13800000001', 'ADMIN', 1),
('expert1', '$2a$10$placeholder', '张三教授', 'zhangsan@example.com', '13800000002', 'EXPERT', 1),
('expert2', '$2a$10$placeholder', '李四研究员', 'lisi@example.com', '13800000003', 'EXPERT', 1),
('expert3', '$2a$10$placeholder', '王五副教授', 'wangwu@example.com', '13800000004', 'EXPERT', 1),
('user1', '$2a$10$placeholder', '赵六', 'zhaoliu@example.com', '13800000005', 'USER', 1),
('user2', '$2a$10$placeholder', '钱七', 'qianqi@example.com', '13800000006', 'USER', 1);

-- 插入示例项目
INSERT INTO review_project (name, description, status, start_time, end_time, create_user_id, total_score) VALUES
('2024年度科研项目评审', '对2024年度提交的科研项目进行综合评审，评估项目的创新性、可行性和应用价值。', 'ACTIVE', '2024-01-15 09:00:00', '2024-06-30 18:00:00', 1, 100.00),
('国家自然科学基金项目评审', '评审国家自然科学基金申请项目，重点评估学术水平和研究方案。', 'ACTIVE', '2024-03-01 09:00:00', '2024-09-30 18:00:00', 1, 100.00),
('企业技术创新项目评审', '对企业提交的技术创新项目进行评审，关注技术可行性和市场前景。', 'DRAFT', '2024-05-01 09:00:00', '2024-12-31 18:00:00', 1, 100.00),
('教育教学改革项目评审', '评审教育教学改革项目申请，评估改革方案的科学性和创新性。', 'COMPLETED', '2023-09-01 09:00:00', '2024-01-31 18:00:00', 1, 100.00);

-- 插入项目模板
INSERT INTO review_project (name, description, status, create_user_id, is_template, template_name, total_score) VALUES
('科研项目评审模板', '通用科研项目评审模板，包含创新性、可行性、学术价值等评分维度。', 'DRAFT', 1, 1, '科研项目评审模板', 100.00),
('技术创新评审模板', '技术创新项目评审模板，侧重技术先进性和市场应用。', 'DRAFT', 1, 1, '技术创新评审模板', 100.00);

-- 评分项配置 - 项目1
INSERT INTO score_item (project_id, name, description, max_score, weight, sort_order) VALUES
(1, '创新性', '项目的创新程度和原创性', 25.00, 1.00, 1),
(1, '可行性', '技术路线和实施方案的可行性', 25.00, 1.00, 2),
(1, '学术价值', '学术研究价值和理论贡献', 25.00, 1.00, 3),
(1, '应用前景', '成果的应用价值和推广前景', 25.00, 1.00, 4);

-- 评分项配置 - 项目2
INSERT INTO score_item (project_id, name, description, max_score, weight, sort_order) VALUES
(2, '学术水平', '申请人的学术水平和研究基础', 20.00, 1.00, 1),
(2, '研究方案', '研究方案的科学性和合理性', 25.00, 1.00, 2),
(2, '创新性', '研究内容的创新性和前沿性', 25.00, 1.00, 3),
(2, '预期成果', '预期研究成果的质量和数量', 15.00, 1.00, 4),
(2, '经费预算', '经费预算的合理性', 15.00, 1.00, 5);

-- 评分项配置 - 项目4 (已完成)
INSERT INTO score_item (project_id, name, description, max_score, weight, sort_order) VALUES
(4, '改革方案', '改革方案的科学性和系统性', 30.00, 1.00, 1),
(4, '创新特色', '改革的创新点和特色', 30.00, 1.00, 2),
(4, '实施条件', '实施条件和保障措施', 20.00, 1.00, 3),
(4, '预期效果', '预期改革效果和推广价值', 20.00, 1.00, 4);

-- 评分项配置 - 模板1
INSERT INTO score_item (project_id, name, description, max_score, weight, sort_order) VALUES
(5, '创新性', '项目的创新程度', 25.00, 1.00, 1),
(5, '可行性', '技术方案的可行性', 25.00, 1.00, 2),
(5, '学术价值', '学术研究价值', 25.00, 1.00, 3),
(5, '应用前景', '应用推广前景', 25.00, 1.00, 4);

-- 评分项配置 - 模板2
INSERT INTO score_item (project_id, name, description, max_score, weight, sort_order) VALUES
(6, '技术先进性', '技术的先进程度', 30.00, 1.00, 1),
(6, '市场前景', '市场应用和商业价值', 25.00, 1.00, 2),
(6, '团队能力', '研发团队的技术实力', 20.00, 1.00, 3),
(6, '投资回报', '预期投资回报率', 25.00, 1.00, 4);

-- 分配专家到项目
INSERT INTO project_expert (project_id, expert_id, status) VALUES
(1, 2, 'COMPLETED'),
(1, 3, 'IN_PROGRESS'),
(1, 4, 'PENDING'),
(2, 2, 'IN_PROGRESS'),
(2, 3, 'PENDING'),
(4, 2, 'COMPLETED'),
(4, 3, 'COMPLETED');

-- 项目4的已完成评分记录
INSERT INTO score_record (project_id, score_item_id, expert_id, score, comment, status, submit_time) VALUES
(4, 11, 2, 27.00, '改革方案设计科学合理，系统性强。', 'APPROVED', '2024-01-10 14:30:00'),
(4, 12, 2, 25.00, '具有明显的创新特色，值得推广。', 'APPROVED', '2024-01-10 14:35:00'),
(4, 13, 2, 18.00, '实施条件基本具备，保障措施完善。', 'APPROVED', '2024-01-10 14:40:00'),
(4, 14, 2, 17.00, '预期效果良好，有较好的推广价值。', 'APPROVED', '2024-01-10 14:45:00'),
(4, 11, 3, 25.00, '方案整体设计较好，部分细节可再优化。', 'APPROVED', '2024-01-12 10:00:00'),
(4, 12, 3, 28.00, '创新点突出，具有鲜明特色。', 'APPROVED', '2024-01-12 10:05:00'),
(4, 13, 3, 16.00, '实施条件基本满足要求。', 'APPROVED', '2024-01-12 10:10:00'),
(4, 14, 3, 18.00, '预期效果评估合理，推广前景好。', 'APPROVED', '2024-01-12 10:15:00');

-- 项目1的部分评分记录 (expert1已完成)
INSERT INTO score_record (project_id, score_item_id, expert_id, score, comment, status, submit_time) VALUES
(1, 1, 2, 22.00, '项目创新性较强，研究思路新颖。', 'APPROVED', '2024-02-20 09:00:00'),
(1, 2, 2, 20.00, '技术路线基本可行，需注意风险控制。', 'APPROVED', '2024-02-20 09:10:00'),
(1, 3, 2, 23.00, '具有较高的学术研究价值。', 'APPROVED', '2024-02-20 09:15:00'),
(1, 4, 2, 21.00, '应用前景广阔，市场需求明确。', 'APPROVED', '2024-02-20 09:20:00');

-- 系统通知
INSERT INTO sys_notification (user_id, title, content, type, is_read) VALUES
(2, '新评审任务', '您已被分配到项目"2024年度科研项目评审"，请及时完成评审。', 'INFO', 1),
(3, '新评审任务', '您已被分配到项目"2024年度科研项目评审"，请及时完成评审。', 'INFO', 0),
(4, '新评审任务', '您已被分配到项目"2024年度科研项目评审"，请及时完成评审。', 'INFO', 0),
(2, '评审提醒', '项目"国家自然科学基金项目评审"即将截止，请尽快完成。', 'WARNING', 0),
(3, '评分已通过', '您在"教育教学改革项目评审"中的评分已通过审核。', 'INFO', 1);
