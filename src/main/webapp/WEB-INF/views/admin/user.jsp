<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="用户与角色" scope="request"/>
<c:set var="menu" value="user" scope="request"/>
<jsp:include page="../common/admin-header.jsp"/>

<div class="page-head">
    <div>
        <h1>用户与角色</h1>
        <div class="sub">
            改角色就是改这一个人能做什么：账号 → 角色 → 权限，权限码由「角色-权限」表决定。
            改完之后对方<strong>重新登录</strong>才生效（权限在登录时装入会话）。
        </div>
    </div>
</div>

<div class="card">
    <form class="toolbar" method="get" action="${ctx}/admin/user">
        <input class="input search" type="text" name="keyword"
               value="<c:out value='${keyword}'/>" placeholder="按账号或姓名搜索…">
        <button class="btn btn-primary" type="submit">搜索</button>
        <c:if test="${not empty keyword}">
            <a class="btn" href="${ctx}/admin/user">重置</a>
        </c:if>
    </form>

    <div class="table-wrap">
        <table class="table" style="min-width:820px">
            <thead>
            <tr>
                <th style="width:70px">ID</th>
                <th style="width:150px">账号</th>
                <th style="width:130px">姓名</th>
                <th style="width:200px">角色（可改）</th>
                <th style="width:100px">状态</th>
                <th style="width:150px">创建时间</th>
                <th style="width:100px">操作</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="u" items="${users}">
                <tr>
                    <td class="mono">${u.id}</td>
                    <td><c:out value="${u.username}"/>
                        <c:if test="${u.id == sessionScope.loginUser.id}">
                            <span class="muted">（我）</span>
                        </c:if>
                    </td>
                    <td><c:out value="${u.displayName}"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${u.id == sessionScope.loginUser.id}">
                                <%-- 不允许给自己改角色：误降级就再也没权限进这一页 --%>
                                <span class="badge badge-ok"><c:out value="${u.roleText}"/></span>
                                <span class="muted">（不能改自己）</span>
                            </c:when>
                            <c:otherwise>
                                <form method="post" action="${ctx}/admin/user/role">
                                    <input type="hidden" name="id" value="${u.id}">
                                    <select class="input select" name="roleId" style="width:110px">
                                        <c:forEach var="r" items="${roles}">
                                            <option value="${r.id}" ${u.roleId == r.id ? 'selected' : ''}>
                                                <c:out value="${r.name}"/>
                                            </option>
                                        </c:forEach>
                                    </select>
                                    <button class="btn btn-sm" type="submit">保存</button>
                                </form>
                            </c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <span class="badge ${u.status == 1 ? 'badge-ok' : 'badge-deleted'}">
                            ${u.status == 1 ? '正常' : '停用'}
                        </span>
                    </td>
                    <td class="muted"><fmt:formatDate value="${u.createTime}" pattern="yyyy-MM-dd HH:mm"/></td>
                    <td>
                        <c:if test="${u.id != sessionScope.loginUser.id}">
                            <form method="post" action="${ctx}/admin/user/toggle"
                                  data-confirm="确认切换账号「${fn:escapeXml(u.username)}」的启停状态？">
                                <input type="hidden" name="id" value="${u.id}">
                                <button class="btn btn-sm ${u.status == 1 ? 'danger' : ''}" type="submit">
                                    ${u.status == 1 ? '停用' : '启用'}
                                </button>
                            </form>
                        </c:if>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>

    <div class="pager">
        <span class="muted">共 ${pageResult.total} 个账号，第 ${pageResult.page} / ${pageResult.totalPages} 页</span>
        <div class="pager-btns">
            <c:url var="prevUrl" value="/admin/user">
                <c:param name="page" value="${pageResult.page - 1}"/>
                <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
            </c:url>
            <c:url var="nextUrl" value="/admin/user">
                <c:param name="page" value="${pageResult.page + 1}"/>
                <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
            </c:url>
            <a class="btn btn-sm ${pageResult.hasPrev ? '' : 'disabled'}"
               href="${pageResult.hasPrev ? prevUrl : '#'}">上一页</a>
            <a class="btn btn-sm ${pageResult.hasNext ? '' : 'disabled'}"
               href="${pageResult.hasNext ? nextUrl : '#'}">下一页</a>
        </div>
    </div>
</div>

<div class="card" style="margin-top:18px">
    <h2 style="font-size:16px;margin:0 0 6px">角色权限矩阵</h2>
    <p class="muted" style="margin:0 0 14px;font-size:13px">
        这张表就是 <code>sys_role_permission</code> 的内容，改表即改授权，无需改代码重新部署。
    </p>
    <div class="table-wrap">
        <table class="table" style="min-width:760px">
            <thead>
            <tr>
                <th style="width:180px">权限码</th>
                <th style="width:180px">名称</th>
                <th style="width:90px">模块</th>
                <c:forEach var="r" items="${roles}">
                    <th style="width:90px"><c:out value="${r.name}"/></th>
                </c:forEach>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="p" items="${permissions}">
                <tr>
                    <td class="mono"><c:out value="${p.code}"/></td>
                    <td><c:out value="${p.name}"/></td>
                    <td class="muted"><c:out value="${p.module}"/></td>
                    <c:forEach var="r" items="${roles}">
                        <td>
                            <c:choose>
                                <c:when test="${matrix[r.id].contains(p.code)}">
                                    <span class="badge badge-ok">✓</span>
                                </c:when>
                                <c:otherwise><span class="muted">—</span></c:otherwise>
                            </c:choose>
                        </td>
                    </c:forEach>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</div>

<jsp:include page="../common/admin-footer.jsp"/>
