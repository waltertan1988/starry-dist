# Starry后端服务系统
一套基于Spring-Security, Spring-Authorization-Server、MySQL、Redis、MQ、Spring-AI的后端应用平台基座。

## 1. 中间件说明
### 1.1 必须中间件
* JDK-21或以上版本（推荐25+）, SpringBoot-4.2.x, SpringAI-2.1.x
* MySql-8.0.45
* Redis-8.2.7 (含redis-server、redis-sentinel)
* ElasticStack(v9.2.8，主要是ElasticSearch（安装IK分词器插件）、Kibana)
### 1.2 可选中间件
* Docker Compose（建议本地开发时使用）
* MySQL MHA(v0.58-2)
* MQ（Kafka-4.3.1、RocketMQ-5.3.4或Pulsar-3.2.1）
* Ollama(v0.24.0)
* RedisInsight(v3.6.0)


## 2. 模块说明
### 2.1. starry-authorization-server-app
一个直接依赖starry-authorization-server-spring-boot-autoconfigure能力的后台应用示例，可直接启动。

### 2.2. starry-mcp-server-app
一个MCP服务提供者应用示例，可直接启动。

### 2.3. starry-business-app
一个直接依赖starry-security-spring-boot-autoconfigure能力的后台应用示例，可直接启动。  
注意：
* 如需接入OAuth2 SSO单点登录服务，请确保先把starry-authorization-server-app服务启动起来。
* 如需调用大模型的MCP服务示例，请确保先把starry-mcp-server-app服务启动起来。

### 2.4. starry-security-spring-boot-autoconfigure
Spring Security认证与授权相关的基础配置模块，核心功能包括：
* 身份认证，包括：本地登录、OAuth2的单点登录、登出
* 提供了用户、角色、菜单、权限等管理功能端点

### 2.5. starry-authorization-server-spring-boot-autoconfigure
在starry-security-spring-boot-autoconfigure的基础上，补充提供了OAuth2授权服务器特性的基础配置模块，也可以为其他业务系统提供统一单点登录的认证服务。

### 2.6. starry-common-lib
集成全局的公共基础类的内嵌模块，被其他模块所依赖。

### 2.7. starry-ai-spring-boot-autoconfigure
集成Spring AI的基础能力，被其他模块所依赖。

### 2.8. starry-mcp-server-remote
定义MCP服务的接口返回格式，通常被mcp服务提供者或大模型客户端所依赖。

### 2.9. starry-mdc-spring-boot-autoconfigure
提供日志调用链路的跟踪能力。已支持的组件有：
* Web过滤器
* 可扩展的虚拟线程池：ExtendedVirtualThreadExecutorService
* MQ消费者（包括Redis、Pulsar、RocketMQ）
* Reactor内置线程池，包括WebFlux任务
* SpringAI的MCP服务（streamable-http方式）


## 3. 部署中间件
前提： 
- 采用docker compose部署各种中间件，入口文件为`compose.yml`，并通过`.env`文件定义docker compose中用到的全局变量值
- 下文提到的中间件的宿主机IP都是`192.168.100.42`

### 3.1 宿主机上准备各中间件的待挂载目录
```shell
# Pulsar相关目录（参考：https://pulsar.apache.org/docs/3.2.x/getting-started-docker-compose/#step-2-create-a-pulsar-cluster）
sudo mkdir -p ./data/zookeeper ./data/bookkeeper
# MySQL相关目录
sudo mkdir -p ./data/mysql/master/conf.d ./data/mysql/master/datadir
sudo mkdir -p ./data/mysql/slave1/conf.d ./data/mysql/slave1/datadir
sudo mkdir -p ./data/mysql/slave2/conf.d ./data/mysql/slave2/datadir
# Redis相关目录
# RedisInsight相关目录
sudo mkdir -p ./data/redis/redisinsight
# Redis(主从复制)相关目录
sudo mkdir -p ./data/redis/replication/master/conf ./data/redis/replication/master/data
sudo mkdir -p ./data/redis/replication/salve1/conf ./data/redis/replication/salve1/data
# Redis(sentinel哨兵模式)相关目录
sudo mkdir -p ./data/redis/sentinel/master/conf ./data/redis/sentinel/master/data
sudo mkdir -p ./data/redis/sentinel/salve1/conf ./data/redis/sentinel/salve1/data
sudo mkdir -p ./data/redis/sentinel/salve2/conf ./data/redis/sentinel/salve2/data
sudo mkdir -p ./data/redis/sentinel/stl1 ./data/redis/sentinel/stl2 ./data/redis/sentinel/stl3
# Redis(cluster模式)相关目录
sudo mkdir -p ./data/redis/cluster/node1/conf ./data/redis/cluster/node1/data
sudo mkdir -p ./data/redis/cluster/node2/conf ./data/redis/cluster/node2/data
sudo mkdir -p ./data/redis/cluster/node3/conf ./data/redis/cluster/node3/data
sudo mkdir -p ./data/redis/cluster/node4/conf ./data/redis/cluster/node4/data
sudo mkdir -p ./data/redis/cluster/node5/conf ./data/redis/cluster/node5/data
sudo mkdir -p ./data/redis/cluster/node6/conf ./data/redis/cluster/node6/data
# Kafka相关目录
# Kafka本地单实例部署模式
sudo mkdir -p ./data/kafka/singlenode/config ./data/kafka/singlenode/kraft-combined-logs
# Kafka KRaft isolate部署模式
sudo mkdir -p ./data/kafka/cluster-isolated/controller1/config ./data/kafka/cluster-isolated/controller1/kraft-controller-logs
sudo mkdir -p ./data/kafka/cluster-isolated/controller2/config ./data/kafka/cluster-isolated/controller2/kraft-controller-logs
sudo mkdir -p ./data/kafka/cluster-isolated/controller3/config ./data/kafka/cluster-isolated/controller3/kraft-controller-logs
sudo mkdir -p ./data/kafka/cluster-isolated/broker1/config ./data/kafka/cluster-isolated/broker1/kraft-broker-logs
sudo mkdir -p ./data/kafka/cluster-isolated/broker2/config ./data/kafka/cluster-isolated/broker2/kraft-broker-logs
sudo mkdir -p ./data/kafka/cluster-isolated/broker3/config ./data/kafka/cluster-isolated/broker3/kraft-broker-logs
# RocketMQ相关目录
# RocketMQ本地单实例部署模式
sudo mkdir -p ./data/rocketmq/local/namesrv/logs
sudo mkdir -p ./data/rocketmq/local/broker/conf ./data/rocketmq/local/broker/logs ./data/rocketmq/local/broker/store
sudo mkdir -p ./data/rocketmq/local/proxy/logs ./data/rocketmq/local/proxy/.rocketmq_offsets
# RocketMQ高可用部署 - Controller（NameServer嵌入）模式
sudo mkdir -p ./data/rocketmq/controller/namesrv1/conf ./data/rocketmq/controller/namesrv1/logs ./data/rocketmq/controller/namesrv1/DLedgerController
sudo mkdir -p ./data/rocketmq/controller/namesrv2/conf ./data/rocketmq/controller/namesrv2/logs ./data/rocketmq/controller/namesrv2/DLedgerController  #可选，仅影响Controller本身的高可用
sudo mkdir -p ./data/rocketmq/controller/namesrv3/conf ./data/rocketmq/controller/namesrv3/logs ./data/rocketmq/controller/namesrv3/DLedgerController  #可选，仅影响Controller本身的高可用
sudo mkdir -p ./data/rocketmq/controller/brokera1/conf ./data/rocketmq/controller/brokera1/logs ./data/rocketmq/controller/brokera1/store
sudo mkdir -p ./data/rocketmq/controller/brokera2/conf ./data/rocketmq/controller/brokera2/logs ./data/rocketmq/controller/brokera2/store
sudo mkdir -p ./data/rocketmq/controller/brokerb1/conf ./data/rocketmq/controller/brokerb1/logs ./data/rocketmq/controller/brokerb1/store
sudo mkdir -p ./data/rocketmq/controller/brokerb2/conf ./data/rocketmq/controller/brokerb2/logs ./data/rocketmq/controller/brokerb2/store
# Elastic相关目录（ElasticSearch、Kibana）
sudo mkdir -p ./data/elastic/elasticsearch/es01/config ./data/elastic/elasticsearch/es01/data ./data/elastic/elasticsearch/es01/logs ./data/elastic/elasticsearch/es01/plugins
sudo mkdir -p ./data/elastic/kibana/data
# Minio相关目录
sudo mkdir -p ./data/minio
# Milvus相关目录
sudo mkdir -p ./data/etcd ./data/milvus
# Grafana相关目录
sudo mkdir -p ./data/apm/grafana
# Ollama相关目录
sudo mkdir -p ./data/ollama

# 开放文件和目录的权限
sudo chmod 777 -R ./data
# MySql配置文件的权限不能a+w，否则mysql在启动时会忽略该文件
sudo chmod 644 ./data/mysql/master/conf.d/config-file.cnf ./data/mysql/slave1/conf.d/config-file.cnf ./data/mysql/slave2/conf.d/config-file.cnf

# this step might not be necessary on other than Linux platforms
# sudo chown 10000 -R ./data
```

