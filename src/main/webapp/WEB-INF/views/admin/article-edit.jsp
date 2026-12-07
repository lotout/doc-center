<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="${empty article ? '写文章' : '编辑文章'}" scope="request"/>
<c:set var="menu" value="article" scope="request"/>
<jsp:include page="../common/admin-header.jsp"/>

<div class="page-head">
    <div>
        <h1>${empty article ? '写文章' : '编辑文章'}</h1>
        <div class="sub">
            <c:choose>
                <c:when test="${empty article}">保存后即可上传附件；正文在入库前做 XSS 白名单过滤。</c:when>
                <c:otherwise>
                    文章 ID ${article.id}，作者 <c:out value="${article.authorName}"/>，
                    浏览 ${article.viewCount} 次，最后更新
                    <fmt:formatDate value="${article.updateTime}" pattern="yyyy-MM-dd HH:mm"/>。
                </c:otherwise>
            </c:choose>
        </div>
    </div>
    <div class="actions">
        <c:if test="${not empty article}">
            <a class="btn" href="${ctx}/admin/article/list">返回列表</a>
            <c:if test="${article.status == 2}">
                <a class="btn" href="${ctx}/detail/${article.id}" target="_blank" rel="noopener">前台查看</a>
            </c:if>
        </c:if>
    </div>
</div>

