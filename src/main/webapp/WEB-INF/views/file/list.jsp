<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>我的资料 - 资料上传下载系统</title>
    <link rel="stylesheet" href="${ctx}/static/css/style.css?v=20261207">
</head>
<body>

<div class="topbar">
    <div class="brand">
        <span class="logo">档</span>
        <span>资料上传下载系统</span>
    </div>
    <div class="userbox">
        <span>当前用户：<strong><c:out value="${sessionScope.loginUser.displayName}"/></strong></span>
        <a class="btn btn-sm" href="${ctx}/file/logs">下载记录</a>
        <a class="btn btn-sm" href="${ctx}/user/password">修改密码</a>
        <a class="btn btn-sm" href="${ctx}/logout">退出</a>
    </div>
</div>

<div class="container">

    <%-- 操作结果提示：使用 Flash 属性，刷新页面不会重复提示 --%>
    <c:if test="${not empty msg}">
        <div class="alert alert-success"><c:out value="${msg}"/></div>
    </c:if>
    <c:if test="${not empty errorMsg}">
        <div class="alert alert-error"><c:out value="${errorMsg}"/></div>
    </c:if>

    <%-- 顶部统计：总份数 / 占用空间 / 本月新增 --%>
    <div class="stats">
        <div class="stat">
            <div class="stat-label">资料总数</div>
            <div class="stat-value">${stats.totalCount}<span class="stat-unit">份</span></div>
        </div>
        <div class="stat">
            <div class="stat-label">占用空间</div>
            <div class="stat-value">${stats.readableSize}</div>
        </div>
        <div class="stat">
            <div class="stat-label">本月新增</div>
            <div class="stat-value">${stats.monthCount}<span class="stat-unit">份</span></div>
        </div>
    </div>

    <div class="card">
        <div class="card-head">
            <div>
                <h2>我的资料</h2>
                <div class="sub">
                    共 <strong>${pageResult.total}</strong> 份资料（第 ${pageResult.page} / ${pageResult.totalPages} 页），
                    仅显示你本人上传的内容。
                </div>
            </div>
            <a class="btn btn-primary" href="${ctx}/file/upload">+ 上传资料</a>
        </div>

        <%-- 搜索与筛选：条件随分页链接一起带下去 --%>
        <form class="toolbar" method="get" action="${ctx}/file/list">
            <input class="input search" type="text" name="keyword"
                   value="<c:out value='${keyword}'/>" placeholder="按文件名搜索…">
            <select class="input select" name="status">
                <option value="" ${empty status ? 'selected' : ''}>全部状态</option>
                <option value="1" ${status == '1' ? 'selected' : ''}>正常</option>
                <option value="2" ${status == '2' ? 'selected' : ''}>已冻结</option>
            </select>
            <button class="btn btn-primary" type="submit">搜索</button>
            <c:if test="${not empty keyword or not empty status}">
                <a class="btn" href="${ctx}/file/list">重置</a>
            </c:if>
            <span class="toolbar-gap"></span>
            <button class="btn btn-sm" type="button" id="batchFreezeBtn" disabled>批量冻结</button>
            <button class="btn btn-sm" type="button" id="batchDeleteBtn" disabled>批量删除</button>
        </form>

        <c:choose>
            <c:when test="${empty files}">
                <div class="empty">
                    <div class="empty-badge"></div>
                    <c:choose>
                        <c:when test="${not empty keyword or not empty status}">
                            <p>没有符合条件的资料</p>
                            <a class="btn" href="${ctx}/file/list">清除筛选条件</a>
                        </c:when>
                        <c:otherwise>
                            <p>你还没有上传任何资料</p>
                            <a class="btn btn-primary" href="${ctx}/file/upload">立即上传第一份资料</a>
                        </c:otherwise>
                    </c:choose>
                </div>
            </c:when>
            <c:otherwise>
                <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th style="width:34px"><input type="checkbox" id="checkAll" title="全选"></th>
                        <th style="width:34%">原始文件名</th>
                        <th style="width:9%">大小</th>
                        <th style="width:15%">上传时间</th>
                        <th style="width:8%">状态</th>
                        <th style="width:7%">下载</th>
                        <th style="width:24%">操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="f" items="${files}">
                        <tr>
                            <td><input type="checkbox" class="rowCheck" value="${f.id}"></td>
                            <td>
                                <div class="filename"><c:out value="${f.originName}"/></div>
                                <div class="mono"><c:out value="${f.filePath}"/></div>
                            </td>
                            <td>${f.readableSize}</td>
                            <td><fmt:formatDate value="${f.createTime}" pattern="yyyy-MM-dd HH:mm"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${f.status == 2}"><span class="badge badge-frozen">已冻结</span></c:when>
                                    <c:when test="${f.status == 0}"><span class="badge badge-deleted">已删除</span></c:when>
                                    <c:otherwise><span class="badge badge-ok">正常</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td>${f.downloadCount}</td>
                            <td>
                                <div class="actions">
                                    <%-- PDF / 图片支持在线预览（新窗口打开） --%>
                                    <c:if test="${f.status == 1 and (f.ext == 'pdf' or f.ext == 'png' or f.ext == 'jpg')}">
                                        <a class="btn btn-sm" href="${ctx}/file/preview?id=${f.id}" target="_blank">预览</a>
                                    </c:if>

                                    <c:choose>
                                        <c:when test="${f.status == 1}">
                                            <a class="btn btn-sm" href="${ctx}/file/download?id=${f.id}">下载</a>
                                            <button class="btn btn-sm" type="button"
                                                    onclick="renameFile(${f.id}, '<c:out value="${fn:escapeXml(f.originName)}"/>')">重命名</button>
                                            <form method="post" action="${ctx}/file/freeze"
                                                  data-confirm="冻结后该文件将无法下载，确认冻结《${fn:escapeXml(f.originName)}》？">
                                                <input type="hidden" name="id" value="${f.id}">
                                                <button class="btn btn-sm" type="submit">冻结</button>
                                            </form>
                                        </c:when>
                                        <c:when test="${f.status == 2}">
                                            <button class="btn btn-sm" type="button" disabled>已冻结</button>
                                            <form method="post" action="${ctx}/file/unfreeze">
                                                <input type="hidden" name="id" value="${f.id}">
                                                <button class="btn btn-sm" type="submit">解冻</button>
                                            </form>
                                        </c:when>
                                    </c:choose>

                                    <form method="post" action="${ctx}/file/delete"
                                          data-confirm="确认删除《${fn:escapeXml(f.originName)}》？删除后该记录不再显示。">
                                        <input type="hidden" name="id" value="${f.id}">
                                        <button class="btn-link danger" type="submit">删除</button>
                                    </form>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
                </div>

                <%-- 分页：页码与筛选条件一起带上 --%>
                <div class="pager">
                    <span class="muted">共 ${pageResult.total} 条，第 ${pageResult.page} / ${pageResult.totalPages} 页</span>
                    <div class="pager-btns">
                        <c:url var="firstUrl" value="/file/list">
                            <c:param name="page" value="1"/>
                            <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
                            <c:if test="${not empty status}"><c:param name="status" value="${status}"/></c:if>
                        </c:url>
                        <c:url var="prevUrl" value="/file/list">
                            <c:param name="page" value="${pageResult.page - 1}"/>
                            <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
                            <c:if test="${not empty status}"><c:param name="status" value="${status}"/></c:if>
                        </c:url>
                        <c:url var="nextUrl" value="/file/list">
                            <c:param name="page" value="${pageResult.page + 1}"/>
                            <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
                            <c:if test="${not empty status}"><c:param name="status" value="${status}"/></c:if>
                        </c:url>
                        <c:url var="lastUrl" value="/file/list">
                            <c:param name="page" value="${pageResult.totalPages}"/>
                            <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
                            <c:if test="${not empty status}"><c:param name="status" value="${status}"/></c:if>
                        </c:url>
                        <a class="btn btn-sm ${pageResult.hasPrev ? '' : 'disabled'}"
                           href="${pageResult.hasPrev ? firstUrl : '#'}">首页</a>
                        <a class="btn btn-sm ${pageResult.hasPrev ? '' : 'disabled'}"
                           href="${pageResult.hasPrev ? prevUrl : '#'}">上一页</a>
                        <a class="btn btn-sm ${pageResult.hasNext ? '' : 'disabled'}"
                           href="${pageResult.hasNext ? nextUrl : '#'}">下一页</a>
                        <a class="btn btn-sm ${pageResult.hasNext ? '' : 'disabled'}"
                           href="${pageResult.hasNext ? lastUrl : '#'}">末页</a>
                    </div>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<%-- 重命名：轻量弹窗输入新名，提交后由服务端校正扩展名 --%>
