package com.training.ssm.web.admin;

import com.training.ssm.annotation.DownloadLogRecord;
import com.training.ssm.annotation.OperationLog;
import com.training.ssm.annotation.RequirePermission;
import com.training.ssm.common.PermissionConst;
import com.training.ssm.common.SessionUtil;
import com.training.ssm.common.WebConst;
import com.training.ssm.dto.PageResult;
import com.training.ssm.dto.UploadResult;
import com.training.ssm.entity.FileInfo;
import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.service.FileInfoService;
import com.training.ssm.util.FileUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/**
 * 附件管理：上传、列表、下载、预览、关联文章。
 *
 * <p>上传链路直接复用原系统的实现（10MB 上限、扩展名白名单、UUID 落盘、年月目录），
 * 只把「归属人」语义从「我的资料」改为「文章的附件」。</p>
 *
 * <p>安全要点：下载只认 fileId，路径由数据库取出；每次下载都做权限校验，
 * 手工拼别人的附件 id 会拿到 403。</p>
 */
@Controller
@RequestMapping("/admin/attachment")
@RequirePermission(PermissionConst.ATTACHMENT_MANAGE)
public class AttachmentController {

    private static final Logger log = LoggerFactory.getLogger(AttachmentController.class);

    private final FileInfoService fileInfoService;

    @Value("${upload.max.size}")
    private long maxSize;

    @Value("${upload.allowed.ext}")
    private String allowedExt;

    @Autowired
    public AttachmentController(FileInfoService fileInfoService) {
        this.fileInfoService = fileInfoService;
    }

    // ==================================================================
    // 列表
    // ==================================================================

