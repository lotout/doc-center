<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" scope="request"/>
</main>

<footer class="portal-footer">
    <div>资料中心 · 基于 SSM + MyBatis-Plus 的内容管理系统</div>
    <div style="margin-top:6px">
        <a href="${ctx}/admin/login">后台入口</a>
    </div>
</footer>

</body>
</html>