<form id="renameForm" method="post" action="${ctx}/file/rename" style="display:none">
    <input type="hidden" name="id" id="renameId">
    <input type="hidden" name="newName" id="renameName">
</form>

<%-- 批量操作：勾选的 ID 一次性提交 --%>
<form id="batchForm" method="post" style="display:none">
    <div id="batchIds"></div>
</form>

<script src="${ctx}/static/js/app.js?v=20261207"></script>
<script>
    // 重命名
    function renameFile(id, name) {
        var input = window.prompt('请输入新的文件名（扩展名会自动保持为原类型）', name);
        if (!input) { return; }
        document.getElementById('renameId').value = id;
        document.getElementById('renameName').value = input;
        document.getElementById('renameForm').submit();
    }

    // 全选 / 反选 + 批量按钮状态
    (function () {
        var checkAll = document.getElementById('checkAll');
        var rows = Array.prototype.slice.call(document.querySelectorAll('.rowCheck'));
        var freezeBtn = document.getElementById('batchFreezeBtn');
        var deleteBtn = document.getElementById('batchDeleteBtn');
        var batchForm = document.getElementById('batchForm');

        if (!freezeBtn || !deleteBtn) { return; }

        function selected() {
            return rows.filter(function (c) { return c.checked; })
                .map(function (c) { return c.value; });
        }

        function refresh() {
            var count = selected().length;
            freezeBtn.disabled = count === 0;
            deleteBtn.disabled = count === 0;
            freezeBtn.textContent = count ? '批量冻结(' + count + ')' : '批量冻结';
            deleteBtn.textContent = count ? '批量删除(' + count + ')' : '批量删除';
            if (checkAll) { checkAll.checked = count > 0 && count === rows.length; }
        }

        if (checkAll) {
            checkAll.addEventListener('change', function () {
                rows.forEach(function (c) { c.checked = checkAll.checked; });
                refresh();
            });
        }
        rows.forEach(function (c) { c.addEventListener('change', refresh); });

        function submitBatch(action) {
            var ids = selected();
            if (!ids.length) { return; }
            if (!window.confirm('确认对选中的 ' + ids.length + ' 个文件执行该操作？')) { return; }
            var holder = document.getElementById('batchIds');
            holder.innerHTML = ids.map(function (id) {
                return '<input type="hidden" name="ids" value="' + id + '">';
            }).join('');
            batchForm.action = action;
            batchForm.submit();
        }

        freezeBtn.addEventListener('click', function () { submitBatch('${ctx}/file/batchFreeze'); });
        deleteBtn.addEventListener('click', function () { submitBatch('${ctx}/file/batchDelete'); });
    })();
</script>
</body>
</html>
