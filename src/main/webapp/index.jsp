<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    首页只做一次跳转：进入「我的提交」列表。
    未登录时由 LoginInterceptor 拦截并跳转到登录页。
--%>
<% response.sendRedirect(request.getContextPath() + "/file/list"); %>
