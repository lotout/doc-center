/* ===================================================================
   极简富文本编辑器（contenteditable + execCommand）
   不引任何第三方编辑器：离线环境必须能跑，且只需要基础排版能力。
   注意：这里只是编辑体验，HTML 的真正安全由服务端 HtmlSanitizer 负责。
   =================================================================== */
(function () {
    'use strict';

    var rte = document.getElementById('rte');
    if (!rte) {
        return;
    }

    var editor = document.getElementById('editor');
    var form = document.getElementById('articleForm');
    var contentInput = document.getElementById('contentInput');
    var uploadUrl = rte.getAttribute('data-upload-url');
    var ctx = rte.getAttribute('data-ctx') || '';
    var articleId = rte.getAttribute('data-article-id') || '';

    /* ---------------- 工具栏 ---------------- */
    rte.querySelectorAll('.rte-toolbar button[data-cmd]').forEach(function (btn) {
        btn.addEventListener('mousedown', function (e) {
            e.preventDefault(); // 保持编辑区焦点与选区
        });
        btn.addEventListener('click', function () {
            var cmd = btn.getAttribute('data-cmd');
            var value = btn.getAttribute('data-value') || null;
            editor.focus();
            try {
                document.execCommand(cmd, false, value);
            } catch (err) {
                // 老浏览器不支持某个命令时静默跳过，不影响其他操作
            }
        });
    });

    var quoteBtn = document.getElementById('quoteBtn');
    if (quoteBtn) {
        quoteBtn.addEventListener('mousedown', function (e) { e.preventDefault(); });
        quoteBtn.addEventListener('click', function () {
            editor.focus();
            document.execCommand('formatBlock', false, 'blockquote');
        });
    }

    var linkBtn = document.getElementById('linkBtn');
    if (linkBtn) {
        linkBtn.addEventListener('mousedown', function (e) { e.preventDefault(); });
        linkBtn.addEventListener('click', function () {
            var url = window.prompt('请输入链接地址（http:// 或 https:// 开头）', 'https://');
            if (!url) {
                return;
            }
            if (!/^https?:\/\//i.test(url)) {
                window.alert('只支持 http / https 链接');
                return;
            }
            editor.focus();
            document.execCommand('createLink', false, url);
        });
    }

    /* ---------------- 正文插图 ---------------- */
    var imageBtn = document.getElementById('imageBtn');
    var inlineInput = document.getElementById('inlineImageInput');

    if (imageBtn && inlineInput) {
        imageBtn.addEventListener('mousedown', function (e) { e.preventDefault(); });
        imageBtn.addEventListener('click', function () {
            inlineInput.click();
        });

        inlineInput.addEventListener('change', function () {
            var file = inlineInput.files && inlineInput.files[0];
            if (!file) {
                return;
            }
            upload(file, function (result) {
                editor.focus();
                var img = document.createElement('img');
                img.src = ctx + result.url;
                img.alt = result.name || '';
                editor.appendChild(img);
                var p = document.createElement('p');
                p.innerHTML = '<br>';
                editor.appendChild(p);
                sync();
            });
            inlineInput.value = '';
        });
    }

    /* ---------------- 封面 ---------------- */
    var coverBtn = document.getElementById('coverBtn');
    var coverInput = document.getElementById('coverInput');
    var coverPath = document.getElementById('coverPath');
    var coverPreview = document.getElementById('coverPreview');
    var coverEmpty = document.getElementById('coverEmpty');
    var coverClearBtn = document.getElementById('coverClearBtn');

    function showCover(url) {
        if (!coverPreview) {
            return;
        }
        if (url) {
            coverPreview.src = url;
            coverPreview.style.display = '';
            if (coverEmpty) {
                coverEmpty.style.display = 'none';
            }
        } else {
            coverPreview.removeAttribute('src');
            coverPreview.style.display = 'none';
            if (coverEmpty) {
                coverEmpty.style.display = '';
            }
        }
    }

    if (coverBtn && coverInput && coverPath) {
        coverBtn.addEventListener('click', function () { coverInput.click(); });
        coverInput.addEventListener('change', function () {
            var file = coverInput.files && coverInput.files[0];
            if (!file) {
                return;
            }
            upload(file, function (result) {
                coverPath.value = result.url;
                showCover(ctx + result.url);
            });
            coverInput.value = '';
        });
    }

    if (coverClearBtn && coverPath) {
        coverClearBtn.addEventListener('click', function () {
            coverPath.value = '';
            showCover('');
        });
    }

    /* ---------------- 提交前同步正文 ---------------- */
    function sync() {
        if (contentInput && editor) {
            contentInput.value = editor.innerHTML;
        }
    }

    if (form) {
        form.addEventListener('submit', function () {
            sync();
            if (!editor.innerText || editor.innerText.trim().length === 0) {
                // 正文为空时清掉残留的空标签，服务端不会因为一堆 <p><br></p> 而误存
                contentInput.value = '';
            }
        });
    }

    /* ---------------- 上传实现（XHR，兼容性好且不依赖 fetch polyfill） ---------------- */
    function upload(file, onSuccess) {
        if (!uploadUrl) {
            return;
        }
        var data = new FormData();
        data.append('file', file);
        if (articleId) {
            data.append('articleId', articleId);
        }

        var xhr = new XMLHttpRequest();
        xhr.open('POST', uploadUrl, true);
        xhr.setRequestHeader('X-Requested-With', 'XMLHttpRequest');
        xhr.onreadystatechange = function () {
            if (xhr.readyState !== 4) {
                return;
            }
            if (xhr.status !== 200) {
                window.alert('上传失败（HTTP ' + xhr.status + '）');
                return;
            }
            var result;
            try {
                result = JSON.parse(xhr.responseText);
            } catch (e) {
                window.alert('上传返回异常，请重试');
                return;
            }
            if (!result.success) {
                window.alert(result.message || '上传失败');
                return;
            }
            onSuccess(result);
        };
        xhr.send(data);
    }
})();
