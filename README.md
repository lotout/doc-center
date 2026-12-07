企业 CMS（栏目 + 文章 + 附件）

在 `doc-center` 仓库上原地演进而来：主体功能从「文件上传下载」升级为「内容管理」，
持久层从原生 MyBatis 换成 MyBatis-Plus 3.5.7，访问路径由 `/doc-center` 改为 `/cms`。
旧版完整保留在 `v1.1.1` 标签上，随时可以打包演示。

当前版本 **v2.1**：在 v2.0 基础上补齐角色/权限三表、AOP 接口级鉴权、文章审核流与批量操作、
只读 REST 接口、表单校验，以及需求分析/接口/结题报告三份文档。

技术栈：Spring 5.3.39 + Spring MVC + MyBatis-Plus 3.5.7 + JSP/JSTL + MySQL 8/9 + Tomcat 9 + JDK 17
（Maven war 工程，**不是 Spring Boot**，web.xml 显式装配）


一、两个入口，同一个 war

| 入口 | 地址 | 说明 |
|---|---|---|
| 前台 | <http://localhost:8080/cms/> | 公开访问，只展示已发布内容 |
| 后台 | <http://localhost:8080/cms/admin/login> | 需登录且角色 ≥ 编辑 |

前台不需要登录：栏目导航、文章列表、详情、搜索全部公开。

后台权限是 **RBAC**：用户 → 角色 → 权限码（`sys_user.role_id` → `sys_role` → `sys_role_permission` → `sys_permission`）。
三档角色：读者（无后台）、编辑、管理员。**改授权改数据，不改代码**。


二、功能清单

| 模块 | 能力 | 实现位置 |
|---|---|---|
| 登录注册 | 加盐摘要校验、会话固定防护、自助注册（注册即读者）、403 友好页 | `web/admin/AdminAuthController`、`web/RegisterController` |
| 权限（RBAC） | 角色/权限三张表、`@RequirePermission` 由 AOP 校验、菜单按权限码显示 | `aspect/PermissionAspect`、`common/PermissionConst`、`service/RbacService` |
| 用户与角色 | 账号分页、角色分配、启停账号、角色权限矩阵 | `web/admin/AdminUserController`、`admin/user.jsp` |
| 栏目管理 | 两级树、新增/编辑/启停/删除、code 唯一、删除前校验文章数 | `web/admin/CategoryController`、`CategoryServiceImpl` |
| 文章管理 | 列表（栏目+状态+关键字+多维排序）、富文本编辑、四态流转、数据权限、逻辑删除 | `web/admin/ArticleController`、`ArticleServiceImpl` |
| 审核流 | 编辑提交审核 → 管理员通过/退回；无审核权者保存时自动降级为待审核 | `ArticleServiceImpl#changeStatus` |
| 批量操作 | 勾选后批量提交审核/通过/退回/下架/删除，逐篇校验权限与状态 | `article-list.jsp` + `changeStatus` |
| 对外接口 | `/api/health`、`/api/categories`、`/api/articles`、`/api/auth/login`，统一 `{code,message,data}` | `web/api/*`、`dto/Result` |
| 附件管理 | 多文件上传、10MB 上限、扩展名白名单、UUID 落盘、年月+类型目录、MD5 去重、关联文章 | `web/admin/AttachmentController`、`FileInfoServiceImpl` |
| 前台 | 首页（最新 4 篇 + 各栏目 3 篇）、栏目页分页、详情页浏览量+1、标题搜索 | `web/portal/PortalController` |
| 操作日志 | 拦截器在 `postHandle` 写 `sys_log`（有成功提示才记），后台日志页按模块/关键字过滤 | `interceptor/OperationLogInterceptor`、`web/admin/LogController` |
| 附件下载审计 | 下载次数 + 最近下载时间，写 `download_log` | `aspect/DownloadLogAspect` |
| 富文本安全 | 写库前白名单过滤（script/on* 事件/伪协议），单测覆盖 | `util/HtmlSanitizer` |


三、四态流转与可见性（验收核心）

