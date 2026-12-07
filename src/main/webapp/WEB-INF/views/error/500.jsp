<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="false" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>系统繁忙 - 企业 CMS</title>
    <link rel="stylesheet" href="${ctx}/static/css/style.css?v=20261208">
</head>
<body>
<div class="container">
    <div class="card error-card">
        <div class="code">500</div>
        <h2>系统暂时无法处理该请求</h2>
        <%-- 对用户只给一句可读提示；堆栈写在服务器日志里，不向浏览器暴露 SQL、路径等内部信息 --%>
        <p>请稍后重试。如果问题持续出现，请联系系统管理员并说明操作步骤。</p>
        <a class="btn btn-primary" href="${ctx}/">返回首页</a>
    </div>
</div>
</body>
</html>
