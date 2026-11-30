/* ===================================================================
   前端交互脚本
   注意：这里的所有校验只是「体验优化」，真正的安全校验必须在服务端完成
  （任务书禁止事项：不得仅在前端做校验）
   =================================================================== */
(function () {
    'use strict';

    /* ---------------- 删除 / 冻结 二次确认 ---------------- */
    document.querySelectorAll('form[data-confirm]').forEach(function (form) {
        form.addEventListener('submit', function (event) {
            var text = form.getAttribute('data-confirm') || '确认执行该操作？';
            if (!window.confirm(text)) {
                event.preventDefault();
            }
        });
    });

    /* ---------------- 上传页 ---------------- */
    var input = document.getElementById('fileInput');
    if (!input) {
        return;
    }

    var dropzone = document.getElementById('dropzone');
    var list = document.getElementById('selectedList');
    var form = document.getElementById('uploadForm');
    var maxSize = parseInt(form.getAttribute('data-max-size') || '10485760', 10);
    var allowed = (form.getAttribute('data-allowed-ext') || '')
        .split(',').map(function (s) { return s.trim().toLowerCase(); }).filter(Boolean);

    function readable(size) {
        if (size < 1024) { return size + ' B'; }
        if (size < 1024 * 1024) { return (size / 1024).toFixed(1) + ' KB'; }
        return (size / 1024 / 1024).toFixed(2) + ' MB';
    }

    function extOf(name) {
        var dot = name.lastIndexOf('.');
        return dot < 0 ? '' : name.substring(dot + 1).toLowerCase();
    }

    function render() {
        if (!list) { return; }
        list.innerHTML = '';
        var files = input.files;
        for (var i = 0; i < files.length; i++) {
            var file = files[i];
            var ext = extOf(file.name);
            var problems = [];
            if (file.size > maxSize) {
                problems.push('超过 ' + readable(maxSize) + ' 上限');
            }
            if (allowed.length > 0 && allowed.indexOf(ext) < 0) {
                problems.push('类型不在白名单内');
            }
            var li = document.createElement('li');
            li.textContent = file.name + '（' + readable(file.size) + '）'
                + (problems.length ? ' —— ' + problems.join('，') + '，提交后会被服务端拒绝' : '');
            if (problems.length) {
                li.style.color = '#dc2626';
            }
            list.appendChild(li);
        }
        if (files.length === 0) {
            list.innerHTML = '<li class="muted">未选择文件</li>';
        }
    }

    input.addEventListener('change', render);

    /* 点击整块区域选择文件 */
    if (dropzone) {
        dropzone.addEventListener('click', function () { input.click(); });

        ['dragenter', 'dragover'].forEach(function (name) {
            dropzone.addEventListener(name, function (e) {
                e.preventDefault();
                dropzone.classList.add('dragover');
            });
        });
        ['dragleave', 'drop'].forEach(function (name) {
            dropzone.addEventListener(name, function (e) {
                e.preventDefault();
                dropzone.classList.remove('dragover');
            });
        });
        dropzone.addEventListener('drop', function (e) {
            if (e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files.length) {
                input.files = e.dataTransfer.files;
                render();
            }
        });
    }

    /* 提交前给出汇总确认（不阻断，服务端仍会逐条判定） */
    form.addEventListener('submit', function (event) {
        if (!input.files || input.files.length === 0) {
            event.preventDefault();
            window.alert('请先选择要上传的文件');
        }
    });
})();