| 文章状态 | 谁能进入 | 前台首页/列表/搜索 | 前台详情 URL |
|---|---|---|---|
| 1 草稿 | 作者、管理员 | ❌ | **404** |
| 4 待审核 | 作者（只能等）、管理员（可通过/退回） | ❌ | **404** |
| 2 已发布 | 作者、管理员（可下架） | ✅ | ✅ 200，浏览量 +1 |
| 3 已下架 | 作者、管理员（可再发布） | ❌ | **404** |

前台所有查询统一走 `ArticleService#portalQuery`，其中固定
`status = 2 AND publish_time <= now()`。任何页面都不自拼条件——漏一处就泄一篇草稿。
`/api/articles` 也走同一个出口，所以接口里草稿同样是 404。


四、快速开始

### 1. 建库（一次性）

```bash
# 旧库先有（v1.1.1 的脚本）
mysql -uroot -p < sql/schema.sql
mysql -uroot -p < sql/data.sql

# 再跑 CMS 迁移与初始化
mysql -uroot -p < sql/cms-schema.sql     # 新建 cms_db，搬 sys_user / file_info，建角色/权限/文章/日志表
mysql -uroot -p < sql/cms-data.sql       # 账号、栏目、8 篇文章（5 发布 / 2 草稿 / 1 下架）
```

**已经部署过 v2.0 的库**不要重跑上面两个脚本，改跑 RBAC 升级脚本：

```bash
mysqldump -uroot -p cms_db > cms_db_backup.sql   # 先备份
mysql -uroot -p < sql/cms-rbac.sql               # 建 sys_role/sys_permission/sys_role_permission，
                                                 # sys_user.role → role_id，补 download_log 与外键
```

这些脚本里的 `ALTER` / `ADD CONSTRAINT` 不能重复执行（MySQL 不支持 `IF NOT EXISTS`），
要重来请先 `DROP DATABASE cms_db`。

### 2. 改连接

`src/main/resources/jdbc.properties`：

```properties
jdbc.url=jdbc:mysql://localhost:3306/cms_db?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
jdbc.username=root
jdbc.password=你的密码
```

上传目录仍由 `upload.properties` 的 `upload.base.path` 决定，附件磁盘结构不变。

### 3. 打包与部署

```bash
mvn clean package
# 产物 target/cms.war → 复制到 $TOMCAT_HOME/webapps/
```

部署前**必须**删掉旧的 `webapps/doc-center/` 与 `doc-center.war`，否则两个应用同时在跑。
双击 `start-server.cmd` 也可（脚本已锁 JDK 17 + Tomcat 9，并自动打开 `/cms/`）。

### 4. 账号

| 账号 | 口令 | 角色 | 能做什么 |
|---|---|---|---|
| `admin` | `123456` | 管理员 | 全部功能，含日志、他人文章 |
| `editor` | `123456` | 编辑 | 栏目 + **本人**文章；看不到日志 |
| `reader` | `123456` | 读者 | 只能看前台，进后台 403 |
| `zhangsan` / `lisi` / `wangwu` | `123456` | 管理员 / 编辑 / 读者 | 旧库搬过来的账号，附件挂在 zhangsan 名下 |

注册页 `/cms/register` 自助注册，**注册出来的账号固定是读者**——注册接口不接受角色参数，
否则公开接口就成了提权入口。要提角色由管理员在 `/cms/admin/user` 操作。


五、验收自测（部署后逐条跑）

