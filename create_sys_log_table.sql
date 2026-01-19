USE sgms_db;
CREATE TABLE IF NOT EXISTS sys_log (
  id bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  username varchar(50) DEFAULT NULL COMMENT '用户名',
  operation varchar(50) DEFAULT NULL COMMENT '用户操作',
  method varchar(200) DEFAULT NULL COMMENT '请求方法',
  params text DEFAULT NULL COMMENT '请求参数',
  time bigint DEFAULT NULL COMMENT '执行时长(毫秒)',
  ip varchar(64) DEFAULT NULL COMMENT 'IP地址',
  create_time datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统日志表';
