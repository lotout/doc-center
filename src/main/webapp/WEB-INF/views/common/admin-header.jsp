<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
    后台公共头：顶栏 + 左侧导航 + 内容区开标签。
    调用方需先设置两个 request 属性：
      pageTitle —— 浏览器标题与页内标题
      menu      —— 当前菜单（index / category / article / attachment / log / password）
--%>
<%--
    这里必须写 scope="request"：公共头是用 <jsp:include> 动态包含进来的，
    被包含页面里的 page 作用域变量不会传回父页面。之前漏了，导致后台各页面里
    ${ctx} 为空，链接变成 /admin/xxx（少了 /cms 前缀）→ 点哪个都 404。
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" scope="request"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${pageTitle}"/> - 企业 CMS 后台</title>
    <link rel="stylesheet" href="${ctx}/static/css/style.css?v=20261208">
    <link rel="stylesheet" href="${ctx}/static/css/admin.css?v=20261208">
</head>
<body class="admin-body">

<div class="topbar admin-topbar">
    <div class="brand">
        <span class="logo">C</span>
        <span>企业 CMS 后台</span>
    </div>
    <div class="userbox">
        <span>
            <strong><c:out value="${sessionScope.loginUser.displayName}"/></strong>
            <span class="role-tag"><c:out value="${sessionScope.loginUser.roleText}"/></span>
        </span>
        <a class="btn btn-sm" href="${ctx}/" target="_blank" rel="noopener">前台首页</a>
        <a class="btn btn-sm" href="${ctx}/admin/password">修改密码</a>
        <a class="btn btn-sm" href="${ctx}/admin/logout">退出</a>
    </div>
</div>

<div class="admin-shell">
    <aside class="sidebar">
        <div class="group-title">内容管理</div>
        <a class="nav-item ${menu == 'index' ? 'active' : ''}" href="${ctx}/admin/index">
            <span class="dot"></span>仪表盘
        </a>
        <a class="nav-item ${menu == 'category' ? 'active' : ''}" href="${ctx}/admin/category">
            <span class="dot"></span>栏目管理
        </a>
        <a class="nav-item ${menu == 'article' ? 'active' : ''}" href="${ctx}/admin/article/list">
            <span class="dot"></span>文章管理
        </a>
        <a class="nav-item ${menu == 'attachment' ? 'active' : ''}" href="${ctx}/admin/attachment">
            <span class="dot"></span>附件管理
        </a>

        <%-- 菜单按权限码显示：谁能看什么由「角色-权限」表决定，页面不再判断 role == 2 --%>
        <c:if test="${sessionScope.loginPermissions.contains('log:view')
                   or sessionScope.loginPermissions.contains('user:manage')}">
            <div class="group-title">系统</div>
            <c:if test="${sessionScope.loginPermissions.contains('log:view')}">
                <a class="nav-item ${menu == 'log' ? 'active' : ''}" href="${ctx}/admin/log">
                    <span class="dot"></span>操作日志
                </a>
            </c:if>
            <c:if test="${sessionScope.loginPermissions.contains('user:manage')}">
                <a class="nav-item ${menu == 'user' ? 'active' : ''}" href="${ctx}/admin/user">
                    <span class="dot"></span>用户与角色
                </a>
            </c:if>
        </c:if>
    </aside>

    <main class="main">
        <c:if test="${not empty msg}">
            <div class="alert alert-success"><c:out value="${msg}"/></div>
        </c:if>
        <c:if test="${not empty errorMsg}">
            <div class="alert alert-error"><c:out value="${errorMsg}"/></div>
        </c:if>
