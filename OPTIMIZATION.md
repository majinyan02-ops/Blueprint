# Blueprint v1.0 优化清单

## 问题分类

### 1. 安全问题

#### 1.1 API 密钥硬编码（已修复）
- **文件**: `vibecoding-backend/src/main/resources/application.yml`
- **问题**: API 密钥直接写在配置文件中
- **修复方案**: 
  - 使用环境变量 `${AI_API_KEY:}`
  - 添加 dotenv-java 依赖读取 `.env` 文件
  - 在 `VibecodingApplication.java` 中初始化加载
- **优先级**: 系统环境变量 > `.env` 文件 > `application.yml` 默认值
- **状态**: ✅ 已完成
- **更新时间**: 2026-06-13

#### 1.2 CORS 配置过于宽松
- **文件**: `vibecoding-backend/src/main/java/com/vibecoding/config/CorsConfig.java`
- **问题**: `addAllowedOriginPattern("*")` 允许所有来源
- **修复方案**: 生产环境限制为具体域名，或通过环境变量配置允许的域名列表

### 2. 代码质量问题

#### 2.1 CodeGenController 使用 Map 接收参数
- **文件**: `CodeGenController.java:30`
- **问题**: 使用 `Map<String, Object>` 而非强类型 DTO
- **修复方案**: 创建 `CodeGenRequest` DTO 类

#### 2.2 异步任务无持久化
- **文件**: `AsyncTaskService.java:21`
- **问题**: 使用 `ConcurrentHashMap` 存储任务，重启后丢失
- **修复方案**: 使用 Redis 或数据库存储任务状态

#### 2.3 进度模拟浪费资源
- **文件**: `AsyncTaskService.java:198-215`
- **问题**: 每个任务创建独立线程模拟进度
- **修复方案**: 使用 `ScheduledExecutorService` 统一管理进度更新

### 3. 前端问题

#### 3.1 API 地址硬编码
- **文件**: `src/api/index.js:4`
- **问题**: `BASE_URL` 写死 `http://localhost:8080`
- **修复方案**: 使用环境变量 `import.meta.env.VITE_API_BASE_URL`

#### 3.2 sessionStorage 数据量过大
- **文件**: `src/stores/requirement.js`
- **问题**: 整个对象存入 sessionStorage 可能超限
- **修复方案**: 只存储关键 ID，数据通过 API 获取

### 4. 架构建议

#### 4.1 缺少请求日志
- **修复方案**: 添加请求/响应拦截器

#### 4.2 缺少健康检查
- **修复方案**: 添加 `/actuator/health` 端点

#### 4.3 缺少接口版本控制
- **修复方案**: 使用 `/api/v1/` 前缀

#### 4.4 输入校验不完整
- **文件**: `CodeGenController.java`
- **修复方案**: 添加 `@Valid` 注解验证请求参数

### 5. 前端代码生成（已完善）

- **状态**: ✅ 已完成
- **更新时间**: 2026-06-13

**已完成内容：**
- 添加 `frontend-code-generator.txt` 提示词模板
- 完善 `BackendCodeGenerateService.generateFrontend()` 方法
- 添加 `AsyncTaskService.generateFrontendCodeAsync()` 异步方法
- 添加 `CodeGenController /frontend/async` 接口
- 更新前端 API 和 Store 支持前端代码生成

---

## 版本规划

| 版本 | 内容 | 状态 |
|------|------|------|
| v1.0 | 核心功能 + 修复 API Key 硬编码 | ✅ 已完成 |
| v1.1 | 代码质量优化（DTO、校验） | ⏳ 待开始 |
| v1.2 | 前端优化（环境变量、存储） | ⏳ 待开始 |
| v2.0 | 架构升级（Redis、版本控制） | ⏳ 待开始 |

---

*创建时间: 2026-06-13*