<form method="post" action="${ctx}/admin/article/save" id="articleForm">
    <input type="hidden" name="id" value="${article.id}">

    <div class="split" style="grid-template-columns:minmax(0,1fr) 320px">

        <%-- ------------------------- 左：正文 ------------------------- --%>
        <div class="card">
            <div class="field">
                <label for="title">标题</label>
                <input class="input" type="text" id="title" name="title" maxlength="200" required
                       value="<c:out value='${article.title}'/>" placeholder="一句话说清这篇文章讲什么">
            </div>

            <div class="field">
                <label>正文</label>
                <div class="rte" id="rte"
                     data-upload-url="${ctx}/admin/attachment/upload-ajax"
                     data-ctx="${ctx}"
                     data-article-id="${article.id}">
                    <div class="rte-toolbar">
                        <button type="button" data-cmd="bold" title="加粗"><b>B</b></button>
                        <button type="button" data-cmd="italic" title="斜体"><i>I</i></button>
                        <button type="button" data-cmd="underline" title="下划线"><u>U</u></button>
                        <span class="sep"></span>
                        <button type="button" data-cmd="formatBlock" data-value="h2">大标题</button>
                        <button type="button" data-cmd="formatBlock" data-value="h3">小标题</button>
                        <button type="button" data-cmd="formatBlock" data-value="p">正文</button>
                        <span class="sep"></span>
                        <button type="button" data-cmd="insertUnorderedList">• 列表</button>
                        <button type="button" data-cmd="insertOrderedList">1. 列表</button>
                        <button type="button" id="quoteBtn">引用</button>
                        <span class="sep"></span>
                        <button type="button" id="linkBtn">链接</button>
                        <button type="button" id="imageBtn">插图</button>
                        <span class="sep"></span>
                        <button type="button" data-cmd="removeFormat">清格式</button>
                        <button type="button" data-cmd="undo">撤销</button>
                    </div>
                    <div class="rte-body" id="editor" contenteditable="true"
                         data-placeholder="在这里写正文，支持标题、列表、图片…"><c:out value="${article.content}" escapeXml="false"/></div>
                </div>
                <input type="hidden" name="content" id="contentInput">
                <input type="file" id="inlineImageInput" accept=".png,.jpg,.jpeg,.gif" hidden>
                <div class="hint">
                    插图会上传为附件并插入正文；写库前统一过白名单，script / on* 事件 / javascript: 链接会被清掉。
                </div>
            </div>

            <div class="field">
                <label for="summary">摘要</label>
                <textarea class="input" id="summary" name="summary" rows="3" maxlength="500"
                          placeholder="列表页与搜索结果里展示的两行文字，留空则用标题代替"><c:out value="${article.summary}"/></textarea>
            </div>
        </div>

        <%-- ------------------------- 右：属性 ------------------------- --%>
        <div>
            <div class="card">
                <div class="card-head" style="margin-bottom:12px">
                    <h2 style="font-size:15px">发布属性</h2>
                </div>

                <div class="field">
                    <label for="categoryId">所属栏目</label>
                    <select class="input" id="categoryId" name="categoryId" required>
                        <option value="">请选择栏目</option>
                        <c:forEach var="root" items="${roots}">
                            <option value="${root.id}" ${article.categoryId == root.id ? 'selected' : ''}>
                                <c:out value="${root.name}"/>
                            </option>
                            <c:forEach var="child" items="${root.children}">
                                <option value="${child.id}" ${article.categoryId == child.id ? 'selected' : ''}>
                                    &nbsp;&nbsp;└ <c:out value="${child.name}"/>
                                </option>
                            </c:forEach>
                        </c:forEach>
                    </select>
                </div>

                <div class="field">
                    <label for="status">状态</label>
                    <select class="input" id="status" name="status">
                        <option value="1" ${empty article or article.status == 1 ? 'selected' : ''}>草稿（前台不可见）</option>
                        <option value="2" ${article.status == 2 ? 'selected' : ''}>已发布（前台可见）</option>
                        <option value="3" ${article.status == 3 ? 'selected' : ''}>已下架（前台不可见）</option>
                    </select>
                </div>

                <div class="field">
                    <label>封面图</label>
                    <div class="cover-box">
                        <c:choose>
                            <c:when test="${not empty article.coverPath}">
                                <img class="cover-preview" id="coverPreview" src="${ctx}${article.coverPath}" alt="封面">
                            </c:when>
                            <c:otherwise>
                                <div class="cover-empty" id="coverEmpty">暂无封面</div>
                                <img class="cover-preview" id="coverPreview" src="" alt="封面" style="display:none">
                            </c:otherwise>
                        </c:choose>
                        <div>
                            <button class="btn btn-sm" type="button" id="coverBtn">上传封面</button>
                            <button class="btn-link danger" type="button" id="coverClearBtn">清除</button>
                        </div>
                    </div>
                    <input type="hidden" name="coverPath" id="coverPath"
                           value="<c:out value='${article.coverPath}'/>">
                    <input type="file" id="coverInput" accept=".png,.jpg,.jpeg,.gif" hidden>
                </div>

                <div class="field">
                    <label for="seoKeywords">SEO 关键字</label>
                    <input class="input" type="text" id="seoKeywords" name="seoKeywords" maxlength="200"
                           value="<c:out value='${article.seoKeywords}'/>" placeholder="逗号分隔，例如：CMS,实训">
                </div>

                <div class="form-actions" style="flex-direction:column;gap:8px">
                    <button class="btn btn-primary" type="submit" style="width:100%">
                        ${empty article ? '保存并继续' : '保存修改'}
                    </button>
                    <a class="btn" href="${ctx}/admin/article/list" style="width:100%">取消</a>
                </div>
            </div>

            <%-- 附件：仅已保存的文章可上传，避免把附件挂到还不存在的 id 上 --%>
            <div class="card">
                <div class="card-head" style="margin-bottom:12px">
                    <h2 style="font-size:15px">附件</h2>
                    <c:if test="${not empty article}">
                        <a class="btn btn-sm" href="${ctx}/admin/attachment?articleId=${article.id}">管理</a>
                    </c:if>
                </div>

                <c:choose>
                    <c:when test="${empty article}">
                        <div class="muted-note">先保存文章，再上传附件。</div>
                    </c:when>
                    <c:otherwise>
                        <c:choose>
                            <c:when test="${empty attachments}">
                                <div class="muted-note">这篇文章还没有附件。</div>
                            </c:when>
                            <c:otherwise>
                                <ul class="file-list">
                                    <c:forEach var="f" items="${attachments}">
                                        <li>
                                            <span>
                                                <c:out value="${f.originName}"/>
                                                <span class="muted">（${f.readableSize}）</span>
                                            </span>
                                            <span class="actions">
                                                <a class="btn btn-sm" href="${ctx}/admin/attachment/download?id=${f.id}">下载</a>
                                                <form method="post" action="${ctx}/admin/attachment/delete"
                                                      data-confirm="确认删除附件《${fn:escapeXml(f.originName)}》？">
                                                    <input type="hidden" name="id" value="${f.id}">
                                                    <input type="hidden" name="articleId" value="${article.id}">
                                                    <button class="btn-link danger" type="submit">删除</button>
                                                </form>
                                            </span>
                                        </li>
                                    </c:forEach>
                                </ul>
                            </c:otherwise>
                        </c:choose>

                        <form method="post" action="${ctx}/admin/attachment/upload"
                              enctype="multipart/form-data" style="margin-top:12px">
                            <input type="hidden" name="articleId" value="${article.id}">
                            <input class="input" type="file" name="files" multiple
                                   accept=".pdf,.doc,.docx,.zip,.png,.jpg" style="padding:8px">
                            <button class="btn btn-sm" type="submit" style="margin-top:8px">上传并关联</button>
                        </form>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>
</form>

<jsp:include page="../common/admin-footer.jsp"/>