| # | 操作 | 期望 |
|---|---|---|
| 1 | 未登录访问 `/cms/admin/article/list` | 302 到 `/cms/admin/login?redirect=…` |
| 2 | `reader` 登录后访问 `/cms/admin/index` | **403**（前台仍可正常浏览） |
| 3 | `editor` 登录看文章列表 | 只有本人的 2 篇，见不到 admin 的 |
| 4 | 新建草稿 → 打开 `/cms/detail/{id}` | **404** |
| 5 | 发布 → 首页/栏目页可见；打开详情 | 200，刷新后浏览量 +1 |
| 6 | 下架 | 前台立刻不可见，详情 404 |
| 7 | 上传 11MB / `.exe` | 413 友好页 / 列表提示「不支持的文件类型」 |
| 8 | 中文名 PDF 下载 | `filename*=UTF-8''…`，文件名不乱码 |
| 9 | `editor` 拼他人附件 id 下载 | **403** |
| 10 | 正文插入 `<script>alert(1)</script>` | 入库后标签消失（`HtmlSanitizer` 单测亦覆盖） |
| 11 | 删除有文章的栏目 | 提示「该栏目下还有 N 篇文章」 |
| 12 | 栏目 code 重复 | 提示「栏目标识已被占用」 |
| 13 | `editor` 访问 `/cms/admin/log` 与 `/cms/admin/user` | **403**（`@RequirePermission` 的 AOP 拦截） |
| 14 | `admin` 访问同上两个页面 | 200；用户页能看到「角色权限矩阵」 |
| 15 | `editor` 新建文章 → 提交审核 → 打开 `/cms/detail/{id}` | 状态变「待审核」，前台仍 **404** |
| 16 | `admin` 审核通过 → 再看详情 | 200，状态「已发布」 |
| 17 | 列表页勾选 2 篇 → 批量提交审核 | 提示「2 篇文章已提交审核」 |
| 18 | 文章列表点表头「浏览量 / 标题」排序 | 排序切换，翻页不丢排序条件 |
| 19 | `GET /cms/api/health` | `{"code":200,"data":{"status":"UP","database":"UP"…}}` |
| 20 | `GET /cms/api/articles/6`（草稿/下架） | `{"code":404,…}` |
| 21 | 注册一个账号后登录访问后台 | 302 登录成功，但 `/admin/index` 返回 403 |
| 22 | `git log --oneline` / `git tag` | 按模块提交；`v1.1.1`（旧版）、`v2.0`（CMS）、`v2.1`（RBAC） |


六、MyBatis-Plus 与 XML 的分工

> 单表 CRUD、条件分页、逻辑删除交给 MP，省样板代码；
> 联表（文章 + 栏目名 + 作者名）、聚合（附件统计、栏目文章数）、原子自增（浏览量）仍写 XML，
> 因为 Wrapper 表达不了 JOIN 与 `SET x = x + 1`。

| 文件 | 保留的语句 |
|---|---|
| `mapper/ArticleMapper.xml` | `selectAdminPage`、`selectDetail`、`increaseViewCount` |
| `mapper/CategoryMapper.xml` | `selectWithArticleCount` |
| `mapper/FileInfoMapper.xml` | `selectPageWithMeta`、`selectStats`、`increaseDownloadCount` |
| `mapper/DownloadLogMapper.xml` | `selectByDownloader` |

三个原有 Mapper 已改为 `extends BaseMapper<T>`，`SysUserMapper.xml` 直接删除。


七、目录结构

```
src/main/java/com/training/ssm/
├── annotation/   DownloadLogRecord、OperationLog、RequireRole
├── aspect/       DownloadLogAspect（附件下载审计）
├── common/       WebConst、RoleEnum、SessionUtil
├── config/       WebMvcConfig（只拦 /admin/**）、MetaHandler（审计字段填充）
├── dto/          PageResult、UploadResult、FileStats、ArticleQuery
├── entity/       SysUser、FileInfo、DownloadLog、Category、Article、SysLog
├── exception/    BusinessException
├── interceptor/  LoginInterceptor（登录态 + 角色下限 + 管理员专属路径）、
│                 OperationLogInterceptor（后台操作日志，postHandle 记账）
├── mapper/       SysUserMapper、FileInfoMapper、DownloadLogMapper、CategoryMapper、ArticleMapper、LogMapper
├── service/      7 组接口与实现（含 RbacService）
├── util/         FileUtil、Md5Util、PasswordUtil、HtmlSanitizer
├── validator/    ArticleValidator、RegisterValidator（Spring Validator，零额外依赖）
└── web/
    ├── GlobalExceptionHandler
    ├── RegisterController（/register，公开）
    ├── admin/    AdminAuthController、AdminIndexController、CategoryController、
    │             ArticleController、AttachmentController、LogController、
    │             AdminUserController（用户与角色）、UserController（改密）
    ├── api/      ArticleApiController、CategoryApiController、AuthApiController、
    │             HealthApiController、ApiExceptionHandler
    └── portal/   PortalController（/、/list/{code}、/detail/{id}、/search、/media/{id}）

src/main/webapp/WEB-INF/views/
├── common/   admin-header.jsp、admin-footer.jsp、portal-header.jsp、portal-footer.jsp
├── admin/    login、index、category、article-list、article-edit、attachment、log、password、user
├── register.jsp
├── portal/   index、list、detail、search
└── error/    403、404、500、message、upload-too-large
```


