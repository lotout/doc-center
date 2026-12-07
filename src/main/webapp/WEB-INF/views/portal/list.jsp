<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<jsp:include page="../common/portal-header.jsp"/>

<div class="breadcrumb">
    <a href="${ctx}/">首页</a>
    <span>/</span>
    <span><c:out value="${category.name}"/></span>
</div>

<div class="section-head">
    <h2><c:out value="${category.name}"/></h2>
    <span class="more">共 ${pageResult.total} 篇 · 第 ${pageResult.page} / ${pageResult.totalPages} 页</span>
</div>

<c:if test="${not empty category.children}">
    <div class="actions" style="margin-bottom:14px">
        <c:forEach var="child" items="${category.children}">
            <c:if test="${child.status == 1}">
                <a class="btn btn-sm" href="${ctx}/list/${child.code}"><c:out value="${child.name}"/></a>
            </c:if>
        </c:forEach>
    </div>
</c:if>

<c:choose>
    <c:when test="${empty articles}">
        <div class="portal-empty">该栏目暂时没有已发布的文章。</div>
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
                <c:url var="prevUrl" value="/list/${category.code}">
                    <c:param name="page" value="${pageResult.page - 1}"/>
                </c:url>
                <c:url var="nextUrl" value="/list/${category.code}">
                    <c:param name="page" value="${pageResult.page + 1}"/>
                </c:url>
                <c:choose>
                    <c:when test="${pageResult.hasPrev}">
                        <a href="${prevUrl}">上一页</a>
                    </c:when>
                    <c:otherwise><span class="disabled">上一页</span></c:otherwise>
                </c:choose>
                <span class="disabled">${pageResult.page} / ${pageResult.totalPages}</span>
                <c:choose>
                    <c:when test="${pageResult.hasNext}">
                        <a href="${nextUrl}">下一页</a>
                    </c:when>
                    <c:otherwise><span class="disabled">下一页</span></c:otherwise>
                </c:choose>
            </div>
        </div>
    </c:otherwise>
</c:choose>

<jsp:include page="../common/portal-footer.jsp"/>
