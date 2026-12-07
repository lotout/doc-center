#!/bin/bash
# =====================================================================
# CMS 全量功能验收脚本（HTTP 层 + 数据库断言，88 项）
#
# 用法：bash tools/acceptance-test.sh
# 依赖：
#   - 应用已部署并启动（默认 http://localhost:8080/cms，可用 CMS_BASE 覆盖）
#   - 本机 mysql 客户端（MYSQL_BIN 可指定路径，CMS_DB_USER / CMS_DB_PASS 可改账号）
#   - 库里有 cms-data.sql 的演示数据（admin / editor / reader，口令 123456）
#
# 脚本自造测试数据并逻辑删除，可重复执行；中断后残留的记录见文末清理说明。
# =====================================================================
set -u
BASE=${CMS_BASE:-http://localhost:8080/cms}
M="${MYSQL_BIN:-/c/Program Files/MySQL/MySQL Server 9.5/bin/mysql.exe}"
DB_USER="${CMS_DB_USER:-root}"
DB_PASS="${CMS_DB_PASS:-20050930qq}"
PASS=0; FAIL=0; FAILED=""
chk() { if [ "$2" = "$3" ]; then PASS=$((PASS+1)); printf "  PASS  %s\n" "$1";
        else FAIL=$((FAIL+1)); FAILED="$FAILED\n   - $1 | 期望[$2] 实际[$3]"; printf "  FAIL  %s | 期望[%s] 实际[%s]\n" "$1" "$2" "$3"; fi; }
ge1() { if [ "${2:-0}" -ge 1 ]; then PASS=$((PASS+1)); printf "  PASS  %s (%s)\n" "$1" "$2";
        else FAIL=$((FAIL+1)); FAILED="$FAILED\n   - $1 | 期望 >=1 实际[$2]"; printf "  FAIL  %s | 期望>=1 实际[%s]\n" "$1" "$2"; fi; }
code() { curl -s -o /dev/null -w '%{http_code}' "$@"; }
q() { "$M" -u"$DB_USER" -p"$DB_PASS" --default-character-set=utf8mb4 -N -e "$1" 2>/dev/null | tr -d '\r'; }
body() { curl -s "$@"; }
cd /tmp

curl -s -c ta.txt -o /dev/null -d "username=admin&password=123456" $BASE/admin/login
curl -s -c te.txt -o /dev/null -d "username=editor&password=123456" $BASE/admin/login
curl -s -c tr.txt -o /dev/null -d "username=reader&password=123456" $BASE/admin/login
A="-b ta.txt"; E="-b te.txt"; R="-b tr.txt"

echo "---- 一、前台门户 ----"
chk "首页 200" 200 "$(code $BASE/)"
chk "一级栏目页 200" 200 "$(code $BASE/list/news)"
ge1 "父栏目聚合子栏目文章" "$(body $BASE/list/product | grep -c '移动端同步功能说明')"
chk "搜索 200" 200 "$(code --get --data-urlencode 'keyword=资料' $BASE/search)"
chk "搜索无结果 200" 200 "$(code "$BASE/search?keyword=zzzz")"
chk "详情-已发布 200" 200 "$(code $BASE/detail/1)"
chk "详情-草稿 404" 404 "$(code $BASE/detail/6)"
chk "详情-已下架 404" 404 "$(code $BASE/detail/7)"
chk "不存在栏目 404" 404 "$(code $BASE/list/nosuch)"
chk "注册页 200" 200 "$(code $BASE/register)"
chk "图片附件 200" 200 "$(code $BASE/media/12)"
chk "非图片附件 404" 404 "$(code $BASE/media/13)"

echo "---- 二、认证与权限 ----"
chk "未登录后台 302" 302 "$(code $BASE/admin/article/list)"
chk "reader 进后台 403" 403 "$(code $R $BASE/admin/index)"
chk "editor 日志页 403" 403 "$(code $E $BASE/admin/log)"
chk "editor 用户页 403" 403 "$(code $E $BASE/admin/user)"
chk "editor 审核接口 403" 403 "$(code $E -d 'id=1' $BASE/admin/article/publish)"
chk "admin 日志页 200" 200 "$(code $A $BASE/admin/log)"
chk "admin 用户页 200" 200 "$(code $A $BASE/admin/user)"
ge1 "登录失败统一文案" "$(body -d 'username=admin&password=x' $BASE/admin/login | grep -c '账号或密码错误')"
curl -s -c tq.txt -o /dev/null -d "username=admin&password=123456" $BASE/admin/login
curl -s -b tq.txt -o /dev/null $BASE/admin/logout
chk "退出后 302" 302 "$(code -b tq.txt $BASE/admin/index)"

echo "---- 三、栏目 ----"
chk "新增栏目" 302 "$(code $A --data-urlencode 'name=验收栏目X' --data-urlencode 'code=qa-x' --data-urlencode 'parentId=0' --data-urlencode 'sort=9' --data-urlencode 'status=1' $BASE/admin/category/save)"
CID=$(q "select id from cms_db.cms_category where code='qa-x' and deleted=0")
chk "新增入库" yes "$([ -n "$CID" ] && echo yes)"
chk "编辑入口 200" 200 "$(code $A "$BASE/admin/category?id=$CID")"
ge1 "编辑面板出现" "$(body $A "$BASE/admin/category?id=$CID" | grep -c '编辑栏目')"
ge1 "表单回填原名称" "$(body $A "$BASE/admin/category?id=$CID" | grep -c '验收栏目X')"
chk "保存修改" 302 "$(code $A --data-urlencode "id=$CID" --data-urlencode 'name=验收栏目Y' --data-urlencode 'code=qa-x' --data-urlencode 'parentId=0' --data-urlencode 'sort=9' --data-urlencode 'status=1' $BASE/admin/category/save)"
chk "改名生效" "验收栏目Y" "$(q "select name from cms_db.cms_category where id=$CID and deleted=0")"
chk "重复 code 被拒(未新增)" 0 "$(code $A --data-urlencode 'name=duprow' --data-urlencode 'code=news' --data-urlencode 'parentId=0' $BASE/admin/category/save >/dev/null; q "select count(*) from cms_db.cms_category where name='duprow' and deleted=0")"
chk "停用" 0 "$(code $A -d "id=$CID" $BASE/admin/category/toggle >/dev/null; q "select status from cms_db.cms_category where id=$CID and deleted=0")"
chk "停用后前台 404" 404 "$(code $BASE/list/qa-x)"
chk "启用" 1 "$(code $A -d "id=$CID" $BASE/admin/category/toggle >/dev/null; q "select status from cms_db.cms_category where id=$CID and deleted=0")"
chk "启用后前台 200" 200 "$(code $BASE/list/qa-x)"
chk "有文章栏目删除被拒(仍存在)" 0 "$(code $A -d 'id=1' $BASE/admin/category/delete >/dev/null; q "select deleted from cms_db.cms_category where id=1")"
chk "空栏目删除(逻辑)" 1 "$(code $A -d "id=$CID" $BASE/admin/category/delete >/dev/null; q "select deleted from cms_db.cms_category where id=$CID")"

echo "---- 四、文章与审核流 ----"
chk "editor 新建草稿" 302 "$(code $E --data-urlencode 'categoryId=1' --data-urlencode 'title=验收稿' --data-urlencode 'content=<p>a</p>' --data-urlencode 'status=1' $BASE/admin/article/save)"
AID=$(q "select id from cms_db.cms_article where title='验收稿' and deleted=0")
chk "草稿=1" 1 "$(q "select status from cms_db.cms_article where id=$AID")"
chk "提交审核" 302 "$(code $E -d "id=$AID" $BASE/admin/article/submit)"
chk "待审核=4" 4 "$(q "select status from cms_db.cms_article where id=$AID")"
chk "待审核前台 404" 404 "$(code $BASE/detail/$AID)"
chk "审核通过" 302 "$(code $A -d "id=$AID" $BASE/admin/article/publish)"
chk "已发布=2" 2 "$(q "select status from cms_db.cms_article where id=$AID")"
chk "发布后前台 200" 200 "$(code $BASE/detail/$AID)"
chk "下架" 302 "$(code $A -d "id=$AID" $BASE/admin/article/offline)"
chk "下架后 404" 404 "$(code $BASE/detail/$AID)"
chk "退回(仅待审核)" 1 "$(code $E -d "id=$AID" $BASE/admin/article/submit >/dev/null; code $A -d "id=$AID" $BASE/admin/article/reject >/dev/null; q "select status from cms_db.cms_article where id=$AID")"
chk "编辑保存已发布→待审核" 4 "$(code $E --data-urlencode "id=$AID" --data-urlencode 'categoryId=1' --data-urlencode 'title=验收稿' --data-urlencode 'content=<p>a</p>' --data-urlencode 'status=2' $BASE/admin/article/save >/dev/null; q "select status from cms_db.cms_article where id=$AID")"
chk "批量提交" 302 "$(code $E -d "ids=$AID" $BASE/admin/article/submit)"
chk "批量通过" 302 "$(code $A -d "ids=$AID" $BASE/admin/article/publish)"
chk "排序(viewCount) 200" 200 "$(code $A "$BASE/admin/article/list?sortField=viewCount&sortOrder=asc")"
chk "非法排序字段 200" 200 "$(code $A "$BASE/admin/article/list?sortField=drop&sortOrder=asc")"
chk "状态筛选 200" 200 "$(code $A "$BASE/admin/article/list?status=4")"
chk "关键字筛选 200" 200 "$(code $A --get --data-urlencode 'keyword=资料' $BASE/admin/article/list)"
chk "越权编辑他人文章 403" 403 "$(code $E "$BASE/admin/article/edit?id=1")"
chk "删除(逻辑)" 1 "$(code $A -d "id=$AID" $BASE/admin/article/delete >/dev/null; q "select deleted from cms_db.cms_article where id=$AID")"

echo "---- 五、附件 ----"
printf 'pdf-bytes' > qa.pdf
chk "上传 pdf" 302 "$(code $A -F "files=@qa.pdf;filename=qa-attach.pdf" $BASE/admin/attachment/upload)"
FID=$(q "select id from cms_db.file_info where origin_name='qa-attach.pdf' and deleted=0")
chk "上传入库" yes "$([ -n "$FID" ] && echo yes)"
chk "exe 被拒" 0 "$(code $A -F "files=@qa.pdf;filename=qa.exe" $BASE/admin/attachment/upload >/dev/null; q "select count(*) from cms_db.file_info where origin_name='qa.exe' and deleted=0")"
chk "关联文章" 302 "$(code $A -d "id=$FID" -d "articleId=1" $BASE/admin/attachment/bind)"
chk "关联生效" 1 "$(q "select article_id from cms_db.file_info where id=$FID")"
chk "预览" 200 "$(code $A "$BASE/admin/attachment/preview?id=$FID")"
chk "下载" 200 "$(code $A -o dl.bin "$BASE/admin/attachment/download?id=$FID")"
chk "内容一致" 9 "$(stat -c%s dl.bin)"
chk "下载日志 +1" 1 "$(q "select count(*) from cms_db.download_log where file_id=$FID")"
chk "下载次数 +1" 1 "$(q "select download_count from cms_db.file_info where id=$FID")"
chk "editor 下载他人附件 403" 403 "$(code $E "$BASE/admin/attachment/download?id=$FID")"
chk "删除(逻辑)" 1 "$(code $A -d "id=$FID" $BASE/admin/attachment/delete >/dev/null; q "select deleted from cms_db.file_info where id=$FID")"

echo "---- 六、用户与角色 ----"
chk "改他人角色(lisi→读者)" 1 "$(code $A -d 'id=2' -d 'roleId=1' $BASE/admin/user/role >/dev/null; q "select role_id from cms_db.sys_user where username='lisi'")"
chk "改回编辑" 2 "$(code $A -d 'id=2' -d 'roleId=2' $BASE/admin/user/role >/dev/null; q "select role_id from cms_db.sys_user where username='lisi'")"
chk "改自己角色被拒" 3 "$(code $A -d 'id=4' -d 'roleId=1' $BASE/admin/user/role >/dev/null; q "select role_id from cms_db.sys_user where username='admin'")"
chk "停用他人账号" 0 "$(code $A -d 'id=3' $BASE/admin/user/toggle >/dev/null; q "select status from cms_db.sys_user where username='wangwu'")"
chk "启用回来" 1 "$(code $A -d 'id=3' $BASE/admin/user/toggle >/dev/null; q "select status from cms_db.sys_user where username='wangwu'")"
chk "停用自己被拒" 1 "$(code $A -d 'id=4' $BASE/admin/user/toggle >/dev/null; q "select status from cms_db.sys_user where username='admin'")"
ge1 "注册格式校验" "$(body -d 'username=ab&password=abc123&confirmPassword=abc123' $BASE/register | grep -c '3-20 位')"
ge1 "注册成功" "$(body --data-urlencode 'username=qa_tmp' --data-urlencode 'password=abc123' --data-urlencode 'confirmPassword=abc123' $BASE/register | grep -c '注册成功')"
ge1 "注册重名提示" "$(body --data-urlencode 'username=qa_tmp' --data-urlencode 'password=abc123' --data-urlencode 'confirmPassword=abc123' $BASE/register | grep -c '已被占用')"
chk "注册默认读者" 1 "$(q "select role_id from cms_db.sys_user where username='qa_tmp'")"

echo "---- 七、审计 ----"
N1=$(q "select count(*) from cms_db.sys_log")
curl -s $A -o /dev/null -d 'id=1' $BASE/admin/article/publish
chk "被拒操作不记日志" "$N1" "$(q "select count(*) from cms_db.sys_log")"
N2=$(q "select count(*) from cms_db.sys_log")
curl -s $A -o /dev/null -d 'id=2' -d 'roleId=2' $BASE/admin/user/role
chk "成功操作 +1 条" "$((N2+1))" "$(q "select count(*) from cms_db.sys_log")"

echo "---- 八、REST 接口 ----"
chk "health 200" 200 "$(code $BASE/api/health)"
ge1 "health 数据库 UP" "$(body $BASE/api/health | grep -c '"database":"UP"')"
chk "categories 200" 200 "$(code $BASE/api/categories)"
chk "articles 200" 200 "$(code "$BASE/api/articles?size=2")"
chk "详情 200" 200 "$(code $BASE/api/articles/1)"
ge1 "草稿返回 code=404" "$(body $BASE/api/articles/6 | grep -c '"code":404')"
ge1 "未知栏目 code=404" "$(body "$BASE/api/articles?categoryCode=zzz" | grep -c '"code":404')"
chk "登录 200" 200 "$(code -d 'username=editor&password=123456' $BASE/api/auth/login)"
ge1 "登录返回权限码" "$(body -d 'username=editor&password=123456' $BASE/api/auth/login | grep -c 'article:write')"

echo
echo "======== PASS $PASS / FAIL $FAIL ========"
[ "$FAIL" -gt 0 ] && printf "失败明细:%b\n" "$FAILED"
exit 0

# 中断后手工清理（可选）：
#   delete from cms_db.cms_article where title like '验收%';
#   delete from cms_db.file_info  where origin_name like 'qa%';
#   delete from cms_db.cms_category where code='qa-x';
#   delete from cms_db.sys_user where username like 'qa%';
