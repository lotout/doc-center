<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>下载记录 - 资料上传下载系统</title>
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
        <a class="btn btn-sm" href="${ctx}/file/list">返回列表</a>
        <a class="btn btn-sm" href="${ctx}/user/password">修改密码</a>
        <a class="btn btn-sm" href="${ctx}/logout">退出</a>
    </div>
</div>

<div class="container">
    <div class="card">
        <div class="card-head">
            <div>
                <h2>我的下载记录</h2>
                <div class="sub">按时间倒序排列，最多显示最近 100 次下载</div>
            </div>
        </div>

        <c:choose>
            <c:when test="${empty logs}">
                <div class="empty">
                    <p>还没有下载记录</p>
                    <a class="btn" href="${ctx}/file/list">回到列表</a>
                </div>
            </c:when>
            <c:otherwise>
                <table class="table">
                    <thead>
                    <tr>
                        <th style="width:52%">文件名</th>
                        <th style="width:16%">文件 ID</th>
                        <th style="width:20%">下载时间</th>
                        <th style="width:12%">来源 IP</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="log" items="${logs}">
                        <tr>
                            <td class="filename"><c:out value="${log.originName}"/></td>
                            <td class="mono">${log.fileId}</td>
                            <td><fmt:formatDate value="${log.downloadTime}" pattern="yyyy-MM-dd HH:mm:ss"/></td>
                            <td class="mono"><c:out value="${log.ip}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </div>
</div>

</body>
</html>
