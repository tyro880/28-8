# 图书馆管理系统

一个基于 Spring Boot + Vue 3 的前后端分离图书馆管理系统。

## 技术栈

### 后端
- Spring Boot 2.7.18
- MyBatis Plus 3.5.3.1
- MySQL 8.0+
- Spring Security + JWT
- Druid 连接池
- Hutool 工具类

### 前端
- Vue 3.3.4
- Vite 4.4.9
- Element Plus 2.3.12
- Vue Router 4.2.4
- Pinia 2.1.6
- Axios 1.5.0

## 功能特性

### 图书管理
- 图书增删改查
- 按书名或作者搜索
- 图书分类关联
- 库存管理

### 用户系统
- 用户登录/注册
- 两种角色：管理员(admin)、读者(reader)
- 基于角色的权限控制
- JWT 身份认证

### 借阅管理
- 读者借书：校验库存、生成借阅记录
- 读者还书：更新状态、恢复库存
- 逾期自动计算罚款
- 借阅记录查询

### 图书分类
- 分类 CRUD
- 支持树形层级结构
- 图书挂到分类下

## 项目结构

```
28-8-1/
├── backend/                    # 后端项目
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/library/
│   │   │   │   ├── common/          # 通用类
│   │   │   │   │   ├── ErrorCode.java
│   │   │   │   │   └── Result.java
│   │   │   │   ├── config/          # 配置类
│   │   │   │   │   ├── CorsConfig.java
│   │   │   │   │   ├── JwtAuthenticationFilter.java
│   │   │   │   │   └── SecurityConfig.java
│   │   │   │   ├── controller/      # 控制器层
│   │   │   │   │   ├── BookController.java
│   │   │   │   │   ├── BorrowController.java
│   │   │   │   │   ├── CategoryController.java
│   │   │   │   │   └── UserController.java
│   │   │   │   ├── entity/          # 实体类
│   │   │   │   │   ├── Book.java
│   │   │   │   │   ├── BorrowRecord.java
│   │   │   │   │   ├── Category.java
│   │   │   │   │   └── User.java
│   │   │   │   ├── mapper/          # Mapper 层
│   │   │   │   │   ├── BookMapper.java
│   │   │   │   │   ├── BorrowRecordMapper.java
│   │   │   │   │   ├── CategoryMapper.java
│   │   │   │   │   └── UserMapper.java
│   │   │   │   ├── service/         # Service 层
│   │   │   │   │   ├── impl/
│   │   │   │   │   │   ├── BookServiceImpl.java
│   │   │   │   │   │   ├── BorrowServiceImpl.java
│   │   │   │   │   │   ├── CategoryServiceImpl.java
│   │   │   │   │   │   └── UserServiceImpl.java
│   │   │   │   │   ├── BookService.java
│   │   │   │   │   ├── BorrowService.java
│   │   │   │   │   ├── CategoryService.java
│   │   │   │   │   └── UserService.java
│   │   │   │   ├── util/            # 工具类
│   │   │   │   │   └── JwtUtils.java
│   │   │   │   └── LibraryApplication.java
│   │   │   └── resources/
│   │   │       └── application.yml
│   └── pom.xml
├── frontend/                   # 前端项目
│   ├── src/
│   │   ├── api/               # API 接口
│   │   │   ├── book.js
│   │   │   ├── borrow.js
│   │   │   ├── category.js
│   │   │   └── user.js
│   │   ├── router/            # 路由配置
│   │   │   └── index.js
│   │   ├── store/             # 状态管理
│   │   │   └── user.js
│   │   ├── utils/             # 工具类
│   │   │   └── request.js
│   │   ├── views/             # 视图组件
│   │   │   ├── BookManage.vue
│   │   │   ├── Books.vue
│   │   │   ├── BorrowManage.vue
│   │   │   ├── CategoryManage.vue
│   │   │   ├── Home.vue
│   │   │   ├── Layout.vue
│   │   │   ├── Login.vue
│   │   │   ├── Profile.vue
│   │   │   ├── Register.vue
│   │   │   └── UserManage.vue
│   │   ├── App.vue
│   │   └── main.js
│   ├── index.html
│   ├── package.json
│   └── vite.config.js
├── sql/
│   └── library.sql           # 数据库脚本
└── README.md
```

## 环境要求

- JDK 1.8+
- Node.js 16+
- MySQL 8.0+
- Maven 3.6+

## 快速开始

### 第一步：数据库准备

1. 创建数据库并导入脚本：

```bash
# 登录 MySQL
mysql -u root -p

# 执行 SQL 脚本
source d:/Users/Desktop/solo\ coder/28-8-1/sql/library.sql
```

