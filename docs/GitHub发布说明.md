# v2.1 Release Notes（可直接粘贴到 GitHub Release）

> 操作路径：GitHub 仓库 → 右侧 **Releases** → **Tags** → v2.1 → 右上角 **Create release from tag**。
> 把下面「Release 正文」整段复制到描述框，附上 `target/cms.war`、`docs/images/02-er.png` 和报告 PDF，
> 勾选 **Set as a latest release** 后发布。

## Release 正文

```markdown
## 企业 CMS v2.1 —— RBAC 权限 + 审核流 + REST 接口

本版本在 v2.0（栏目 / 文章 / 附件）基础上补齐角色授权、内容审核与对外接口，
形成「前台门户 + 后台运营 + 对外接口」三位一体的课程设计成果。

### 新增能力
- **RBAC 三表权限模型**：sys_role / sys_permission / sys_role_permission，用户挂角色、角色挂权限码，改授权只改数据不改代码
- **AOP 接口级鉴权**：@RequirePermission + PermissionAspect，方法级与类级注解都生效；未登录 302、无权限 403
- **自助注册与角色分配**：/register 注册即读者；/admin/user 可改他人角色、启停账号、查看权限矩阵
- **文章审核流**：草稿 → 待审核 → 已发布 → 已下架，编辑只能提审，放行需要 article:audit 权限
- **批量操作**：批量提交审核 / 通过 / 退回 / 下架 / 删除，逐篇校验权限与来源状态
- **多维排序与筛选**：更新时间 / 创建时间 / 浏览量 / 标题，白名单映射杜绝 ORDER BY 注入
- **REST 接口**：/api/health、/api/categories、/api/articles、/api/auth，统一 {code,message,data}
- **Spring Validator 校验**：ArticleValidator / RegisterValidator，表单层与服务层双重防线
- **三张设计图**：系统架构图、数据库 E-R 图、文章发布业务流程图

### 修复的问题
- 首页 N+1 查询：改为窗口函数一次取完
- 发布后立刻访问前台偶发 404：发布时间改为秒级精度
- 下载审计一直没落库：补建 download_log 表
- 后台链接全部 404：ctx 改为 request 作用域
- 读者登录后撞 403、退不出去：登录跳转与退出放行修正
- 操作日志把被拒操作记成成功：改由 postHandle 记账

### 验证
- 全量验收脚本 tools/acceptance-test.sh：88 / 88 通过
- 单元测试 mvn test：9 / 9 通过
- 数据库：9 张表、7 个外键、RBAC 权限矩阵真实可查（sql/demo-showcase.sql）

### 运行
1. mysql -uroot -p < sql/cms-schema.sql && mysql -uroot -p < sql/cms-data.sql
   （老库升级先备份，再执行 sql/cms-rbac.sql）
2. mvn clean package，把 target/cms.war 放到 Tomcat 9 的 webapps/
3. 访问 http://localhost:8080/cms/
4. 演示账号：admin / editor / reader，口令均为 123456
```

## 为什么要这么做

Tag 页只显示「标签信息 + 自动源码压缩包」，内容天然很少；Release 才有描述正文和可上传的附件。
老师点开仓库时，建议按这个顺序看：

1. **Code** 标签：README.md、docs/、sql/、tools/、src/ 都在仓库里；
2. **Releases** 标签：看 v2.1 的发布说明与附件；
3. **Tags** 标签：看版本演进链 v1.0 → v1.1 → v1.1.1 → v2.0 → v2.1。

## 命令行替代方案

```bash
# 已推送 tag 的情况下创建 Release
gh release create v2.1 \
  --title "v2.1 企业 CMS：RBAC + 审核流 + REST 接口" \
  --notes-file docs/GitHub发布说明.md \
  target/cms.war docs/images/02-er.png
```

若 `gh` 未登录，先用 `gh auth login` 完成认证。
