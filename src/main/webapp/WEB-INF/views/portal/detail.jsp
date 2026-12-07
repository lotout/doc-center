<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<jsp:include page="../common/portal-header.jsp"/>

<div class="breadcrumb">
    <a href="${ctx}/">首页</a>
    <span>/</span>
    <c:if test="${not empty article.categoryCode}">
        <a href="${ctx}/list/${article.categoryCode}"><c:out value="${article.categoryName}"/></a>
        <span>/</span>
    </c:if>
    <span>正文</span>
</div>

<article class="article-detail">
    <h1><c:out value="${article.title}"/></h1>

    <div class="article-meta">
        <c:if test="${not empty article.categoryName}">
            <span class="tag"><c:out value="${article.categoryName}"/></span>
        </c:if>
        <span>发布：<fmt:formatDate value="${article.publishTime}" pattern="yyyy-MM-dd HH:mm"/></span>
        <span>作者：<c:out value="${article.authorName}"/></span>
        <span>浏览：${article.viewCount}</span>
    </div>

    <%--
        正文在入库前已过白名单（HtmlSanitizer），所以这里必须 escapeXml="false"：
        用 <c:out> 默认转义会把 <p> 变成源码字符，页面直接变成一堆标签。
    --%>
    <div class="article-content">
        <c:choose>
            <c:when test="${empty article.content}">
                <p class="muted">（本文暂无正文）</p>
            </c:when>
            <c:otherwise>
                <c:out value="${article.content}" escapeXml="false"/>
            </c:otherwise>
        </c:choose>
    </div>

    <div class="article-foot">
        <span>
            <c:if test="${not empty article.seoKeywords}">
                关键字：<c:out value="${article.seoKeywords}"/>
            </c:if>
        </span>
        <span>
            <a href="javascript:history.back()">← 返回</a>
            <c:if test="${not empty article.categoryCode}">
                &nbsp;·&nbsp;<a href="${ctx}/list/${article.categoryCode}">更多<c:out value="${article.categoryName}"/>内容</a>
            </c:if>
        </span>
    </div>
</article>

<c:if test="${not empty related}">
    <div class="section-head">
        <h2>相关文章</h2>
    </div>
    <div class="article-rows">
        <c:forEach var="r" items="${related}">
            <c:if test="${r.id != article.id}">
                <a class="article-row" href="${ctx}/detail/${r.id}">
                    <span class="txt">
                        <span class="t"><c:out value="${r.title}"/></span>
                    </span>
                    <span class="date"><fmt:formatDate value="${r.publishTime}" pattern="yyyy-MM-dd"/></span>
                </a>
            </c:if>
        </c:forEach>
    </div>
</c:if>

<jsp:include page="../common/portal-footer.jsp"/>
