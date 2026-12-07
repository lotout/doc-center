<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<jsp:include page="../common/portal-header.jsp"/>

<div class="section-head">
    <h2>搜索结果</h2>
    <span class="more">
        <c:choose>
            <c:when test="${empty keyword}">请输入关键字</c:when>
            <c:otherwise>关键字「<c:out value="${keyword}"/>」，共 ${pageResult.total} 篇</c:otherwise>
        </c:choose>
    </span>
</div>

<form class="toolbar" method="get" action="${ctx}/search" style="max-width:520px">
    <input class="input search" type="text" name="keyword" style="width:320px"
           value="<c:out value='${keyword}'/>" placeholder="搜索文章标题…" maxlength="50">
    <button class="btn btn-primary" type="submit">搜索</button>
</form>

<c:choose>
    <c:when test="${empty articles}">
        <div class="portal-empty">
            <c:choose>
                <c:when test="${empty keyword}">输入关键字后回车即可搜索已发布的文章。</c:when>
                <c:otherwise>没有找到与「<c:out value="${keyword}"/>」匹配的文章，换个词试试。</c:otherwise>
            </c:choose>
        </div>
    </c:when>
    <c:otherwise>
        <div class="article-rows">
            <c:forEach var="a" items="${articles}" varStatus="st">
                <a class="article-row" href="${ctx}/detail/${a.id}">
                    <span class="idx">${(pageResult.page - 1) * pageResult.size + st.index + 1}</span>
                    <span class="txt">
                        <span class="t"><c:out value="${a.title}"/></span>
                        <span class="s"><c:out value="${a.displaySummary}"/></span>
                    </span>
                    <span class="date"><fmt:formatDate value="${a.publishTime}" pattern="yyyy-MM-dd"/></span>
                </a>
            </c:forEach>
        </div>

        <div class="portal-pager">
            <span>共 ${pageResult.total} 篇</span>
            <div class="btns">
                <c:url var="prevUrl" value="/search">
                    <c:param name="keyword" value="${keyword}"/>
                    <c:param name="page" value="${pageResult.page - 1}"/>
                </c:url>
                <c:url var="nextUrl" value="/search">
                    <c:param name="keyword" value="${keyword}"/>
                    <c:param name="page" value="${pageResult.page + 1}"/>
                </c:url>
                <c:choose>
                    <c:when test="${pageResult.hasPrev}"><a href="${prevUrl}">上一页</a></c:when>
                    <c:otherwise><span class="disabled">上一页</span></c:otherwise>
                </c:choose>
                <span class="disabled">${pageResult.page} / ${pageResult.totalPages}</span>
                <c:choose>
                    <c:when test="${pageResult.hasNext}"><a href="${nextUrl}">下一页</a></c:when>
                    <c:otherwise><span class="disabled">下一页</span></c:otherwise>
                </c:choose>
            </div>
        </div>
    </c:otherwise>
</c:choose>

<jsp:include page="../common/portal-footer.jsp"/>