八、踩过的坑（都已修正，写下来防止复现）

| 现象 | 原因 | 处理 |
|---|---|---|
| 启动即 `NoClassDefFoundError: org/mybatis/logging/LoggerFactory` | MP 把 `mybatis-spring` 标为可选依赖，war 里没有它 | pom 显式声明 `mybatis-spring 2.1.2` |
| 所有 `baseMapper.xxx()` 抛 `Invalid bound statement` | 工厂仍用 `org.mybatis.spring.SqlSessionFactoryBean` | 换 `MybatisSqlSessionFactoryBean` |
| 拦截器 Bean 在但不生效 | `spring-mvc.xml` 里多写了 `<mvc:annotation-driven/>` | 只保留 `@EnableWebMvc` |
| 下架的文章再也查不回来 | `@TableLogic` 打在 `status` 上 | `status` 与 `deleted` 严格分离 |
| 根路径 404 或返回静态页 | 保留 `welcome-file-list` + index.jsp | 删掉，交给 `PortalController#/` |
| 登录跳转 URL 带 `;jsessionid=` | 容器 URL 重写 | `web.xml` 加 `<tracking-mode>COOKIE</tracking-mode>` |
| 编辑能打开日志页/用户管理页 | 切点只写 `@annotation`，类上的 `@RequirePermission` 不触发 | 切点补 `@within` |
| 被拒绝的操作也记了一条成功日志 | 切面 `@AfterReturning` 跑在 flash 合并之前 | 改 `HandlerInterceptor#postHandle` 记账 |
| 发布后立刻访问前台偶发 404 | `publish_time` 为 DATETIME，毫秒四舍五入到下一秒 | 写库前抹掉毫秒 |
| 首页随栏目数变慢 | 按栏目循环查库（N+1） | 窗口函数一次取完 |
| 下载审计查不到数据 | 建表脚本漏了 `download_log`，插入异常被切面吞掉 | 补表 + 补升级脚本 |
| 新增校验器后全站 500 | `component-scan` 逐包声明，漏了 `validator` 包 | 补扫描并加注释提醒 |


九、文档

| 文档 | 内容 |
|---|---|
| [`docs/需求分析.md`](docs/需求分析.md) | 背景、角色边界、核心业务场景、功能与非功能清单、验收标准 |
| [`docs/接口文档.md`](docs/接口文档.md) | 统一返回结构、6 个 REST 接口、权限码字典、联调步骤 |
| [`docs/结题报告.md`](docs/结题报告.md) | 概述、选型依据、数据库设计、功能详解、8 个重难点、安全清单、已知限制 |
| [`docs/AI协作记录.md`](docs/AI协作记录.md) | 各阶段 AI 与人工分工、被实测推翻的初版实现、可复核痕迹 |
| [`docs/IDEA运行说明.md`](docs/IDEA运行说明.md) | Tomcat 配置、账号、自检、常见报错 |
| [`docs/文件说明.md`](docs/文件说明.md) | 每个包的职责与关键类 |


十、旧版回归

```bash
git checkout v1.1.1     # 文件中心版本，可直接打包演示（库 ssm_file_db）
git switch main         # 回到主线
```

两个版本用两个库（`ssm_file_db` / `cms_db`），互不干扰；`upload/` 目录共用，附件不丢。