或者使用 MySQL 客户端工具（如 Navicat、DataGrip）直接执行 `sql/library.sql` 文件。

2. 修改数据库连接配置（如果需要）：

编辑 `backend/src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/library_system?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
    username: root
    password: your_password  # 修改为你的数据库密码
```

### 第二步：启动后端

方式一：使用 IDE（推荐）

1. 用 IntelliJ IDEA 打开 `backend` 目录
2. 等待 Maven 自动下载依赖
3. 运行 `LibraryApplication.java` 主类

方式二：使用命令行

```bash
cd backend

# 下载依赖并打包
mvn clean install -DskipTests

# 运行项目
mvn spring-boot:run
```

后端服务将在 `http://localhost:8080` 启动。

### 第三步：启动前端

```bash
cd frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev
```

前端服务将在 `http://localhost:3000` 启动。

### 第四步：访问系统

打开浏览器访问：`http://localhost:3000`

## 测试账号

数据库脚本中已预置以下测试账号：

| 用户名 | 密码 | 角色 | 说明 |
|--------|------|------|------|
| admin | admin123 | 管理员 | 拥有所有权限 |
| reader1 | reader123 | 读者 | 普通用户，可借阅图书 |
| reader2 | reader123 | 读者 | 普通用户 |

## 数据库表设计

### user（用户表）
- 存储用户信息，支持管理员和读者两种角色
- 使用 BCrypt 加密存储密码

### category（图书分类表）
- 支持多级分类结构
- 通过 parent_id 实现层级关系

### book（图书表）
- 存储图书基本信息
- 关联分类表
- 维护总库存和可借数量

### borrow_record（借阅记录表）
- 记录借阅历史
- 支持逾期状态和罚款计算

## 功能说明

### 管理员功能
- 图书管理：增删改查、上架下架
- 分类管理：增删改查、树形结构
- 用户管理：启用禁用、重置密码
- 借阅管理：查看所有借阅记录、还书操作

### 读者功能
- 浏览图书列表、搜索图书
- 借阅图书（最多 5 本，期限 30 天）
- 归还图书
- 查看个人借阅记录
- 修改个人信息和密码

## API 接口

后端 API 前缀：`/api`

### 用户相关
- POST /api/user/login - 用户登录
- POST /api/user/register - 用户注册
- GET /api/user/info - 获取当前用户信息
- GET /api/user/list - 用户列表（管理员）
- PUT /api/user/status/{id} - 更新用户状态
- PUT /api/user/reset-password/{id} - 重置密码

### 图书相关
- GET /api/book/list - 图书列表
- GET /api/book/search - 搜索图书
- GET /api/book/{id} - 图书详情
- POST /api/book/add - 新增图书
- PUT /api/book/update - 更新图书
- DELETE /api/book/{id} - 删除图书

### 分类相关
- GET /api/category/list - 分类列表
- GET /api/category/tree - 分类树
- POST /api/category/add - 新增分类
- PUT /api/category/update - 更新分类
- DELETE /api/category/{id} - 删除分类

### 借阅相关
- POST /api/borrow/borrow - 借阅图书
- POST /api/borrow/return/{recordId} - 归还图书
- GET /api/borrow/my - 我的借阅记录
- GET /api/borrow/list - 借阅列表
- GET /api/borrow/active-count - 活跃借阅数量

## 注意事项

1. **密码加密**：系统使用 BCrypt 加密密码，数据库中存储的是加密后的密码
2. **JWT Token**：登录后返回的 Token 需要在后续请求的 Header 中携带
3. **跨域处理**：前端通过 Vite 代理解决跨域问题，生产环境需配置 Nginx 或后端 CORS
4. **借阅规则**：
   - 每人最多同时借阅 5 本
   - 借阅期限 30 天
   - 逾期每天罚款 0.5 元

## 生产部署

### 后端打包

```bash
cd backend
mvn clean package -DskipTests
```

生成的 jar 包位于：`backend/target/library-system-1.0.0.jar`

运行：
```bash
java -jar library-system-1.0.0.jar
```

### 前端打包

```bash
cd frontend
npm run build
```

生成的静态文件位于：`frontend/dist`

将 dist 目录部署到 Nginx 等 Web 服务器。

## 开发说明

### 后端开发规范
- 采用三层架构：Controller -> Service -> Mapper
- 使用 MyBatis Plus 简化数据库操作
- 统一返回 Result 包装类
- 使用 Spring Security + JWT 进行认证授权

### 前端开发规范
- 使用 Vue 3 Composition API
- 使用 Element Plus UI 组件库
- 使用 Pinia 进行状态管理
- 使用 Axios 封装 HTTP 请求
- 路由守卫控制页面访问权限

## 许可证

MIT License