### 3.2 配置中间件
#### 3.2.1 MySQL的配置和管理
关于MySQL的多种HA部署方式，请参看：[这里](https://github.com/waltertan1988/starry-dist/blob/main/backend/starry-server/deployment/docs/mysql/README.md)

#### 3.2.2 Redis的配置和管理
关于Redis的多种HA部署方式，请参看：[这里](https://github.com/waltertan1988/starry-dist/blob/main/backend/starry-server/deployment/docs/redis/README.md)

#### 3.2.3 消息队列配置
##### 3.2.3.1 如果消息队列采用Redis，还需要打开以下配置
在redis配置文件`application-redis.yml`启用redis消息功能：
```yaml
app:
  message:
    redis:
      # 启用redis消息
      enabled: true
      namespace: ${spring.application.name}
```

##### 3.2.3.2 如果消息队列采用RocketMQ，还需要修改以下配置
在`application.yml`里引入`application-rocketmq.yml`:
```yaml
spring:
  config:
    import:
      - classpath:application-rocketmq.yml
```
> * RocketMQ的部署方式说明，参见[官网](https://rocketmq.apache.org/zh/docs/)和[中文社区](https://rocketmq-learning.com/)。  
> * 配置示例：  
>（1）单机模式，参考[这里](https://github.com/waltertan1988/starry-dist/blob/main/backend/starry-server/deployment/middleware/compose-rocketmq-local.yml)  
>（2）NameServer内嵌Controller的高可用模式，参考[这里](https://github.com/waltertan1988/starry-dist/blob/main/backend/starry-server/deployment/middleware/compose-rocketmq-controller.yml)  

##### 3.2.3.3 如果消息队列采用Pulsar，还需要修改以下部署配置及应用配置
在docker compose部署文件`compose-pulsar.yml`中修改以下值：
```yaml
services: 
  broker: 
    environment: 
      - advertisedListeners=external:pulsar://192.168.100.42:6650
```
在应用配置文件`application.yml`里引入`application-pulsar.yml`:
```yaml
spring:
  config:
    import:
      - classpath:application-pulsar.yml
```

##### 3.2.3.4 如果消息队列采用Kafka，还需要修改以下配置
在`application.yml`里引入`application-kafka.yml`:
```yaml
spring:
  config:
    import:
      - classpath:application-kafka.yml
```
> 注：kafka支持单节点部署模式和KRaft-isolated高可用部署模式，具体配置可分别参看`compose-kafka-singlenode.yml`和`compose-kafka-cluster-isolated.yml`

### 3.3 启动中间件服务
参考：
* https://pulsar.apache.org/docs/3.2.x/getting-started-docker-compose/#step-2-create-a-pulsar-cluster
* https://redis.io/docs/install/install-stack/docker/
```shell
# 启动
sudo docker compose up -d
# 停止
#sudo docker compose down
# 查看各个容器的运行状态
#sudo docker compose stats
# 查看容器日志
#sudo docker logs <容器id或名称>
```

#### 3.3.1 如果消息队列采用Pulsar，还需要配置PulsarManager
（1）Pulsar启动完毕后，执行以下操作生成Pulsar Manager控制台的登录账密：
```shell
# 登录账密设置的说明参看：https://github.com/apache/pulsar-manager

docker exec -it <PulsarManager容器ID> /bin/bash

CSRF_TOKEN=$(curl http://pulsar-manager:7750/pulsar-manager/csrf-token)

curl \
-H "X-XSRF-TOKEN: $CSRF_TOKEN" \
-H "Cookie: XSRF-TOKEN=$CSRF_TOKEN;" \
-H 'Content-Type: application/json' \
-X PUT http://pulsar-manager:7750/pulsar-manager/users/superuser \
-d '{"name": "admin", "password": "apachepulsar", "description": "test", "email": "username@test.org"}'
```

（2） 访问PulsarManager控制台：http://<宿主机>:9527/#/management/tenants

（3）在Pulsar Manager控制台添加本SpringBoot应用所必须的Pulsar信息：
* 创建环境
> Environment Name：dev  
> Service URL：http://192.168.100.42:8080  
> Bookie URL：http://192.168.100.42:6650  
> 租户：${app.pulsar.base-reg.tenant}
> 命名空间：${app.pulsar.base-reg.namespace}


#### 3.3.2 ElasticSearch添加IK分词器
```shell
# 进入容器内
docker exec -it [ES的容器名称或id] /bin/bash
./bin/elasticsearch-plugin install https://get.infini.cloud/elasticsearch/analysis-ik/8.19.15
```

#### 3.3.3 Ollama添加大模型
```shell
# 进入容器内
docker exec -it [Ollama的容器名称或id] /bin/bash

# 在容器内拉取大模型qwen3.5:4b和qwen3-embedding:4b
ollama pull qwen3.5:4b
ollama pull qwen3-embedding:4b
```

## 4. 系统数据初始化
待中间件服务启动成功后，可以初始化系统数据。

### 4.1 Mysql建表
#### Spring Security认证与授权相关
```mysql
CREATE TABLE `users` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '物理主键',
    `username` VARCHAR(128) NOT NULL COMMENT '账号',
    `nickname` VARCHAR(255) NOT NULL COMMENT '昵称',
    `password` VARCHAR(128) NOT NULL COMMENT '密码',
    `enabled` BIT(1) NOT NULL COMMENT '是否启用',
    `account_expired` BIT(1) NOT NULL COMMENT '账号是否已过期',
    `account_locked` BIT(1) NOT NULL COMMENT '账号是否已被锁',
    `credentials_expired` BIT(1) NOT NULL COMMENT '密码是否已过期',
    `expired_sessions_clean_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '清理失效会话集时间',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY `uk_username`(`username`),
    KEY `idx_expiredSessionsCleanTime` (`expired_sessions_clean_time`)
) ENGINE=INNODB DEFAULT CHARSET=utf8mb4 COMMENT '用户表';

CREATE TABLE `users_oidc` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '物理主键',
    `username` VARCHAR(128) NOT NULL COMMENT '用户账号',
    `oidc_registration_id` varchar(255) NOT NULL COMMENT 'OAuth2授权服务器的在本应用内的OIDC注册ID',
    `open_id` varchar(128) NOT NULL COMMENT '用户在OAuth2授权服务器中的开放账号',
    `enabled` BIT(1) NOT NULL COMMENT '是否启用',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY `uk_oidcRegistrationId_openId`(`oidc_registration_id`, `open_id`),
    KEY `idx_username` (`username`)
) ENGINE=INNODB DEFAULT CHARSET=utf8mb4 COMMENT '用户OIDC表';

CREATE TABLE `authorities` (
   `id` BIGINT(20) PRIMARY KEY AUTO_INCREMENT COMMENT '物理主键',
   `username` varchar(128) NOT NULL COMMENT '账号，关联users.username',
   `authority` varchar(128) NOT NULL COMMENT '权限项编码值，关联authority_item.code',
   `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
   `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
   UNIQUE KEY `ix_auth_username` (`username`,`authority`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT '用户权限配置表';

CREATE TABLE `resource_group` (
    `id` BIGINT(20) PRIMARY KEY AUTO_INCREMENT COMMENT '物理主键',
    `code` VARCHAR(128) NOT NULL COMMENT '编码值',
    `name` VARCHAR(255) NOT NULL COMMENT '名称',
    `type` INT NOT NULL COMMENT '类型（1: 菜单, 2: 功能）',
    `seq` BIGINT(20) NOT NULL DEFAULT 1000 COMMENT '顺序，数值越小越靠前',
    `parent_group_code` VARCHAR(128) NOT NULL COMMENT '上一层级分组的编码值，关联resource_group.code',
    `config` VARCHAR(1024) DEFAULT NULL COMMENT 'JSON配置',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY `uk_code` (`code`),
    KEY `idx_type` (`type`),
    KEY `idx_parentGroupCode` (`parent_group_code`)
) ENGINE=INNODB DEFAULT CHARSET=utf8mb4 COMMENT '资源分组配置表';

CREATE TABLE `resource_item` (
    `id` BIGINT(20) PRIMARY KEY AUTO_INCREMENT COMMENT '物理主键',
    `code` VARCHAR(128) NOT NULL COMMENT '编码值',
    `http_method_list` VARCHAR(255) NOT NULL COMMENT 'http请求方法类型',
    `pattern` VARCHAR(255) NOT NULL COMMENT '路径模式',
    `name` VARCHAR(255) NOT NULL COMMENT '名称',
    `seq` BIGINT(20) NOT NULL DEFAULT 1000 COMMENT '顺序，数值越小越靠前',
    `parent_group_code` VARCHAR(128) NOT NULL COMMENT '所在资源分组的编码值，关联resource_group.code',
    `config` VARCHAR(1024) DEFAULT NULL COMMENT 'JSON配置',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY `uk_code` (`code`),
    UNIQUE KEY `uk_pattern` (`pattern`),
    KEY `idx_parentGroupCode` (`parent_group_code`)
) ENGINE=INNODB DEFAULT CHARSET=utf8mb4 COMMENT '资源项配置表';

CREATE TABLE `authority_item` (
    `id` BIGINT(20) PRIMARY KEY AUTO_INCREMENT COMMENT '物理主键',
    `code` VARCHAR(128) NOT NULL COMMENT '编码值',
    `name` VARCHAR(255) NOT NULL COMMENT '名称',
    `parent_code` VARCHAR(128) NULL COMMENT '上一层级权限的编码值，关联authority_item.code',
    `priority` INT NOT NULL DEFAULT 1000 COMMENT '优先级，数值越小，优先级越高',
    `system_authority` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否为系统权限（即无法修改）。0-否，1-是',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY `uk_code` (`code`),
    KEY `idx_parentCode` (`parent_code`)
) ENGINE=INNODB DEFAULT CHARSET=utf8mb4 COMMENT='权限项配置表';

CREATE TABLE `authority_resource` (
    `id` BIGINT(20) PRIMARY KEY AUTO_INCREMENT COMMENT '物理主键',
    `resource_item_code` VARCHAR(128) NOT NULL COMMENT '资源项编码，关联resource_item.code',
    `authority_item_code` VARCHAR(128) NOT NULL COMMENT '权限项编码，关联authority_item.code',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY `idx_resourceItemCode_authorityItemCode` (`resource_item_code`,`authority_item_code`)
) ENGINE=INNODB DEFAULT CHARSET=utf8mb4 COMMENT='权限资源项关联表';
```

#### OAuth2授权服务器相关
```mysql
CREATE TABLE `oauth2_registered_client` (
    `id` varchar(255) NOT NULL,
    `client_id` varchar(255) NOT NULL,
    `client_id_issued_at` timestamp NOT NULL DEFAULT current_timestamp(),
    `client_secret` varchar(255) DEFAULT NULL,
    `client_secret_expires_at` datetime(3) DEFAULT NULL,
    `client_name` varchar(255) NOT NULL,
    `client_authentication_methods` varchar(1000) NOT NULL,
    `authorization_grant_types` varchar(1000) NOT NULL,
    `redirect_uris` varchar(1000) DEFAULT NULL,
    `post_logout_redirect_uris` varchar(1000) DEFAULT NULL,
    `scopes` varchar(1000) NOT NULL,
    `client_settings` varchar(2000) NOT NULL,
    `token_settings` varchar(2000) NOT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `oauth2_authorization` (
    `id` varchar(255) NOT NULL,
    `registered_client_id` varchar(255) NOT NULL,
    `principal_name` varchar(255) NOT NULL,
    `authorization_grant_type` varchar(255) NOT NULL,
    `authorized_scopes` varchar(1000) DEFAULT NULL,
    `attributes` blob DEFAULT NULL,
    `state` varchar(500) DEFAULT NULL,
    `authorization_code_value` blob DEFAULT NULL,
    `authorization_code_issued_at` datetime(3) DEFAULT NULL,
    `authorization_code_expires_at` datetime(3) DEFAULT NULL,
    `authorization_code_metadata` blob DEFAULT NULL,
    `access_token_value` blob DEFAULT NULL,
    `access_token_issued_at` datetime(3) DEFAULT NULL,
    `access_token_expires_at` datetime(3) DEFAULT NULL,
    `access_token_metadata` blob DEFAULT NULL,
    `access_token_type` varchar(100) DEFAULT NULL,
    `access_token_scopes` varchar(1000) DEFAULT NULL,
    `oidc_id_token_value` blob DEFAULT NULL,
    `oidc_id_token_issued_at` datetime(3) DEFAULT NULL,
    `oidc_id_token_expires_at` datetime(3) DEFAULT NULL,
    `oidc_id_token_metadata` blob DEFAULT NULL,
    `refresh_token_value` blob DEFAULT NULL,
    `refresh_token_issued_at` datetime(3) DEFAULT NULL,
    `refresh_token_expires_at` datetime(3) DEFAULT NULL,
    `refresh_token_metadata` blob DEFAULT NULL,
    `user_code_value` blob DEFAULT NULL,
    `user_code_issued_at` datetime(3) DEFAULT NULL,
    `user_code_expires_at` datetime(3) DEFAULT NULL,
    `user_code_metadata` blob DEFAULT NULL,
    `device_code_value` blob DEFAULT NULL,
    `device_code_issued_at` datetime(3) DEFAULT NULL,
    `device_code_expires_at` datetime(3) DEFAULT NULL,
    `device_code_metadata` blob DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `oauth2_authorization_consent` (
    `registered_client_id` varchar(255) NOT NULL,
    `principal_name` varchar(255) NOT NULL,
    `authorities` varchar(1000) NOT NULL,
    PRIMARY KEY (`registered_client_id`,`principal_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### OAuth2客户端相关
```mysql
# 客户端用户获得授权后的令牌记录表（非必须）
CREATE TABLE oauth2_authorized_client (
    client_registration_id VARCHAR(100) NOT NULL,
    principal_name VARCHAR(200) NOT NULL,
    access_token_type VARCHAR(100) NOT NULL,
    access_token_value BLOB NOT NULL,
    access_token_issued_at DATETIME(3) NOT NULL,
    access_token_expires_at DATETIME(3) NOT NULL,
    access_token_scopes VARCHAR(1000) DEFAULT NULL,
    refresh_token_value BLOB DEFAULT NULL,
    refresh_token_issued_at DATETIME(3) DEFAULT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (client_registration_id, principal_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT '客户端用户获得授权后的令牌记录表';
```
> OAuth2的相关表字段和DAO相关定义，可参考：  
> https://docs.spring.io/spring-authorization-server/docs/current/reference/html/guides/how-to-jpa.html#registered-client-repository

#### Spring AI相关
```mysql
CREATE TABLE `SPRING_AI_CHAT_MEMORY` (
   `id` bigint NOT NULL AUTO_INCREMENT COMMENT '物理主键',
   `conversation_id` VARCHAR(36) NOT NULL COMMENT '对话ID',
   `content` text NOT NULL COMMENT '消息内容',
   `type` ENUM('USER', 'ASSISTANT', 'SYSTEM', 'TOOL') NOT NULL COMMENT '消息类型',
   `timestamp` timestamp(3) NOT NULL COMMENT '消息的系统时间戳',
   `sequence_id` BIGINT NOT NULL COMMENT '消息的顺序',
   PRIMARY KEY (`id`),
   INDEX `SPRING_AI_CHAT_MEMORY_CONVERSATION_ID_TIMESTAMP_IDX` (`conversation_id`, `timestamp`),
   INDEX `SPRING_AI_CHAT_MEMORY_CONVERSATION_ID_SEQUENCE_ID_IDX` (`conversation_id`, `sequence_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SpringAI（version<=2.0）内置的LLM聊天记忆表';

# AI_SESSION、AI_SESSION_EVENT、AI_SESSION_INDEX的建表语句，参考SpringAI（version>=2.1）内置的脚本：schema-mysql.sql
CREATE TABLE `AI_SESSION` (
    `id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    `created_at` datetime(6) NOT NULL,
    `expires_at` datetime(6) DEFAULT NULL,
    `metadata` longtext NOT NULL,
    `event_version` bigint NOT NULL DEFAULT '0',
    PRIMARY KEY (`id`),
    KEY `idx_ai_session_expires_at` (`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='SpringAI（version>=2.1）内置的聊天会话表';

CREATE TABLE `AI_SESSION_EVENT` (
    `seq` bigint NOT NULL AUTO_INCREMENT,
    `id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    `session_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    `timestamp` datetime(6) NOT NULL,
    `event_type` varchar(64) NOT NULL DEFAULT 'MESSAGE',
    `message_type` varchar(20) DEFAULT NULL,
    `message_content` longtext,
    `payload` longtext NOT NULL,
    `synthetic` tinyint(1) NOT NULL DEFAULT '0',
    `metadata` longtext NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uq_ai_session_event_seq` (`seq`),
    KEY `idx_ai_session_event_session_seq` (`session_id`,`seq`),
    KEY `idx_ai_session_event_session_type_seq` (`session_id`,`event_type`,`seq`),
    CONSTRAINT `fk_ai_session_event_session` FOREIGN KEY (`session_id`) REFERENCES `AI_SESSION` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='SpringAI（version>=2.1）内置的聊天会话事件表';

CREATE TABLE `AI_SESSION_INDEX` (
    `session_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    `attr_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    `attr_value` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    PRIMARY KEY (`session_id`,`attr_name`),
    KEY `idx_ai_session_index_name_value` (`attr_name`,`attr_value`),
    CONSTRAINT `fk_ai_session_index_session` FOREIGN KEY (`session_id`) REFERENCES `AI_SESSION` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='SpringAI（version>=2.1）内置的聊天会话索引表';

CREATE TABLE `user_ai_conversation` (
   `id` bigint NOT NULL AUTO_INCREMENT COMMENT '物理主键',
   `username` varchar(128) NOT NULL COMMENT '用户账号',
   `conversation_id` VARCHAR(36) NOT NULL COMMENT '对话ID',
   `create_time` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
   `update_time` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
   PRIMARY KEY (`id`),
   KEY `uk_username_conversationId` (`username`,`conversation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户对话AI的关联表';
```

### 4.2 MySQL添加初始数据
#### 初始化用户数据
```mysql
# 初始化用户的账号密码：
# admin：admin
# user：password
# 其他用户：123456
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('005f1963cea242d7bfff02ac015d99c2','孙悟空','{bcrypt}$2a$10$BNXc26ePiWL8IU5jbSBtEeXbWxbPZDN4HG0bc0KH5uvMPuxr48F4u','','','','','2020-10-13 15:03:31.000','2020-10-17 16:27:47.000');
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('46519d99796b44c8a118ed4bda76e932','牛魔','{bcrypt}$2a$10$JrhJqcNCFMqAi0xNhcremeP.VCX/AcDU9eNXzC6zf786ATAMvb7qK','','','','','2020-10-13 15:00:58.000','2020-10-13 15:00:58.000');
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('4c48613ca16d4c059c338c72d5f5c50f','虞姬','{bcrypt}$2a$10$.brmthUo6puO4yVvmo2U5.l3jmy5qSrS.70Yq07/tCDU8oCixXzb6','','','','','2020-10-13 15:02:30.000','2020-10-13 15:02:30.000');
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('6713043017134daa84a4fe3bc48273b0','王昭君','{bcrypt}$2a$10$YihEcfnG8tZuYwA7Lf2TDeUcyfzq7sO0qBc.0Il2qoADNhuTK3WMa','','','','','2020-10-13 15:01:21.000','2020-10-13 15:01:21.000');
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('8bfe071ac9f0435db23c3d776d5056a7','亚瑟','{bcrypt}$2a$10$4DUfBhn9W6URMo9b1/0yV.WEwhSrDjxn/xn2cfVBWmxK5luv.PMx6','','','','','2020-10-13 15:01:38.000','2020-10-13 15:01:38.000');
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('a2c96299b8a14d22a3a5a1b8b57d4688','孙策','{bcrypt}$2a$10$Opj/t1yOySxH0xUXjEnEeuUW5d2LOstslWpvYBj5zdqtxXxW/d3W.','','','','','2020-10-13 15:03:21.000','2020-10-13 15:03:21.000');
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('admin','系统管理员','{bcrypt}$2a$10$5YvVJO2gRQVuPVVDjOR4nupwXAvpL1WgVIbRXxI.m3D6TgvcpuJwy',b'1','','','','2099-09-19 16:30:24.000','2099-09-19 16:30:24.000');
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('b030502b03044a819150eae9b7764a0b','花木兰','{bcrypt}$2a$10$5kFPJ0L45vR.goSlwjWpqeqGlI5yyDHGi6KxU4JAv3veBgwQSzvOy','','','','','2020-10-13 15:00:17.000','2020-10-13 15:00:17.000');
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('bizadmin','B端系统管理员A','{bcrypt}$2a$10$Z6krsAwqjxdzNBTPywwequkYrPS2YPQwQJ6g95MFpkQNupxLi4MkK',b'1','','','','2099-09-19 16:30:24.000','2020-10-12 19:24:02.796');
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('cb714c1aa257442f93b319013d8d5753','阿轲','{bcrypt}$2a$10$lpDqpBb/lVk6SlahAJHbv.rlcm6jVVL5aZNk.ouP/cgNbEbjes9fC','','','','','2020-10-13 15:00:35.000','2020-10-13 15:00:35.000');
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('cliadmin','C端系统管理员A','{bcrypt}$2a$10$Z6krsAwqjxdzNBTPywwequkYrPS2YPQwQJ6g95MFpkQNupxLi4MkK',b'1','','','','2099-09-19 16:30:24.000','2020-10-12 19:44:03.047');
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('director','总监A','{bcrypt}$2a$10$1cpm5ojUVH.VoRl9/EfUK.s2eRYtnxmsUOh6KmP/EzagMKsOrnu2O',b'1','','','','2099-09-19 16:30:24.000','2020-10-12 19:24:11.576');
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('member','C端会员A','{bcrypt}$2a$10$Z6krsAwqjxdzNBTPywwequkYrPS2YPQwQJ6g95MFpkQNupxLi4MkK',b'1','','','','2099-09-19 16:30:24.000','2020-10-12 19:24:00.015');
insert into `users` (`username`, `nickname`, `password`, `enabled`, `account_expired`, `account_locked`, `credentials_expired`, `create_time`, `update_time`) values('user','普通用户A','{bcrypt}$2a$10$HijxNDm6TA7ZZ/ELSAnd7eAk4F5/HuHOxmtsNW0Mn5pXdOJex74SW',b'1','','','','2099-09-19 16:30:24.000','2020-10-12 19:24:07.366');

# 初始化用户账号关联的OIDC信息（用于支持用户进行OIDC单点登录，非必须）
INSERT INTO users_oidc(`id`, `username`, `oidc_registration_id`, `open_id`, `enabled`, `create_time`, `update_time`) VALUES(NULL, 'admin', 'oidc-client', 'admin', b'1', NOW(), NOW());
INSERT INTO users_oidc(`id`, `username`, `oidc_registration_id`, `open_id`, `enabled`, `create_time`, `update_time`) VALUES(NULL, 'user', 'oidc-client', 'user', b'1', NOW(), NOW());
```
> 注：也可以通过执行此方法创建用户：com.walter.starry.authorizationserver.app.AuthorizationServerApplicationTests.UserDetailsServiceTest.createUser

#### 初始化角色和权限
```mysql
## 以下为系统固定角色
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('1','ROLE_ANONYMOUS','匿名用户',NULL,'1000',b'1','2020-09-19 16:13:05.363','2020-10-06 12:00:48.695');
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('2','ROLE_ADMIN','系统管理员',NULL,'1000',b'1','2020-09-19 16:13:27.100','2020-10-12 17:56:09.903');
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('3','ROLE_USER','已登录用户','ROLE_ADMIN','1000',b'1','2020-09-20 17:50:39.519','2020-10-06 12:01:55.805');

## 以下为业务角色
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('4','ROLE_BIZ_ADMIN','B端系统管理员','ROLE_ADMIN','1000','','2020-10-03 20:54:01.000','2020-10-17 09:44:42.000');
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('5','ROLE_CLI_ADMIN','C端系统管理员','ROLE_ADMIN','1000','','2020-10-07 12:20:02.025','2020-10-12 17:56:27.549');
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('6','ROLE_CLI_USER','C端系统已登录用户','ROLE_CLI_ADMIN','1000','','2020-10-07 12:21:04.328','2020-10-12 19:17:23.772');
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('8','ROLE_CLI_MEMBER_2','C端中级会员','ROLE_CLI_MEMBER_3','1000','','2020-10-07 12:22:32.131','2020-10-07 12:23:28.280');
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('9','ROLE_CLI_MEMBER_1','C端初级会员','ROLE_CLI_MEMBER_2','1000','','2020-10-07 12:23:31.686','2020-10-07 12:24:05.942');
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('10','ROLE_BIZ_USER','B端系统已登录用户','ROLE_BIZ_ADMIN','1000','','2020-10-12 17:31:38.000','2020-10-17 09:51:48.000');
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('11','ROLE_BIZ_DIRECTOR','总监','ROLE_BIZ_PRESIDENT','1000','','2020-10-12 17:33:11.295','2020-10-12 19:21:24.986');
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('12','ROLE_BIZ_MANAGER','经理','ROLE_BIZ_DIRECTOR','1000','','2020-10-12 19:05:10.896','2020-10-12 19:21:20.282');
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('13','ROLE_CLI_MEMBER_3','C端高级会员','ROLE_CLI_ADMIN','1000','','2020-10-12 19:05:55.283','2020-10-12 19:17:25.627');
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('14','ROLE_BIZ_PRESIDENT','总裁','ROLE_BIZ_ADMIN','1000','','2020-10-12 19:19:55.130','2020-10-17 09:44:42.000');
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('36','ROLE_BIZ_STAFF','职员','ROLE_BIZ_MANAGER','1000','','2020-10-17 06:22:59.000','2020-10-17 08:44:38.000');
insert into `authority_item` (`id`, `code`, `name`, `parent_code`, `priority`, `system_authority`, `create_time`, `update_time`) values('37','ROLE_BIZ_EC','外包','ROLE_BIZ_STAFF','1000','','2020-10-17 06:23:14.000','2020-10-17 08:44:38.000');
```
#### 层次角色说明
| 一级角色    | 二级角色     | 三级角色   | 四级角色  | 五级角色  |
|---------|----------|--------|-------|-------|
| 匿名用户  |         |        |       |       |
| 系统管理员|         |        |       |       |
|         | 已登录用户  |        |       |       |
|         | B端管理员  |        |       |       |
|         |          | B端已登录用户   |       |       |
|         |          | 总裁1   |       |       |
|         |          |        | 总监11 |       |
|         |          |        |       | 经理111 |
|         |          |        |       | 经理112 |
|         |          |        | 总监12 |       |
|         |          |        |       | 经理121 |
|         |          |        |       | 经理122 |
|         | C端管理员  |        |       |       |
|         |          | C端已登录用户 |       |       |
|         |          | 高级会员 |       |       |
|         |          |        | 中级会员 |       |
|         |          |        |       | 初级会员 |
> 层次角色：上级角色自动包含下级角色的全部权限。上面表格中的“匿名用户”“系统管理员”“已登录用户”为系统固定角色，其他为业务角色。业务角色可按需自行定义。

#### 初始化用户拥有的角色或权限
```mysql
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('1','admin','ROLE_ADMIN','2020-09-13 13:19:46.812','2020-09-19 16:15:38.605');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('2','user','ROLE_USER','2020-09-13 13:19:27.877','2020-09-19 16:15:41.826');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('3','bizadmin','ROLE_BIZ_ADMIN','2020-09-19 16:38:05.190','2020-10-17 09:44:42.000');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('4','bizadmin','ROLE_USER','2020-10-03 20:34:56.526','2020-10-12 19:39:55.347');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('5','member','ROLE_USER','2020-10-07 12:27:04.719','2020-10-07 16:15:59.134');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('7','member','ROLE_CLI_MEMBER_2','2020-10-07 12:25:48.913','2020-10-07 16:16:04.717');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('59','member','ROLE_CLI_MEMBER_1','2020-10-10 07:46:24.000','2020-10-10 07:46:24.000');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('69','director','ROLE_BIZ_DIRECTOR','2020-10-12 17:36:07.802','2020-10-12 17:36:07.802');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('70','director','ROLE_USER','2020-10-12 17:36:09.597','2020-10-12 17:36:13.157');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('71','member','ROLE_CLI_USER','2020-10-12 19:07:38.730','2020-10-12 19:07:38.730');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('72','director','ROLE_BIZ_USER','2020-10-12 19:07:52.355','2020-10-17 09:51:48.000');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('73','cliadmin','ROLE_USER','2020-10-12 19:41:35.176','2020-10-12 19:41:39.094');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('74','cliadmin','ROLE_CLI_ADMIN','2020-10-12 19:41:45.491','2020-10-12 19:41:54.021');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('75','b030502b03044a819150eae9b7764a0b','ROLE_USER','2020-10-13 15:00:17.000','2020-10-13 15:00:17.000');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('76','cb714c1aa257442f93b319013d8d5753','ROLE_USER','2020-10-13 15:00:35.000','2020-10-13 15:00:35.000');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('77','46519d99796b44c8a118ed4bda76e932','ROLE_USER','2020-10-13 15:00:58.000','2020-10-13 15:00:58.000');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('78','6713043017134daa84a4fe3bc48273b0','ROLE_USER','2020-10-13 15:01:21.000','2020-10-13 15:01:21.000');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('79','8bfe071ac9f0435db23c3d776d5056a7','ROLE_USER','2020-10-13 15:01:38.000','2020-10-13 15:01:38.000');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('80','4c48613ca16d4c059c338c72d5f5c50f','ROLE_USER','2020-10-13 15:02:30.000','2020-10-13 15:02:30.000');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('81','a2c96299b8a14d22a3a5a1b8b57d4688','ROLE_USER','2020-10-13 15:03:21.000','2020-10-13 15:03:21.000');
insert into `authorities` (`id`, `username`, `authority`, `create_time`, `update_time`) values('82','005f1963cea242d7bfff02ac015d99c2','ROLE_USER','2020-10-13 15:03:31.000','2020-10-13 15:03:31.000');
```

#### 初始化资源分组（包括菜单组和功能组）
```mysql
insert into `resource_group` (`id`, `code`, `name`, `type`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('1','root_menu_group','根菜单组','1','1000','root_menu_group',NULL,'2020-09-19 11:45:09.333','2020-09-19 15:33:58.979');
insert into `resource_group` (`id`, `code`, `name`, `type`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('2','system_admin_menu_group','系统管理','1','1000','root_menu_group','{\"defaultOpen\":true,\"icon\":\"Setting\"}','2020-09-19 14:56:26.000','2020-11-03 13:06:05.000');
insert into `resource_group` (`id`, `code`, `name`, `type`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('3','root_function_group','根功能组','2','1000','root_function_group',NULL,'2020-09-19 15:33:52.499','2020-09-19 15:34:11.111');
insert into `resource_group` (`id`, `code`, `name`, `type`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('4','system_admin_function_group','系统管理','2','1000','root_function_group','{\"icon\":\"Setting\"}','2020-09-19 15:36:02.000','2020-11-06 13:57:24.000');
insert into `resource_group` (`id`, `code`, `name`, `type`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('5','menu_admin_function_group','菜单管理','2','1100','system_admin_function_group','{\"icon\":\"Menu\"}','2020-09-19 15:39:10.000','2020-11-07 08:05:02.000');
insert into `resource_group` (`id`, `code`, `name`, `type`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('6','user_admin_function_group','用户管理','2','900','system_admin_function_group','{\"icon\":\"User\"}','2020-09-28 14:24:26.000','2020-11-06 14:00:17.000');
insert into `resource_group` (`id`, `code`, `name`, `type`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('17','test_func_group','测试功能分组','2','1000','root_function_group','{\"icon\":\"QuestionFilled\"}','2020-11-06 09:20:15.000','2020-11-07 02:32:24.000');
insert into `resource_group` (`id`, `code`, `name`, `type`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('20','role_admin_function_group','角色管理','2','1000','system_admin_function_group','{\"icon\":\"UserFilled\"}','2020-11-07 08:04:49.000','2020-11-07 08:04:49.000');
insert into `resource_group` (`id`, `code`, `name`, `type`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('21','function_admin_function_group','功能管理','2','1200','system_admin_function_group','{\"icon\":\"Key\"}','2020-11-07 08:36:34.000','2020-11-07 08:36:43.000');
insert into `resource_group` (`id`, `code`, `name`, `type`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('22','shop_admin_menu_group','电商管理','1','1100','root_menu_group','{\"defaultOpen\":false,\"icon\":\"Goods\"}','2020-12-23 16:29:54.200','2020-12-23 16:44:40.151');
insert into `resource_group` (`id`, `code`, `name`, `type`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('23','product_admin_menu_group','商品管理','1','1000','shop_admin_menu_group','{\"defaultOpen\":false,\"icon\":\"GoodsFilled\"}','2020-12-23 16:35:04.821','2020-12-23 16:35:04.821');
insert into `resource_group` (`id`, `code`, `name`, `type`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('24','actuator_endpoint_group','Actuator端点','2','900','root_function_group','{\"icon\":\"Histogram\"}','2020-12-23 15:13:18.762','2020-12-23 15:35:49.685');
```

#### 初始化资源项（包括菜单项和功能项）
```mysql
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('1','AdminPage','GET','/admin','管理台首页','1000','root_menu_group','{\"icon\":\"House\"}','2020-09-19 00:04:45.000','2020-11-03 13:11:28.000');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('2','AdminUserPage','GET','/admin/user','用户管理','1000','system_admin_menu_group','{\"icon\":\"User\"}','2020-09-19 00:04:58.692','2020-09-23 10:58:30.569');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('3','AdminRolePage','GET','/admin/role','角色管理','1000','system_admin_menu_group','{\"icon\":\"UserFilled\"}','2020-09-19 14:36:54.447','2020-09-23 10:58:35.849');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('4','AdminMenuPage','GET','/admin/menu','菜单管理','1000','system_admin_menu_group','{\"icon\":\"Menu\"}','2020-09-19 15:22:11.708','2020-09-23 10:58:40.927');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('5','AdminFunctionPage','GET','/admin/function','功能管理','1000','system_admin_menu_group','{\"icon\":\"Key\"}','2020-09-19 15:26:21.000','2020-11-03 13:09:33.000');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('6','admin_menutree_load_for_all_user','GET','/admin/menu/loadForAllUser','菜单列表加载给所有用户','1000','menu_admin_function_group',NULL,'2020-09-19 15:40:45.884','2020-11-07 08:05:02.000');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('7','admin_menu_operation','POST','/admin/menu/**','菜单管理操作','1000','menu_admin_function_group',NULL,'2020-09-19 15:52:41.267','2020-11-07 08:05:02.000');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('10','root_function_test','GET,POST','/test/**','测试型操作','1000','test_func_group',NULL,'2020-09-21 02:38:46.000','2020-11-07 02:32:24.000');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('12','admin_user_authority_operation','GET,POST','/admin/user/authority/**','用户管理授权操作','900','user_admin_function_group',NULL,'2020-09-28 14:22:43.856','2020-11-06 14:00:17.000');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('16','admin_user_read_operation','GET,POST','/admin/user/list','用户管理读用户操作','900','user_admin_function_group',NULL,'2020-10-07 11:38:29.660','2020-11-06 14:00:17.000');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('17','admin_user_write_operation','GET,POST','/admin/user/**','用户管理写用户操作','1000','user_admin_function_group',NULL,'2020-10-07 11:42:04.548','2020-11-06 14:00:17.000');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('29','admin_role_operation','POST','/admin/role/**','角色管理操作','1000','role_admin_function_group','{\"icon\":null}','2020-11-07 08:28:47.000','2020-11-07 08:28:47.000');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('30','admin_function_operation','POST','/admin/function/**','功能管理操作','1000','function_admin_function_group','{\"icon\":null}','2020-11-07 08:39:36.000','2020-11-07 08:39:36.000');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('31','admin_function_has','POST','/admin/function/has','判断当前登录用户是否拥有指定的功能权限','900','function_admin_function_group','{\"icon\":null}','2020-11-09 06:20:39.000','2020-11-09 06:20:39.000');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('32','AdminProductSpuPage','GET','/admin/product/spu','SPU管理','1000','product_admin_menu_group','{\"icon\":\"Goods\"}','2020-12-23 16:31:26.931','2020-12-23 16:35:13.602');
insert into `resource_item` (`id`, `code`, `http_method_list`, `pattern`, `name`, `seq`, `parent_group_code`, `config`, `create_time`, `update_time`) values('34','actuator_endpoint_health','GET','/actuator/health','健康检查端点','1000','actuator_endpoint_group','{\"icon\":null}','2020-12-23 15:19:22.819','2020-12-23 16:01:29.556');
```

#### 初始化资源项所需的角色或权限
```mysql
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('1','AdminPage','ROLE_USER','2020-09-19 16:07:08.284','2020-09-23 16:42:09.900');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('2','AdminUserPage','ROLE_USER','2020-09-19 16:07:32.744','2020-10-07 11:37:12.213');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('3','AdminRolePage','ROLE_USER','2020-09-19 16:07:48.948','2020-10-11 18:41:36.786');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('4','AdminMenuPage','ROLE_ADMIN','2020-09-19 16:07:59.290','2020-09-23 10:59:20.843');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('5','AdminFunctionPage','ROLE_ADMIN','2020-09-19 16:08:07.882','2020-09-23 10:59:29.144');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('6','admin_menutree_load_for_all_user','ROLE_USER','2020-09-19 16:09:50.410','2020-10-18 10:07:24.884');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('7','admin_menu_operation','ROLE_ADMIN','2020-09-19 16:09:59.166','2020-09-23 11:34:12.978');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('10','admin_user_write_operation','ROLE_ADMIN','2020-09-28 14:25:24.491','2020-10-07 11:40:40.951');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('11','admin_user_authority_operation','ROLE_BIZ_USER','2020-10-06 22:11:21.012','2020-10-17 09:51:48.000');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('12','admin_user_authority_operation','ROLE_CLI_ADMIN','2020-10-07 11:40:43.210','2020-10-12 19:37:49.579');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('13','admin_user_read_operation','ROLE_USER','2020-10-12 19:37:10.762','2020-10-12 19:37:22.929');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('19','root_function_test','ROLE_ANONYMOUS','2020-11-07 07:46:32.000','2020-11-07 07:46:32.000');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('21','admin_role_operation','ROLE_USER','2020-11-07 08:32:06.000','2020-11-07 08:32:06.000');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('22','admin_function_operation','ROLE_ADMIN','2020-11-07 08:40:42.000','2020-11-07 08:40:42.000');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('23','admin_function_has','ROLE_ANONYMOUS','2020-11-09 06:26:26.000','2020-11-09 06:26:26.000');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('24','admin_function_has','ROLE_USER','2020-11-09 06:26:26.000','2020-11-09 06:26:26.000');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('25','AdminProductSpuPage','ROLE_BIZ_MANAGER','2020-12-23 16:32:18.345','2020-12-23 16:32:18.345');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('31','actuator_endpoint_health','ROLE_ANONYMOUS','2020-12-23 16:02:01.398','2020-12-23 16:02:01.398');
insert into `authority_resource` (`id`, `resource_item_code`, `authority_item_code`, `create_time`, `update_time`) values('32','actuator_endpoint_health','ROLE_USER','2020-12-23 16:02:01.398','2020-12-23 16:02:01.398');
```

#### 初始化OAuth2的Client配置数据
```mysql
insert into `oauth2_registered_client` (`id`, `client_id`, `client_id_issued_at`, `client_secret`, `client_secret_expires_at`, `client_name`, `client_authentication_methods`, `authorization_grant_types`, `redirect_uris`, `post_logout_redirect_uris`, `scopes`, `client_settings`, `token_settings`) values('2f3f7e1f-8ee0-46ce-8d12-d427e3bdac08','oidc-client','2020-08-25 15:14:52','{bcrypt}$2a$10$v84Cecwigq73D7oLZTg2R.7y.UoTFMpXyYfTWoreuKAT6cOco9LMC',NULL,'oidc-client-name','client_secret_basic','refresh_token,client_credentials,authorization_code','http://127.0.0.1:8080/login/oauth2/code/oidc-client','http://127.0.0.1:8080/','openid,profile,email','{\"@class\":\"java.util.Collections$UnmodifiableMap\",\"settings.client.require-proof-key\":false,\"settings.client.require-authorization-consent\":true}','{\"@class\":\"java.util.Collections$UnmodifiableMap\",\"settings.token.reuse-refresh-tokens\":true,\"settings.token.id-token-signature-algorithm\":[\"org.springframework.security.oauth2.jose.jws.SignatureAlgorithm\",\"RS256\"],\"settings.token.access-token-time-to-live\":[\"java.time.Duration\",300.000000000],\"settings.token.access-token-format\":{\"@class\":\"org.springframework.security.oauth2.server.authorization.settings.OAuth2TokenFormat\",\"value\":\"self-contained\"},\"settings.token.refresh-token-time-to-live\":[\"java.time.Duration\",3600.000000000],\"settings.token.authorization-code-time-to-live\":[\"java.time.Duration\",300.000000000],\"settings.token.device-code-time-to-live\":[\"java.time.Duration\",300.000000000]}');
```
> 注：也可以通过执行程序来创建OAuth2 Client配置数据：com.walter.starry.authorizationserver.app.AuthorizationServerApplicationTests.RegisteredClientRepositoryTest.save

#### 常用SQL
```mysql
# 查看指定权限可访问的菜单（或功能）明细
SELECT ri.*
FROM resource_item ri, resource_group rg, authority_resource ar
WHERE ri.`parent_group_code` = rg.`code`
AND ar.`resource_item_code` = ri.`code`
AND rg.`type` = 1 # 1-菜单，2-功能
AND ar.`authority_item_code` IN ('ROLE_ANONYMOUS','ROLE_USER','ROLE_ADMIN')
ORDER BY rg.`seq`, rg.`id`, ri.`seq`, ri.`id`;

# 查看全部菜单（或功能）与权限之间的关系
SELECT ar.*
FROM `authority_resource` ar, `resource_item` ri, `resource_group` rg
WHERE ar.`resource_item_code` = ri.`code`
AND ri.`parent_group_code` = rg.`code`
AND rg.`type` = 1 # 1-菜单，2-功能
ORDER BY ar.id;
```

### 4.3 Elasticsearch索引（可选）
#### 创建用户信息索引
```text
PUT /authorization_server.user.v1
{
    "aliases": {
        "authorization_server.user": {}
    },
    "settings": {
        "number_of_shards": 3,
        "number_of_replicas": 1
    },
    "mappings": {
        "dynamic": "strict",
        "properties": {
            "id": {
                "type": "long"
            },
            "username": {
                "type": "keyword",
                "ignore_above": 128
            },
            "nickname": {
                "type": "text",
                "analyzer": "ik_max_word",
                "search_analyzer": "ik_smart",
                "fields": {
                    "keyword": {
                        "type": "keyword",
                        "ignore_above": 255
                    }
                }
            },
            "enabled": {
                "type": "boolean"
            },
            "account_expired": {
                "type": "boolean"
            },
            "account_locked": {
                "type": "boolean"
            },
            "credentials_expired": {
                "type": "boolean"
            },
            "expired_sessions_clean_time": {
                "type": "date",
                "format": "date_optional_time"
            },
            "create_time": {
                "type": "date",
                "format": "date_optional_time"
            },
            "update_time": {
                "type": "date",
                "format": "date_optional_time"
            },
            "authorities": {
                "type": "nested",
                "properties": {
                    "id": {
                        "type": "long"
                    },
                    "authority": {
                        "type": "keyword",
                        "ignore_above": 128
                    },
                    "create_time": {
                        "type": "date",
                        "format": "date_optional_time"
                    },
                    "update_time": {
                        "type": "date",
                        "format": "date_optional_time"
                    }
                }
            }
        }
    }
}
```

#### 索引用户信息
```text
// 为用户文档添加索引
com.walter.starry.security.ElasticsearchTest.DocumentTest.bulkIndex

// 搜索用户文档
com.walter.starry.security.ElasticsearchTest.DocumentTest.searchEsUser
```


## 5. 启动应用进程
### 5.1 按需修改以下springboot应用配置
* application.yml
```yaml
app:
  # 指定中间件的宿主机IP，便于测试
  middleware-host: 192.168.100.42
```

* redisson.yml
```yaml
singleServerConfig:
  address: "redis://192.168.100.42:6379"
```

### 5.2 启动springboot应用时，添加以下vm参数
```shell
# 启动MCP服务提供者进程
java --add-opens java.base/sun.net=ALL-UNNAMED -jar starry-mcp-server-app.jar

# 启动业务应用进程（资源服务器）
java --add-opens java.base/sun.net=ALL-UNNAMED -jar starry-business-app.jar

# 启动单点登录服务进程（授权服务器），如果业务应用需要单点登录时必须启动此进程
java --add-opens java.base/sun.net=ALL-UNNAMED -jar starry-authorization-server-app.jar
```
若使用JDK-21，在测试阶段建议加入`-Djdk.tracePinnedThreads=full`检测虚拟线程钉住在平台线程上（JDK-24+后已进行一定的修复）。

## 6. 其他
### 6.1 关于OAuth2的授权登录流程
* Step1: 用户未登录，客户端请求获取授权码
> 浏览器地址栏输入：  
> http://127.0.0.1:8080/oauth2/authorize?client_id=oidc-client&response_type=code&scope=openid+profile+email&redirect_uri=http://127.0.0.1:8080/login/oauth2/code/oidc-client

* Step2：将重定向到登录页，并输入登录账号密码登录成功

* Step3：用户选择待授权的选项，提交后跳转到重定向url且url里带上授权码（见下面示例重定向url里的code）
```text
http://127.0.0.1:8080/login/oauth2/code/oidc-client?code=KchrQNG1pmQaMdFKh1sT7QSuGhctoq1iFGkn5YySqOx_94lMU-bW01Awtc3opStsj18NP4pQiPzTH-swWtRsqVAb5zDjR1MZjHmRfqr3GT6T3hN8vYKvqXpP7J1x0sIS
```

* Step4：根据授权码，获取AccessToken、IdToken、RefreshToken
```text
[Post]      http://127.0.0.1:8080/oauth2/token
[Header]    Authorization=Basic [[[clientId]:[clientSecret]]的Base64编码值]
[Body]      code=[授权码]
            grant_type=authorization_code
            redirect_uri=[预设的重定向地址]
```

* Step5: 刷新令牌
```text
[Post]      http://127.0.0.1:8080/oauth2/token
[Header]    Authorization=Basic [[[clientId]:[clientSecret]]的Base64编码值]
[Body]      grant_type=refresh_token
            refresh_token=[刷新令牌值]
```
