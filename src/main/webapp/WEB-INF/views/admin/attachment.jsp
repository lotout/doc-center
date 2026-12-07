<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="附件管理" scope="request"/>
<c:set var="menu" value="attachment" scope="request"/>
<jsp:include page="../common/admin-header.jsp"/>

<div class="page-head">
    <div>
        <h1>附件管理</h1>
        <div class="sub">
            单文件上限 ${maxSizeText}，允许类型：${allowedExt}。落盘名为 UUID，原始文件名只入库。
        </div>
    </div>
</div>

<div class="stat-grid">
    <div class="stat">
        <div class="stat-label">附件总数</div>
        <strong>${stats.totalCount}</strong>
        <div class="hint">当前库中未删除的附件</div>
    </div>
    <div class="stat">
        <div class="stat-label">占用空间</div>
        <strong>${stats.readableSize}</strong>
        <div class="hint">磁盘实际占用</div>
    </div>
    <div class="stat">
        <div class="stat-label">本月新增</div>
        <strong>${stats.monthCount}</strong>
        <div class="hint">按上传时间统计</div>
    </div>
</div>

<div class="card">
    <div class="card-head">
        <div>
            <h2>上传附件</h2>
            <div class="sub">可一次选择多个文件，服务端逐个校验；失败的文件不会影响其他文件。</div>
        </div>
    </div>

    <form id="uploadForm" method="post" action="${ctx}/admin/attachment/upload"
          enctype="multipart/form-data"
          data-max-size="${maxSizeBytes}"
          data-allowed-ext="${allowedExt}">

        <div class="dropzone" id="dropzone">
            <div class="dz-icon">+</div>
            <div class="big">点击选择文件，或把文件拖到这里</div>
            <div class="hint">支持 ${allowedExt}，单个不超过 ${maxSizeText}</div>
        </div>

        <input type="file" id="fileInput" name="files" multiple hidden
               accept=".pdf,.doc,.docx,.zip,.png,.jpg">

        <ul class="selected-list" id="selectedList">
            <li class="muted">未选择文件</li>
        </ul>

        <div class="form-actions">
            <button class="btn btn-primary" type="submit">开始上传</button>
        </div>
    </form>
</div>

<div class="card">
    <div class="card-head">
        <div>
            <h2>附件列表</h2>
            <div class="sub">共 ${pageResult.total} 个（第 ${pageResult.page} / ${pageResult.totalPages} 页）</div>
        </div>
    </div>

    <form class="toolbar" method="get" action="${ctx}/admin/attachment">
        <input class="input search" type="text" name="keyword"
               value="<c:out value='${keyword}'/>" placeholder="按文件名搜索…">
        <c:if test="${not empty articleId}">
            <input type="hidden" name="articleId" value="${articleId}">
        </c:if>
        <button class="btn btn-primary" type="submit">搜索</button>
        <c:if test="${not empty keyword or not empty articleId}">
            <a class="btn" href="${ctx}/admin/attachment">重置</a>
        </c:if>
    </form>

    <c:choose>
        <c:when test="${empty files}">
            <div class="empty">
                <div class="empty-badge"></div>
                <p>还没有附件，先在上方上传一个。</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table class="table" style="min-width:820px">
                    <thead>
                    <tr>
                        <th style="width:36%">文件名</th>
                        <th style="width:9%">大小</th>
                        <th style="width:8%">类型</th>
                        <th style="width:10%">上传人</th>
                        <th style="width:19%">关联文章</th>
                        <th style="width:11%">上传时间</th>
                        <th style="width:14%">操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="f" items="${files}">
                        <tr>
                            <td>
                                <div class="filename"><c:out value="${f.originName}"/></div>
                                <div class="mono"><c:out value="${f.filePath}"/></div>
                            </td>
                            <td>${f.readableSize}</td>
                            <td class="mono">${f.ext}</td>
                            <td><c:out value="${f.uploaderName}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty f.articleTitle}">
                                        <a href="${ctx}/admin/article/edit?id=${f.articleId}">
                                            <c:out value="${f.articleTitle}"/>
                                        </a>
                                    </c:when>
                                    <c:otherwise><span class="muted">未关联</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td class="muted"><fmt:formatDate value="${f.createTime}" pattern="MM-dd HH:mm"/></td>
                            <td>
                                <div class="actions">
                                    <a class="btn btn-sm" href="${ctx}/admin/attachment/download?id=${f.id}">下载</a>
                                    <c:if test="${f.ext == 'pdf' or f.ext == 'png' or f.ext == 'jpg' or f.ext == 'jpeg'}">
                                        <a class="btn btn-sm" href="${ctx}/admin/attachment/preview?id=${f.id}"
                                           target="_blank" rel="noopener">预览</a>
                                    </c:if>
                                    <form method="post" action="${ctx}/admin/attachment/delete"
                                          data-confirm="确认删除附件《${fn:escapeXml(f.originName)}》？">
                                        <input type="hidden" name="id" value="${f.id}">
                                        <button class="btn-link danger" type="submit">删除</button>
                                    </form>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>

            <div class="pager">
                <span class="muted">共 ${pageResult.total} 条，第 ${pageResult.page} / ${pageResult.totalPages} 页</span>
                <div class="pager-btns">
                    <c:url var="prevUrl" value="/admin/attachment">
                        <c:param name="page" value="${pageResult.page - 1}"/>
                        <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
                        <c:if test="${not empty articleId}"><c:param name="articleId" value="${articleId}"/></c:if>
                    </c:url>
                    <c:url var="nextUrl" value="/admin/attachment">
                        <c:param name="page" value="${pageResult.page + 1}"/>
                        <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
                        <c:if test="${not empty articleId}"><c:param name="articleId" value="${articleId}"/></c:if>
                    </c:url>
                    <a class="btn btn-sm ${pageResult.hasPrev ? '' : 'disabled'}"
                       href="${pageResult.hasPrev ? prevUrl : '#'}">上一页</a>
                    <a class="btn btn-sm ${pageResult.hasNext ? '' : 'disabled'}"
                       href="${pageResult.hasNext ? nextUrl : '#'}">下一页</a>
                </div>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<jsp:include page="../common/admin-footer.jsp"/>
