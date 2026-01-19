USE sgms_db;
CREATE TABLE IF NOT EXISTS post (
  id bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  title varchar(100) DEFAULT NULL COMMENT '标题',
  content text COMMENT '内容',
  type varchar(20) NOT NULL COMMENT '类型: ANNOUNCEMENT, QA, DISCUSSION',
  author_name varchar(50) DEFAULT NULL COMMENT '发布人姓名',
  author_role varchar(20) DEFAULT NULL COMMENT '发布人角色',
  reply_to bigint DEFAULT NULL COMMENT '回复目标ID',
  create_time datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='互动帖子表';
