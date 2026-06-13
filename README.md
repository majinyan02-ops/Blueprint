# Blueprint - AI 驱动的全栈应用生成器

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

## 项目简介

Blueprint 是一个 AI 驱动的全栈应用生成器，能够自动将自然语言需求转化为完整的前后端应用代码。只需描述您的业务需求，AI 将自动完成角色分析、模块设计、数据库建模、接口文档生成和代码编写，让您专注于业务逻辑本身。

## 核心功能

### 需求解析
- 支持自然语言需求输入和文件上传
- 自动识别系统中的用户角色及其权限
- 智能拆分功能模块，梳理业务流程

### 数据库设计
- 根据需求自动生成数据库表结构
- 支持 ER 图可视化展示
- 生成可执行的 SQL 建表语句

### 接口文档
- 自动生成 API 接口文档
- 支持 OpenAPI 规范格式
- 提供接口参数详细说明

### 代码生成
- 一键生成前后端完整代码
- 支持异步任务处理
- 生成开箱即用的 Spring Boot 后端和 Vue 前端

### 技术特性
- **流式响应**: 支持 SSE 流式返回生成内容
- **限流保护**: 基于 Resilience4j 的 API 调用限流
- **熔断机制**: 防止 AI 服务故障扩散
- **重试机制**: 自动重试失败的请求
- **缓存优化**: 缓存频繁请求结果，提升响应速度

## 技术栈

### 后端

| 技术 | 版本 | 说明 |
|------|------|------|
| Java | 17 | 运行环境 |
| Spring Boot | 3.2.5 | 基础框架 |
| MyBatis Plus | 3.5.5 | ORM 框架 |
| MySQL | 8.0+ | 数据库 |
| OkHttp | 4.12.0 | HTTP 客户端 |
| Resilience4j | 2.1.0 | 容错处理 |
| Lombok | - | 代码简化 |

### 前端

| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 3.4.0 | 前端框架 |
| Vite | 5.4.0 | 构建工具 |
| Element Plus | 2.7.0 | UI 组件库 |
| Pinia | 2.1.0 | 状态管理 |
| Vue Router | 4.3.0 | 路由管理 |
| Axios | 1.7.0 | HTTP 客户端 |
| Mermaid | 10.9.0 | 图表渲染 |
| Highlight.js | 11.9.0 | 代码高亮 |

## 项目结构

```
ai/
├── vibecoding-backend/          # 后端项目
│   ├── src/main/java/com/vibecoding/
│   │   ├── config/              # 配置类
│   │   ├── controller/          # 控制器层
│   │   ├── exception/           # 异常处理
│   │   ├── model/               # 数据模型
│   │   │   ├── dto/             # 数据传输对象
│   │   │   └── vo/              # 视图对象
│   │   ├── prompt/              # 提示词模板
│   │   ├── service/             # 业务逻辑层
│   │   └── util/                # 工具类
│   └── src/main/resources/
│       ├── prompts/             # AI 提示词文件
│       └── application.yml      # 应用配置
│
└── vibecoding-frontend/         # 前端项目
    └── src/
        ├── api/                 # API 接口
        ├── components/          # 公共组件
        ├── router/              # 路由配置
        ├── stores/              # Pinia 状态
        ├── styles/              # 全局样式
        └── views/               # 页面视图
```

## 快速开始

### 环境要求

- **JDK 17+**
- **Node.js 18+**
- **MySQL 8.0+**
- **Maven 3.8+**

### 1. 克隆项目

```bash
git clone <repository-url>
cd ai
```

### 2. 配置数据库

```sql
CREATE DATABASE vibecoding DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 3. 配置环境变量

复制 `.env.example` 为 `.env` 并填写配置：

```bash
cp .env.example .env
```

编辑 `.env` 文件，填入你的 API 密钥和数据库配置。

**优先级说明：** 系统环境变量 > `.env` 文件 > `application.yml` 默认值

### 4. 启动后端

```bash
cd vibecoding-backend
mvn spring-boot:run
```

后端服务将运行在 `http://localhost:8080`

### 5. 启动前端

```bash
cd vibecoding-frontend
npm install
npm run dev
```

前端服务将运行在 `http://localhost:5173`

## API 接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/requirement/parse` | POST | 解析文本需求 |
| `/api/requirement/upload` | POST | 上传需求文件 |
| `/api/database/design` | POST | 数据库设计 |
| `/api/apidoc/generate` | POST | 生成接口文档 |
| `/api/apidoc/generate/openapi` | POST | 生成 OpenAPI 文档 |
| `/api/erdiagram/generate` | POST | 生成 ER 图数据 |
| `/api/codegen/backend` | POST | 生成后端代码 |
| `/api/codegen/backend/async` | POST | 异步生成后端代码 |
| `/api/task/{taskId}` | GET | 查询异步任务状态 |

## 使用示例

1. 访问首页，在输入框中描述您的需求（如：在线商城系统）
2. 点击"开始生成"，系统将自动进行需求分析
3. 查看角色分析、模块设计、数据库模型和接口文档
4. 点击"生成代码"获取完整的前后端代码

## 开发指南

### 添加新的提示词模板

1. 在 `vibecoding-backend/src/main/resources/prompts/` 目录下创建 `.txt` 文件
2. 在 `PromptTemplate.java` 中定义模板加载逻辑

### 扩展 Service

1. 在 `service/` 包下创建新的 Service 类
2. 使用 `@Service` 注解标记
3. 在 Controller 中注入使用

## 配置说明

### 环境变量

| 变量名 | 说明 | 默认值 |
|--------|------|--------|
| `AI_API_KEY` | AI 服务 API 密钥 | 空（必填） |
| `AI_MODEL` | AI 模型名称 | `DeepSeek-V4-Pro` |
| `AI_BASE_URL` | AI 服务地址 | `https://ark.cn-beijing.volces.com/api/coding/v3` |
| `DB_URL` | 数据库连接地址 | `jdbc:mysql://localhost:3306/vibecoding...` |
| `DB_USERNAME` | 数据库用户名 | `root` |
| `DB_PASSWORD` | 数据库密码 | `root` |

### Resilience4j 配置

```yaml
resilience4j:
  ratelimiter:
    instances:
      aiApiLimiter:
        limitForPeriod: 10        # 每周期请求数
        limitRefreshPeriod: 60s   # 周期时长
        timeoutDuration: 0        # 超时等待
  circuitbreaker:
    instances:
      aiApiCircuitBreaker:
        failureRateThreshold: 50  # 失败率阈值
        waitDurationInOpenState: 30s
  retry:
    instances:
      aiApiRetry:
        maxAttempts: 3            # 最大重试次数
        waitDuration: 2s          # 重试间隔
```

## 常见问题

### 启动报错 "AI_API_KEY is required"
请确保已创建 `.env` 文件并配置了 `AI_API_KEY`。

### 数据库连接失败
1. 确认 MySQL 服务已启动
2. 检查 `.env` 中的数据库配置是否正确
3. 确认数据库 `vibecoding` 已创建

## 许可证

本项目基于 MIT 许可证开源，详见 [LICENSE](LICENSE) 文件。
