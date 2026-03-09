-- 确保编码
SET client_encoding = 'UTF8';

-- 1. 用户表 (users)
CREATE TABLE IF NOT EXISTS users (
                                     id BIGINT PRIMARY KEY, -- 🔥 改成 BIGINT
                                     username VARCHAR(50) NOT NULL UNIQUE,
                                     password VARCHAR(255) NOT NULL,
                                     nickname VARCHAR(50),
                                     avatar VARCHAR(500),
                                     role VARCHAR(20) DEFAULT 'USER',
                                     points INT DEFAULT 50,
                                     level INT DEFAULT 1,
                                     created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                     updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. 分类表 (categories) - 这个可以保留自增，因为分类很少变，且预置数据方便
CREATE TABLE IF NOT EXISTS categories (
                                          id BIGSERIAL PRIMARY KEY, -- 这个保留 BIGSERIAL 没事
                                          name VARCHAR(50) NOT NULL,
                                          icon VARCHAR(200),
                                          sort_order INT DEFAULT 0
);
-- 预置数据保持不变 ...

-- 3. 文章表 (articles)
CREATE TABLE IF NOT EXISTS articles (
                                        id BIGINT PRIMARY KEY, -- 🔥 改成 BIGINT
                                        user_id BIGINT NOT NULL,
                                        category_id BIGINT NOT NULL,
                                        title VARCHAR(255) NOT NULL,
                                        summary VARCHAR(500),
                                        content TEXT NOT NULL,
                                        cover_image VARCHAR(500),
                                        view_count INT DEFAULT 0,
                                        like_count INT DEFAULT 0,
                                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    -- 外键约束建议暂时去掉，或者确保 user_id 确实存在再插入
    -- CONSTRAINT fk_article_user FOREIGN KEY (user_id) REFERENCES users(id)
);

-- 4. 问题表 (questions)
CREATE TABLE IF NOT EXISTS questions (
                                         id BIGINT PRIMARY KEY, -- 🔥 改成 BIGINT
                                         user_id BIGINT NOT NULL,
                                         category_id BIGINT NOT NULL,
                                         title VARCHAR(255) NOT NULL,
                                         content TEXT NOT NULL,
                                         images JSONB,
                                         reward_points INT DEFAULT 0,
                                         status INT DEFAULT 0,
                                         like_count INT DEFAULT 0,
                                         ai_answer TEXT,
                                         ai_status INT DEFAULT 0,
                                         view_count INT DEFAULT 0,
                                         created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 5. 回答表 (answers)
CREATE TABLE IF NOT EXISTS answers (
                                       id BIGINT PRIMARY KEY, -- 🔥 改成 BIGINT
                                       question_id BIGINT NOT NULL,
                                       user_id BIGINT NOT NULL,
                                       content TEXT NOT NULL,
                                       is_accepted BOOLEAN DEFAULT FALSE,
                                       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 6. 评论表 (comments)
CREATE TABLE IF NOT EXISTS comments (
                                        id BIGINT PRIMARY KEY, -- 🔥 改成 BIGINT
                                        user_id BIGINT NOT NULL,
                                        target_type VARCHAR(20) NOT NULL,
                                        target_id BIGINT NOT NULL,
                                        content VARCHAR(1000) NOT NULL,
                                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 7. 积分记录表 (point_records)
CREATE TABLE IF NOT EXISTS point_records (
                                             id BIGINT PRIMARY KEY, -- 🔥 改成 BIGINT
                                             user_id BIGINT NOT NULL,
                                             type VARCHAR(50) NOT NULL,
                                             amount INT NOT NULL,
                                             description VARCHAR(255),
                                             created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 8. 消息通知表 (notifications)
CREATE TABLE IF NOT EXISTS notifications (
                                             id BIGINT PRIMARY KEY, -- 🔥 改成 BIGINT
                                             user_id BIGINT NOT NULL,
                                             sender_id BIGINT,
                                             title VARCHAR(100) NOT NULL,
                                             content VARCHAR(500),
                                             type VARCHAR(50) NOT NULL,
                                             target_id BIGINT,
                                             is_read BOOLEAN DEFAULT FALSE,
                                             created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 9. 用户行为表 (user_actions)
CREATE TABLE IF NOT EXISTS user_actions (
                                            id BIGINT PRIMARY KEY, -- 🔥 改成 BIGINT
                                            user_id BIGINT NOT NULL,
                                            action_type VARCHAR(20) NOT NULL,
                                            target_type VARCHAR(20) NOT NULL,
                                            target_id BIGINT NOT NULL,
                                            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_actions_user ON user_actions(user_id, action_type);

-- 10. 用户签到表 (user_sign_ins)
CREATE TABLE IF NOT EXISTS user_sign_ins (
                                             id BIGINT PRIMARY KEY, -- 🔥 改成 BIGINT
                                             user_id BIGINT NOT NULL,
                                             sign_date DATE NOT NULL,
                                             created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                             CONSTRAINT uq_user_sign_date UNIQUE (user_id, sign_date)
);