    @GetMapping
    public String list(@RequestParam(value = "page", defaultValue = "1") int page,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "articleId", required = false) Long articleId,
                       Model model) {

        PageResult<FileInfo> pageResult = fileInfoService.pageAll(keyword, articleId, page, 10);
        model.addAttribute("pageResult", pageResult);
        model.addAttribute("files", pageResult.getList());
        model.addAttribute("stats", fileInfoService.stats());
        model.addAttribute("keyword", keyword);
        model.addAttribute("articleId", articleId);
        model.addAttribute("maxSizeText", readable(maxSize));
        model.addAttribute("maxSizeBytes", maxSize);
        model.addAttribute("allowedExt", allowedExt);
        model.addAttribute("menu", "attachment");
        return "admin/attachment";
    }

    // ==================================================================
    // 上传
    // ==================================================================

    /** 表单上传：支持一次多选，逐个校验，结果用 Flash 提示 */
    @PostMapping("/upload")
    @OperationLog(module = "附件", action = "上传")
    public String upload(@RequestParam(value = "files", required = false) MultipartFile[] files,
                         @RequestParam(value = "articleId", required = false) Long articleId,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        SysUser user = SessionUtil.currentUser(session);
        try {
            List<UploadResult> results = fileInfoService.upload(files, user);
            int success = 0;
            List<String> failures = new ArrayList<String>();
            for (UploadResult result : results) {
                if (result.isSuccess()) {
                    success++;
                    if (articleId != null) {
                        fileInfoService.bindArticle(result.getFileId(), articleId, user);
                    }
                } else {
                    failures.add("《" + result.getOriginName() + "》" + result.getMessage());
                }
            }
            if (success > 0) {
                redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG,
                        "成功上传 " + success + " 个附件" + (failures.isEmpty() ? "" : "，" + failures.size() + " 个被跳过"));
            }
            if (!failures.isEmpty()) {
                redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, String.join("；", failures));
            }
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }

        if (articleId != null) {
            return "redirect:/admin/article/edit?id=" + articleId;
        }
        return "redirect:/admin/attachment";
    }

    /**
     * 富文本插图 / 封面图上传：返回 JSON，前端直接把 URL 插进编辑器。
     * 这里手拼 JSON 而不是用 Jackson —— 项目没有引 JSON 依赖，字符串足够表达三个字段。
     */
    @PostMapping(value = "/upload-ajax", produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String uploadAjax(@RequestParam(value = "file", required = false) MultipartFile file,
                             @RequestParam(value = "articleId", required = false) Long articleId,
                             HttpSession session) {
        SysUser user = SessionUtil.currentUser(session);
        try {
            List<UploadResult> results = fileInfoService.upload(new MultipartFile[]{file}, user);
            UploadResult result = results.get(0);
            if (!result.isSuccess()) {
                return "{\"success\":false,\"message\":\"" + escape(result.getMessage()) + "\"}";
            }
            if (articleId != null) {
                fileInfoService.bindArticle(result.getFileId(), articleId, user);
            }
            return "{\"success\":true,\"id\":" + result.getFileId()
                    + ",\"url\":\"" + escape(result.getUrl()) + "\""
                    + ",\"name\":\"" + escape(result.getOriginName()) + "\"}";
        } catch (BusinessException e) {
            return "{\"success\":false,\"message\":\"" + escape(e.getMessage()) + "\"}";
        }
    }

    // ==================================================================
    // 下载 / 预览
    // ==================================================================

    @GetMapping("/download")
    @DownloadLogRecord
    public void download(@RequestParam("id") Long id,
                         HttpSession session,
                         HttpServletResponse response) throws IOException {

        SysUser user = SessionUtil.currentUser(session);
        FileInfo info = fileInfoService.getForDownload(id, user);
        File file = fileInfoService.resolveFile(info);
        if (!file.exists() || !file.isFile()) {
            log.warn("附件缺失 fileId={} path={}", id, file.getAbsolutePath());
            throw new BusinessException(404, WebConst.MSG_FILE_NOT_FOUND);
        }

        String downloadName = FileUtil.sanitizeForHeader(info.getOriginName());
        String encodedName = URLEncoder.encode(downloadName, "UTF-8").replace("+", "%20");

        response.reset();
        response.setContentType("application/octet-stream");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Length", String.valueOf(file.length()));
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + toAsciiFallback(downloadName) + "\"; filename*=UTF-8''" + encodedName);
        response.setHeader("Cache-Control", "no-store");

        writeFileToResponse(file, response);
        log.info("附件下载完成 fileId={} originName={} user={}", id, info.getOriginName(), user.getUsername());
    }

    /** 在线预览：只放行 PDF 与图片，doc/zip 让浏览器 inline 渲染既无意义也不安全 */
    @GetMapping("/preview")
    public void preview(@RequestParam("id") Long id,
                        HttpSession session,
                        HttpServletResponse response) throws IOException {

        SysUser user = SessionUtil.currentUser(session);
        FileInfo info = fileInfoService.getForDownload(id, user);
        File file = fileInfoService.resolveFile(info);
        if (!file.exists() || !file.isFile()) {
            throw new BusinessException(404, WebConst.MSG_FILE_NOT_FOUND);
        }

        String ext = info.getExt() == null ? "" : info.getExt().toLowerCase();
        String contentType;
        if ("pdf".equals(ext)) {
            contentType = "application/pdf";
        } else if ("png".equals(ext)) {
            contentType = "image/png";
        } else if ("jpg".equals(ext) || "jpeg".equals(ext)) {
            contentType = "image/jpeg";
        } else {
            throw new BusinessException("该类型不支持在线预览，请下载后查看");
        }

        String name = FileUtil.sanitizeForHeader(info.getOriginName());
        String encodedName = URLEncoder.encode(name, "UTF-8").replace("+", "%20");

        response.reset();
        response.setContentType(contentType);
        response.setHeader("Content-Length", String.valueOf(file.length()));
        response.setHeader("Content-Disposition",
                "inline; filename=\"" + toAsciiFallback(name) + "\"; filename*=UTF-8''" + encodedName);
        response.setHeader("Cache-Control", "no-store");

        writeFileToResponse(file, response);
        log.info("附件在线预览 fileId={} user={}", id, user.getUsername());
    }

    // ==================================================================
    // 关联 / 删除
    // ==================================================================

    @PostMapping("/bind")
    @OperationLog(module = "附件", action = "关联文章")
    public String bind(@RequestParam("id") Long id,
                       @RequestParam(value = "articleId", required = false) Long articleId,
                       HttpSession session,
                       RedirectAttributes redirectAttributes) {
        SysUser user = SessionUtil.currentUser(session);
        try {
            fileInfoService.bindArticle(id, articleId, user);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG,
                    articleId == null || articleId == 0L ? "已解除与文章的关联" : "已关联到文章");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/attachment";
    }

    @PostMapping("/delete")
    @OperationLog(module = "附件", action = "删除")
    public String delete(@RequestParam("id") Long id,
                         @RequestParam(value = "articleId", required = false) Long articleId,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        SysUser user = SessionUtil.currentUser(session);
        try {
            fileInfoService.logicDelete(id, user);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, "附件已删除");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return articleId == null ? "redirect:/admin/attachment"
                : "redirect:/admin/article/edit?id=" + articleId;
    }

    // ==================================================================
    // 私有方法
    // ==================================================================

    private void writeFileToResponse(File file, HttpServletResponse response) throws IOException {
        InputStream in = new BufferedInputStream(new FileInputStream(file));
        try {
            OutputStream out = response.getOutputStream();
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            out.flush();
        } finally {
            in.close();
        }
    }

    /** 非 ASCII 字符替换为下划线，作为 filename 的兼容兜底 */
    private String toAsciiFallback(String name) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            sb.append(c >= 0x20 && c <= 0x7E ? c : '_');
        }
        String result = sb.toString().trim();
        return result.length() == 0 ? "download" : result;
    }

    /** 只转义会破坏 JSON 结构的字符，中文原样输出（响应头已声明 UTF-8） */
    private String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", " ").replace("\r", " ");
    }

    private String readable(long size) {
        if (size < 1024 * 1024) {
            return String.format("%.1f KB", size / 1024.0);
        }
        return String.format("%.0f MB", size / (1024.0 * 1024.0));
    }
}
