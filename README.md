# 田野档案 · 农产品产地溯源管理平台

**一个面向消费者、农户和管理员的前后端分离毕业设计项目。**

从农户入驻、基地和产品建档、批次生产记录，到完整性评价、材料审核、二维码溯源与发布后物流，形成农产品信息登记、监管和公开查询的业务闭环。


## 目录

- [项目功能](#项目功能)
- [系统页面展示](#系统页面展示)
- [系统架构与技术栈](#系统架构与技术栈)
- [从零部署](#从零部署)
- [完整业务演示](#完整业务演示)
- [数据库设计](#数据库设计)
- [测试与构建](#测试与构建)
- [部署与常见问题](#部署与常见问题)

## 项目功能

### 公众端（无需登录）

| 功能 | 说明 |
| --- | --- |
| 平台首页 | 已公开批次概览、近六个月发布趋势、分类及地区分布、公告动态 |
| 溯源查询 | 输入溯源码或打开二维码链接，查询已审核发布且有效的批次 |
| 溯源档案 | 产品、品种、基地、产地、种植与采收信息、批次编号及发布日期 |
| 生产流通时间线 | 农事、采收、质检、审核前流通记录以及可公开照片 |
| 发布后物流 | 展示农户追加的物流事件、公开城市和登记时间 |
| 公告 | 查询已发布且未过期的公告列表、详情 |
| 农户申请 | 提交个人农户或合作社入驻申请及私有资质材料 |

### 农户端（审核通过后登录）

| 功能 | 说明 |
| --- | --- |
| 工作台 | 本人业务数据概览和各业务入口 |
| 基地管理 | 新增、编辑、启用和停用本人种植基地 |
| 产品管理 | 新增、编辑、启用和停用本人产品档案，关联正式分类 |
| 批次管理 | 基于本人有效基地及产品创建批次、维护草稿、提交审核、驳回后整改 |
| 生产记录 | 农事、采收、质检、审核前流通记录及关联照片 |
| 完整性评价 | 查看六项规则评分、缺失项、质检材料提示 |
| 二维码标签 | 生成批次公开查询二维码，可打印标签；农户可借助溯源码定位本人批次 |
| 发布后物流 | 已发布批次的原始审核记录锁定，农户仅可追加后续物流节点 |

### 管理员端

| 功能 | 说明 |
| --- | --- |
| 概览工作台 | 农户、基地、产品、批次统计，待审事项及 ECharts 业务图表 |
| 入驻审核 | 核对资质材料，批准或驳回农户申请 |
| 基地与档案监管 | 查询基地、产品、批次和生产记录，查看详情 |
| 分类管理 | 维护正式农产品分类、排序及启停状态 |
| 批次审核 | 查看完整性评价、质检报告编号和关联凭证，批准发布或驳回，保存审核记录与评价快照 |
| 物流监管 | 查询已发布批次追加的物流节点及内部详情 |
| 公告管理 | 创建、编辑、发布、撤回、置顶与设置过期时间 |

### 业务流程与权限

```mermaid
flowchart TD
    A[农户申请入驻] --> B{管理员资质审核}
    B -->|批准| C[农户登录并建立基地和产品档案]
    B -->|驳回| A
    C --> D[新建批次并登记生产与流通记录]
    D --> E[提交管理员审核]
    E --> F{完整性与质检材料核对}
    F -->|驳回| D
    F -->|批准发布| G[公众查询溯源码或二维码]
    G --> H[农户追加发布后物流]
    H --> G
```

后台采用 Session 登录、BCrypt 密码哈希、角色校验、写操作 CSRF 校验以及农户数据归属限制。游客只查询公开信息，不直接访问私有资质材料、联系方式、内部审核意见或详细物流地址。公开与内部接口分离。

## 系统页面展示

### 1. 溯源查询页面

> **溯源查询页面** —— 输入有效溯源码，展示农产品与基地信息、生产时间线、公开照片及发布后物流。
 ![溯源查询页面](docs/screenshots/02-public-trace.png) 

### 2. 管理员主界面

> **管理员主界面** —— 展示管理后台导航、业务统计指标、待处理事项及可视化图表。
 ![管理员主界面](docs/screenshots/15-admin-dashboard.png) 

### 3. 农户主界面

> **农户主界面** —— 展示农户工作台、本人档案、批次概况及快捷操作入口。
 ![农户主界面](docs/screenshots/06-farmer-workspace.png) 

## 系统架构与技术栈

```mermaid
flowchart LR
    U[公众 / 农户 / 管理员] --> V[Vue 2 SPA · 8081]
    V -->|同源 /api 代理| S[Spring Boot REST API · 8080]
    S --> M[MyBatis-Plus]
    M --> DB[(MySQL · 3306)]
    S --> FS[本地私有资质与溯源照片]
```

| 层次 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot 3.5.16、MyBatis-Plus 3.5.17、Maven、Spring Security Crypto |
| 前端 | Vue 2.7.16、Vue Router 3.6.5、Element UI 2.15.14、Axios 1.7.9、Vue CLI 5.0.9 |
| 可视化与标签 | ECharts 5、qrcode 1.5.4 |
| 数据库 | MySQL 8.0，原脚本基准 8.0.36，utf8mb4 |
| 测试 | JUnit / Spring Boot Test、Node.js 内置 test runner |

```text
agri-traceability-system/
├── README.md                           # 项目说明及部署指南
├── requirements.txt                    # 运行环境版本清单
├── backend/
│   ├── pom.xml                         # Maven 后端依赖
│   ├── application-local.yml.example   # 可复制的本地配置模板
│   └── src/                            # Java 后端、Mapper、测试
├── frontend/
│   ├── package.json                    # 前端依赖声明
│   ├── package-lock.json               # npm 可复现依赖树
│   ├── vue.config.js                   # 8081 前端、8080 API 代理
│   ├── src/                            # 页面、路由、API、组件
│   └── tests/                          # 前端回归测试
├── sql/
│   ├── 00_init_database.sql             # 新安装唯一必需 SQL
│   ├── 01 ... 12                       # 历史迁移、演示、核查与清理脚本
│   └── V2.0.0_正式业务数据导入.sql      # 历史业务数据，不用于新安装
└── docs/
    ├── screenshots/                    # 项目实机截图
    └── ...                             # 历史设计文档
```

## 从零部署

以下以 Windows PowerShell + MySQL 本地部署为例，Linux/macOS 也可使用同样的 Maven/npm/MySQL 命令。必须先初始化数据库，再启动后端和前端。无需安装 Python、Redis 或全局 Vue CLI。

### 第一步：安装环境

| 软件 | 建议版本 | 检查命令 |
| --- | --- | --- |
| Git | 2.x | `git --version` |
| JDK | 17 | `java -version` |
| Maven | 3.9.x | `mvn -v` |
| MySQL Server + Client | 8.0.36（8.0 系列） | `mysql --version` |
| Node.js | 22.x | `node -v` |
| npm | 10.x | `npm -v` |

确认 JDK、Maven、MySQL Client、Node.js 已加入 PATH，MySQL 服务已启动。IDEA 或 VS Code、SQLyog 或 MySQL Workbench 均为可选工具。首次下载依赖需要访问 Maven 与 npm 软件仓库。

### 第二步：克隆项目

```bash
git clone https://github.com/1159658813/agri-traceability-system.git
cd agri-traceability-system
```

当前项目已合并至 `main` 主分支，并正式发布 `v2.0.1` 版本。默认克隆主分支即可获取当前项目代码。

如需获取 V2.0.1 正式发布版本，可执行：

```bash
git checkout v2.0.1
```

### 第三步：一键初始化 MySQL

**全新安装只需执行 [sql/00_init_database.sql](sql/00_init_database.sql)。无需依次执行 01–12。不要在已有业务库上把该文件作为升级脚本使用。** 本脚本创建 `agri_traceability` 数据库、17 张表、30 个正式分类和 6 条完整性规则，不导入旧账号或真实业务记录，不执行清理历史数据。

从仓库根目录打开 PowerShell：

```powershell
mysql -u root -p --default-character-set=utf8mb4
```

输入自己 MySQL 的 root 密码。进入 MySQL 交互命令行后执行：

```sql
SOURCE sql/00_init_database.sql;
```

如 SOURCE 的相对路径无法解析，改用文件的完整绝对路径，Windows 路径用正斜杠。例如 `SOURCE D:/projects/agri-traceability-system/sql/00_init_database.sql;`。也可在 SQLyog / MySQL Workbench 中以 UTF-8 打开该文件，连接本地 MySQL 后执行**整个文件**。

全新数据库末尾自检应返回：

| 字段 | 初始值 |
| --- | ---: |
| table_count | 17 |
| category_count | 30 |
| rule_count | 6 |
| total_weight | 100.00 |
| user_count | 0 |

推荐创建仅用于本项目的数据库账号。在同一个 MySQL 会话中执行下列语句，**先自行替换示例密码**：

```sql
CREATE USER 'agritrace_app'@'127.0.0.1' IDENTIFIED BY 'REPLACE_WITH_YOUR_DB_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE ON agri_traceability.* TO 'agritrace_app'@'127.0.0.1';
EXIT;
```

如果该用户名已存在，使用已有账号及正确密码并确认数据库权限，不要重复创建。这里使用 MySQL 管理员执行初始化，应用账号日常只需业务读写权限。账号主机必须与 JDBC 连接匹配。

### 第四步：配置并启动后端

回到仓库根目录，复制本地配置模板：

```powershell
Copy-Item backend/application-local.yml.example backend/src/main/resources/application-local.yml
```

Linux/macOS 对应命令为：

```bash
cp backend/application-local.yml.example backend/src/main/resources/application-local.yml
```

打开 `backend/src/main/resources/application-local.yml`，将数据源中的用户名和密码改为第三步实际创建的数据库账号。默认连接地址为 `127.0.0.1:3306/agri_traceability`；如果 MySQL 端口不同，同步修改 JDBC URL。特殊字符密码请按 YAML 字符串规则正确引用。该配置文件已经被 Git 忽略，不要提交真实密码。

**首次启动需要创建管理员。** 项目已有 `AdminBootstrap`，通过环境变量读取新的管理员账号和密码，并保存 BCrypt 哈希，不需要手工插入用户或修改哈希。

PowerShell（在仓库根目录执行，密码请自行设置，不要沿用占位）：

```powershell
$env:APP_BOOTSTRAP_ADMIN_USERNAME = "admin_local"
$env:APP_BOOTSTRAP_ADMIN_PASSWORD = "REPLACE_WITH_YOUR_ADMIN_PASSWORD"
cd backend
mvn spring-boot:run
```

Linux/macOS：

```bash
export APP_BOOTSTRAP_ADMIN_USERNAME=admin_local
export APP_BOOTSTRAP_ADMIN_PASSWORD='REPLACE_WITH_YOUR_ADMIN_PASSWORD'
cd backend
mvn spring-boot:run
```

管理员用户名需以英文字母开头、4–50 位字母/数字/下划线；密码须为 6–128 位，建议自行设定至少 12 位的强密码。日志出现“本地管理员账号创建成功”后，按 Ctrl+C 停止服务，清除两个环境变量并重新启动：

```powershell
Remove-Item Env:APP_BOOTSTRAP_ADMIN_USERNAME
Remove-Item Env:APP_BOOTSTRAP_ADMIN_PASSWORD
mvn spring-boot:run
```

Bash 使用 `unset APP_BOOTSTRAP_ADMIN_USERNAME APP_BOOTSTRAP_ADMIN_PASSWORD` 后重新运行 `mvn spring-boot:run`。此初始化不会重置已存在用户名的密码；请勿在日常使用中重复设置。如果采用 IDEA，可将 `backend/pom.xml` 导入为 Maven 项目，使用 JDK 17，首次在运行配置中设置上述两个环境变量，启动 `com.agritrace.backend.AgriTraceabilityApplication`，创建成功后移除变量并重新启动。

访问 http://127.0.0.1:8080/api/system/status，正常返回含 `code: 200` 的 JSON，说明 HTTP 服务已启动；登录管理员后台后再通过系统连接状态验证数据库可用。不要直接以未登录状态访问受保护的数据库检查接口。

### 第五步：安装并启动前端

另开一个终端，从项目根目录执行：

```powershell
cd frontend
npm ci
npm run serve
```

`npm ci` 按已提交的锁文件安装依赖。保持后端运行，浏览器打开 **http://127.0.0.1:8081/**。登录使用第四步自己创建的管理员账号，农户通过公众入口申请，不存在预置的万能账号。

开发服务器通过 `frontend/vue.config.js` 将同源 `/api` 转发至 `http://127.0.0.1:8080`。一般不需要额外配置 CORS，前后端访问统一使用前端地址，不要混用 localhost 与 127.0.0.1。

| 入口 | 本地地址 |
| --- | --- |
| 公众首页 | http://127.0.0.1:8081/ |
| 溯源查询 | http://127.0.0.1:8081/search |
| 公告 | http://127.0.0.1:8081/notices |
| 农户申请 | http://127.0.0.1:8081/farmer-apply |
| 统一登录 | http://127.0.0.1:8081/login |
| 农户工作台 | http://127.0.0.1:8081/farmer |
| 管理员后台 | http://127.0.0.1:8081/manage |

## 完整业务演示

新安装后图表为零、列表为空属于正常状态。为了展示完整功能，请按下列步骤在本地录入一套明确标记为练习的数据，不要使用他人真实证件和联系电话，不要将练习数据当作真实检测结果公开。

1. 在公众端提交一条农户入驻申请（系统支持 PDF、PNG、JPEG 资质文件，最大 5 MB；使用有权使用的演示材料）。
2. 用管理员账号登录，进入入驻审核，核对申请并批准；退出后登录新的农户账号。
3. 新增并启用一条基地档案及一条产品档案，产品名称、品种和分类等按实际情况填写。
4. 创建批次，选择该基地和产品，填写种植及预计采收等信息。查看系统生成的批次编号、溯源码和二维码标签。
5. 在该批次的生产与流通记录页面分别录入农事、采收、质检、流通记录；质检记录应有时间、项目、机构、报告编号、通过结论以及关联的可读凭证照片（JPEG/PNG，最大 5 MB）。完整性不足时查看缺失项并补全。
6. 提交批次后登录管理员后台，在批次审核中查看评分及质检材料并确认；只在满足系统发布要求时批准发布。驳回的批次可由农户整改后重新提交。
7. 使用已发布批次的溯源码在公众端查询，验证产品、产地、生产流通时间线与公开照片。未发布批次不得被游客查询。
8. 农户登录后对已发布批次追加物流节点，并在管理员物流监管及公众物流时间线中检查同步结果。
9. 管理员创建并发布公告，查看公众首页与公告列表；验证管理员和公众统计页面的数据变化。

> 本版本保留现有发布校验规则，不要求历史已发布数据补到满分。本地新建并审核发布的批次仍须符合代码中的完整性和质检凭证要求。空数据库不会自动产生用于展示的账号、产品、批次或图片。

## 数据库设计

数据库名称：`agri_traceability`。所有业务表使用 InnoDB、utf8mb4；通过主键、唯一约束、外键及检查约束维护关系。

| 模块 | 数据表 |
| --- | --- |
| 用户与入驻 | `sys_user`、`farmer_application` |
| 基地与产品 | `planting_base`、`product_category`、`agri_product`、`origin_profile` |
| 总批次 | `trace_batch` |
| 生产记录 | `farm_record`、`harvest_record`、`quality_inspection`、`circulation_record` |
| 附件与材料 | `trace_attachment` |
| 发布审核 | `batch_audit`、`completeness_rule`、`completeness_result` |
| 发布后物流 | `published_logistics_event` |
| 公告 | `sys_notice` |

完整性规则初始权重：

| 内容 | 权重 |
| --- | ---: |
| 有效种植基地 | 15 |
| 有效农产品 | 10 |
| 农事记录 | 20 |
| 采收记录 | 20 |
| 质检记录 | 20 |
| 流通记录 | 15 |
| 合计 | 100 |

### SQL 文件选用规则

| 文件 | 用途 |
| --- | --- |
| `00_init_database.sql` | 全新安装，只执行它 |
| `01`–`05`、`08`、`09` | 历史建表、增量迁移及默认分类/规则；其新安装必需内容已并入 00 |
| `06`、`07` | 历史演示数据及清理，不用于部署 |
| `10`、`11` | 历史数据核查及清理预览，不是初始化依赖 |
| `12` | 针对原开发数据库已确认的清理，包含删除，不要在新环境执行 |
| `V2.0.0_正式业务数据导入.sql` | 原开发环境历史业务数据，不适用于全新部署 |

00 仅补齐必要字典，不覆盖现存分类排序状态或规则权重，不删表、不删业务数据；但不会迁移或修复已有旧表结构。已有数据库需先备份并依据真实版本规划迁移。

### 文件存储

数据库保存附件元数据，文件本体由后端保存在运行服务的系统用户目录：

- 农户私有资质：`~/.agri-traceability/private-proofs/`（固定在运行用户家目录）。
- 溯源照片：`~/.agri-traceability/trace-photos/`（可用 `agritrace.photo-directory` 配置覆盖）。

迁移和备份时同时保存数据库和对应文件目录。不要将这些目录直接映射为公开静态资源，也不要提交到 Git。公开照片通过业务接口进行访问控制。

## 测试与构建

从项目根目录分别运行下列命令：

```powershell
cd backend
mvn test
mvn clean package
```

后端打包文件为 `backend/target/backend-0.0.1-SNAPSHOT.jar`。要运行 JAR，应确保打包时已有正确的本地配置或在启动时通过环境变量提供数据源配置。不要分发打包了本地密码的 JAR；发布前移除本地配置后重新打包。

```powershell
cd frontend
node --test tests/*.test.mjs
npm run build
```

上面前端命令须从根目录进入 frontend（另开终端，或者先返回根目录）。如果 Windows 对通配符处理有问题，改用 `node --test`（在 frontend 目录运行）。构建成功后生成 `frontend/dist/`。

## 部署与常见问题

### 非本机访问与生产构建

本地演示默认只监听前端的 127.0.0.1:8081，适合答辩及在电脑浏览器测试二维码链接。本机生成的 127.0.0.1/localhost 二维码不能让另一台手机访问电脑。

若要部署到局域网或服务器，应将前端构建产物部署到 Web 服务器站点根目录，配置：

- 静态资源根目录为 `frontend/dist/`，Vue Router history 模式必须将不存在的页面路径回退到 `index.html`。
- 同源 `/api/` 反向代理至实际 Spring Boot 后端（默认 8080），保留请求路径、Cookie 和请求体。
- 后端使用独立数据库用户及环境变量；文件目录需可写且持久化，数据库不直接暴露到公网。
- 公开部署应使用 HTTPS、适当防火墙、备份及额外的生产环境安全检查。
- 使用可从目标设备访问的实际站点根地址；可在构建时设 `VUE_APP_TRACE_BASE_URL`（如真实 HTTPS 域名），否则二维码使用当前浏览器站点地址。

例如在服务器上以 Nginx 托管前端，假设后端也在服务器本机 8080：

```nginx
server {
    listen 80;
    server_name _;
    root /var/www/agri-traceability/dist;
    index index.html;
    client_max_body_size 6m;

    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-Proto $scheme;
    }

    location / {
        try_files $uri $uri/ /index.html;
    }
}
```

这是局域网 HTTP 部署示例，公网应配置站点域名、证书及 HTTPS 后再开放。后端 JAR 可使用环境变量 `SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD` 配置，并通过 `java -jar backend-0.0.1-SNAPSHOT.jar` 启动；首次创建管理员与本地方式相同。

### 常见问题

| 问题 | 排查方式 |
| --- | --- |
| 后端启动报数据库连接失败 | 确认 MySQL 服务已启动、JDBC 端口和库名正确、账号密码及授权正确 |
| SQL 导入乱码或排序规则报错 | 使用 UTF-8、MySQL 8.0，避免用 MySQL 5.7 或 MariaDB 导入 |
| 首次数据库只有规则和分类 | 正常，业务数据需自行录入；管理员由启动环境变量创建 |
| 管理员无法登录 | 确认首启日志、用户名及密码，初始化不会覆盖已有同名账号 |
| 前端未连接后端 | 首先访问后端状态接口，然后确认前端使用 8081 与代理配置；确认数据库连接和后台登录 |
| npm 或 Maven 依赖下载失败 | 检查版本、网络代理、软件仓库可用性；保留项目锁文件 |
| npm 显示 notice 或 DeprecationWarning | 若服务正常启动且构建通过，可暂时忽略，不需要盲目升级依赖 |
| 质检凭证未通过 | 检查相关质检记录的时间、项目、机构、报告号、PASS 结论以及关联可读照片是否存在 |
| 迁移数据库后照片不可见 | 一并迁移文件目录并保留文件与数据库中的对应关系 |
| 二维码手机无法访问 | 本地回环地址无法从手机访问；设置局域网或 HTTPS 站点地址后重新生成标签 |
| 部署后刷新页面 404 | Nginx 等服务器需配置 SPA history 回退 |


