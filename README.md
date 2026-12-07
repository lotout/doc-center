企业 CMS（栏目 + 文章 + 附件）

在 `doc-center` 仓库上原地演进而来：主体功能从「文件上传下载」升级为「内容管理」，
持久层从原生 MyBatis 换成 MyBatis-Plus 3.5.7，访问路径由 `/doc-center` 改为 `/cms`。
旧版完整保留在 `v1.1.1` 标签上，随时可以打包演示。

技术栈：Spring 5.3.39 + Spring MVC + MyBatis-Plus 3.5.7 + JSP/JSTL + MySQL 8/9 + Tomcat 9 + JDK 17
（Maven war 工程，**不是 Spring Boot**，web.xml 显式装配）


一、两个入口，同一个 war

| 入口 | 地址 | 说明 |
|---|---|---|
| 前台 | <http://localhost:8080/cms/> | 公开访问，只展示已发布内容 |
| 后台 | <http://localhost:8080/cms/admin/login> | 需登录且角色 ≥ 编辑 |

前台不需要登录：栏目导航、文章列表、详情、搜索全部公开。
后台的权限分三档（`sys_user.role`）：读者 0 / 编辑 1 / 管理员 2。


二、功能清单

| 模块 | 能力 | 实现位置 |
|---|---|---|
| 登录与角色 | 加盐摘要校验、会话固定防护、角色下限、403 友好页 | `web/admin/AdminAuthController`、`interceptor/LoginInterceptor`、`common/RoleEnum` |
| 栏目管理 | 两级树、新增/编辑/启停/删除、code 唯一、删除前校验文章数 | `web/admin/CategoryController`、`CategoryServiceImpl` |
| 文章管理 | 列表（栏目+状态+关键字）、富文本编辑、三态流转、数据权限、逻辑删除 | `web/admin/ArticleController`、`ArticleServiceImpl` |
| 附件管理 | 多文件上传、10MB 上限、扩展名白名单、UUID 落盘、年月+类型目录、MD5 去重、关联文章 | `web/admin/AttachmentController`、`FileInfoServiceImpl` |
| 前台 | 首页（最新 4 篇 + 各栏目 3 篇）、栏目页分页、详情页浏览量+1、标题搜索 | `web/portal/PortalController` |
| 操作日志 | 拦截器在 `postHandle` 写 `sys_log`（有成功提示才记），后台日志页按模块/关键字过滤 | `interceptor/OperationLogInterceptor`、`web/admin/LogController` |
| 附件下载审计 | 下载次数 + 最近下载时间，写 `download_log` | `aspect/DownloadLogAspect` |
| 富文本安全 | 写库前白名单过滤（script/on* 事件/伪协议），单测覆盖 | `util/HtmlSanitizer` |


三、三态可见性（验收核心）

| 文章状态 | 后台列表 | 后台可编辑 | 前台首页/列表/搜索 | 前台详情 URL |
|---|---|---|---|---|
| 1 草稿 | ✅ | ✅ | ❌ | **404** |
| 2 已发布 | ✅ | ✅ | ✅ | ✅ 200，浏览量 +1 |
| 3 已下架 | ✅ | ✅ | ❌ | **404** |

前台所有查询统一走 `ArticleService#portalQuery`，其中固定
`status = 2 AND publish_time <= now()`。任何页面都不自拼条件——漏一处就泄一篇草稿。


四、快速开始

### 1. 建库（一次性）

```bash
# 旧库先有（v1.1.1 的脚本）
mysql -uroot -p < sql/schema.sql
mysql -uroot -p < sql/data.sql

# 再跑 CMS 迁移与初始化
mysql -uroot -p < sql/cms-schema.sql     # 新建 cms_db，搬 sys_user / file_info 并加字段
mysql -uroot -p < sql/cms-data.sql       # 账号、栏目、8 篇文章（5 发布 / 2 草稿 / 1 下架）
```

`cms-schema.sql` 里的 `ALTER` 不能重复执行（MySQL 不支持 `ADD COLUMN IF NOT EXISTS`），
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
| `zhangsan` / `lisi` / `wangwu` | `123456` | 2 / 1 / 0 | 旧库搬过来的账号，附件挂在 zhangsan 名下 |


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
| 13 | `git tag` | `v1.1.1`（旧版）与 `v2.0`（CMS） |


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
├── service/      6 组接口与实现
├── util/         FileUtil、Md5Util、PasswordUtil、HtmlSanitizer
└── web/
    ├── GlobalExceptionHandler
    ├── admin/    AdminAuthController、AdminIndexController、CategoryController、
    │             ArticleController、AttachmentController、LogController、UserController
    └── portal/   PortalController（/、/list/{code}、/detail/{id}、/search、/media/{id}）

src/main/webapp/WEB-INF/views/
├── common/   admin-header.jsp、admin-footer.jsp、portal-header.jsp、portal-footer.jsp
├── admin/    login、index、category、article-list、article-edit、attachment、log、password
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


九、旧版回归

```bash
git checkout v1.1.1     # 文件中心版本，可直接打包演示（库 ssm_file_db）
git switch main         # 回到主线
```

两个版本用两个库（`ssm_file_db` / `cms_db`），互不干扰；`upload/` 目录共用，附件不丢。
