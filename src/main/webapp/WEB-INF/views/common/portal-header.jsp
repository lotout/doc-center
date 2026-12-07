<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
    前台公共头：站点名 + 栏目导航 + 搜索框。
    导航数据由 PortalController 的 @ModelAttribute("nav") 放进 request，永不为空集合以外的情况。
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" scope="request"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${empty pageTitle ? '企业 CMS' : pageTitle}"/></title>
    <c:if test="${not empty seoKeywords}">
        <meta name="keywords" content="<c:out value='${seoKeywords}'/>">
    </c:if>
    <c:if test="${not empty seoDescription}">
        <meta name="description" content="<c:out value='${seoDescription}'/>">
    </c:if>
    <link rel="stylesheet" href="${ctx}/static/css/style.css?v=20261208">
    <link rel="stylesheet" href="${ctx}/static/css/portal.css?v=20261208">
</head>
<body class="portal-body">

<header class="portal-header">
    <div class="inner">
        <a class="portal-brand" href="${ctx}/">
            <span class="mark">资</span>
            <span>资料中心</span>
        </a>

        <nav class="portal-nav">
            <a class="${empty activeCode ? 'active' : ''}" href="${ctx}/">首页</a>
            <c:forEach var="c" items="${nav}">
                <a class="${activeCode == c.code ? 'active' : ''}" href="${ctx}/list/${c.code}">
                    <c:out value="${c.name}"/>
                </a>
            </c:forEach>
        </nav>

        <form class="portal-search" method="get" action="${ctx}/search">
            <input type="text" name="keyword" value="<c:out value='${keyword}'/>"
                   placeholder="搜索文章标题…" maxlength="50">
            <button type="submit">搜索</button>
        </form>

        <%--
            账号入口：前台是给访客看的公开页，默认匿名，所以这里只放「登录 / 注册」两个入口，
            不放任何后台功能。登录后的访客（读者）仍然看到「登录」——他进不了后台；
            编辑与管理员多一个「后台」按钮，直接进管理界面。
        --%>
        <div class="portal-account">
            <c:choose>
                <c:when test="${empty sessionScope.loginUser}">
                    <a class="account-link" href="${ctx}/admin/login">登录</a>
                    <a class="account-link account-primary" href="${ctx}/register">注册</a>
                </c:when>
                <c:otherwise>
                    <span class="account-name">
                        <c:out value="${sessionScope.loginUser.displayName}"/>
                        <span class="account-role"><c:out value="${sessionScope.loginUser.roleText}"/></span>
                    </span>
                    <c:if test="${sessionScope.loginUser.canEnterAdmin}">
                        <a class="account-link account-primary" href="${ctx}/admin/index">进入后台</a>
                    </c:if>
                    <a class="account-link" href="${ctx}/admin/logout">退出</a>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</header>

<main class="portal-main">
    <c:if test="${not empty msg}">
        <div class="alert alert-success" role="status"><c:out value="${msg}"/></div>
    </c:if>
    <c:if test="${not empty errorMsg}">
        <div class="alert alert-error" role="alert"><c:out value="${errorMsg}"/></div>
    </c:if>
