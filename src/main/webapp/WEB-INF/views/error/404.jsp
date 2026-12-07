<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="false" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>页面不存在 - 资料中心</title>
    <link rel="stylesheet" href="${ctx}/static/css/style.css?v=20261208">
</head>
<body>
<div class="container">
    <div class="card error-card">
        <div class="code">404</div>
        <h2>页面不存在</h2>
        <%-- 草稿与已下架文章在前台也走这里：不区分「不存在」与「不可见」 --%>
        <p>你访问的页面不存在，或该内容尚未发布、已被下架。</p>
        <a class="btn btn-primary" href="${ctx}/">返回首页</a>
        <a class="btn" href="${ctx}/admin/login">后台入口</a>
    </div>
</div>
</body>
</html>
