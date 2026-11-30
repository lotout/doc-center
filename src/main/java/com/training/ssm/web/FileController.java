package com.training.ssm.web;

import com.training.ssm.annotation.DownloadLogRecord;
import com.training.ssm.common.WebConst;
import com.training.ssm.dto.PageResult;
import com.training.ssm.dto.UploadResult;
import com.training.ssm.entity.FileInfo;
import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.service.DownloadLogService;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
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
 * 文件控制器：上传（F2）、列表与冻结（F3）、下载与计数（F4）、下载日志（F5）。
 *
 * <p>安全要点：</p>
 * <ul>
 *   <li>所有校验都在服务端，前端 JS 只做体验提示；</li>
 *   <li>下载只认 fileId，路径由数据库取出，绝不拼接请求参数；</li>
 *   <li>每次下载 / 冻结 / 删除都做归属校验，杜绝越权。</li>
 * </ul>
 */
@Controller
@RequestMapping("/file")
public class FileController {

    private static final Logger log = LoggerFactory.getLogger(FileController.class);

    private final FileInfoService fileInfoService;
    private final DownloadLogService downloadLogService;

    /** 与 upload.properties 保持一致，用于页面提示 */
    @Value("${upload.max.size}")
    private long maxSize;

    @Value("${upload.allowed.ext}")
    private String allowedExt;

    @Autowired
    public FileController(FileInfoService fileInfoService, DownloadLogService downloadLogService) {
        this.fileInfoService = fileInfoService;
        this.downloadLogService = downloadLogService;
    }

    // ==================================================================
    // 列表
    // ==================================================================

    /**
     * 我的资料列表：分页 + 关键字搜索 + 状态筛选，只查当前登录用户的记录。
     * 三个查询条件与页码都会被带回页面，翻页时不丢筛选条件。
     */
    @GetMapping("/list")
    public String list(@RequestParam(value = "page", defaultValue = "1") int page,
                       @RequestParam(value = "size", defaultValue = "10") int size,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "status", required = false) String status,
                       HttpSession session, Model model) {

        SysUser user = currentUser(session);
        Integer statusValue = parseStatus(status);

        PageResult<FileInfo> pageResult =
                fileInfoService.pageMine(user.getId(), page, size, keyword, statusValue);

        model.addAttribute("files", pageResult.getList());
        model.addAttribute("pageResult", pageResult);
        model.addAttribute("stats", fileInfoService.stats(user.getId()));
        model.addAttribute("keyword", keyword);
        model.addAttribute("status", status);
        model.addAttribute("fileCount", pageResult.getTotal());
        return "file/list";
    }

    /** 空串 / 非法值都当作「全部」，避免类型转换异常把页面打成 500 */
    private Integer parseStatus(String status) {
        if (status == null || status.trim().length() == 0) {
            return null;
        }
        try {
            int value = Integer.parseInt(status.trim());
            return (value == FileInfo.STATUS_NORMAL || value == FileInfo.STATUS_FROZEN) ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ==================================================================
    // 上传
    // ==================================================================

    /** 上传页：展示白名单与大小上限，具体校验仍在服务端 */
    @GetMapping("/upload")
    public String uploadPage(Model model) {
        model.addAttribute("maxSizeText", readableSize(maxSize));
        model.addAttribute("maxSizeBytes", maxSize);
        model.addAttribute("allowedExt", allowedExt);
        return "file/upload";
    }

    /**
     * 上传提交。支持一次选择多个文件（需求扩展），逐个校验、逐个入库。
     * 无论成功与否都跳回列表页并给出提示（PRG 模式，避免刷新重复提交）。
     */
    @PostMapping("/upload")
    public String doUpload(@RequestParam(value = "files", required = false) MultipartFile[] files,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        SysUser user = currentUser(session);

        try {
            List<UploadResult> results = fileInfoService.upload(files, user);

            int success = 0;
            List<String> failures = new ArrayList<String>();
            for (UploadResult result : results) {
                if (result.isSuccess()) {
                    success++;
                } else {
                    failures.add("《" + result.getOriginName() + "》" + result.getMessage());
                }
            }

            if (success > 0) {
                redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG,
                        "成功上传 " + success + " 个文件" + (failures.isEmpty() ? "" : "，"
                                + failures.size() + " 个被跳过"));
            }
            if (!failures.isEmpty()) {
                redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, join(failures));
            }
            return "redirect:/file/list";

        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
            return "redirect:/file/upload";
        }
    }

    // ==================================================================
    // 下载 + 下载次数统计（含审计切面）
    // ==================================================================

    /**
     * 下载文件。
     *
     * <p>中文文件名处理：RFC 5987 的 {@code filename*=UTF-8''...} 形式，
     * 同时给 ASCII 的 filename 作兜底，兼容老浏览器。</p>
     *
     * <p>{@code @DownloadLogRecord} 由切面在方法正常返回后写入 download_log 并累加下载次数。</p>
     */
    @GetMapping("/download")
    @DownloadLogRecord
    public void download(@RequestParam("id") Long id,
                         HttpSession session,
                         HttpServletRequest request,
                         HttpServletResponse response) throws IOException {

        SysUser user = currentUser(session);

        // 校验：存在 + 未删除 + 属于本人 + 未冻结（不通过直接抛业务异常，由全局处理器渲染友好页面）
        FileInfo info = fileInfoService.getForDownload(id, user);
        File file = fileInfoService.resolveFile(info);

        if (!file.exists() || !file.isFile()) {
            log.warn("文件缺失 fileId={} path={}", id, file.getAbsolutePath());
            throw new BusinessException(404, WebConst.MSG_FILE_NOT_FOUND);
        }

        String downloadName = FileUtil.sanitizeForHeader(info.getOriginName());
        String encodedName = URLEncoder.encode(downloadName, "UTF-8").replace("+", "%20");
        String asciiFallback = toAsciiFallback(downloadName);

        response.reset();
        response.setContentType("application/octet-stream");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Length", String.valueOf(file.length()));
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + asciiFallback + "\"; filename*=UTF-8''" + encodedName);
        // 让浏览器正确处理中文名，同时避免缓存代理串味
        response.setHeader("Cache-Control", "no-store");

        writeFileToResponse(file, response);
        log.info("文件下载完成 fileId={} originName={} user={}", id, info.getOriginName(), user.getUsername());
    }

    // ==================================================================
    // 在线预览（PDF / 图片直接在浏览器里看，不下载）
    // ==================================================================

    /**
     * 预览：与下载走同一套归属校验，只是响应头从 attachment 换成 inline。
     * 只放行 PDF 与图片 —— 让浏览器 inline 渲染 doc/zip 既无意义也不安全。
     */
    @GetMapping("/preview")
    public void preview(@RequestParam("id") Long id,
                        HttpSession session,
                        HttpServletResponse response) throws IOException {

        SysUser user = currentUser(session);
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
        } else if ("jpg".equals(ext)) {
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
        log.info("在线预览 fileId={} user={}", id, user.getUsername());
    }

    // ==================================================================
    // 重命名 / 批量操作
    // ==================================================================

    /** 重命名：只改展示名，磁盘文件名不变 */
    @PostMapping("/rename")
    public String rename(@RequestParam("id") Long id,
                         @RequestParam("newName") String newName,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        SysUser user = currentUser(session);
        try {
            fileInfoService.rename(id, user.getId(), newName);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, "已重命名");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/file/list";
    }

    /** 批量删除（逻辑删除） */
    @PostMapping("/batchDelete")
    public String batchDelete(@RequestParam(value = "ids", required = false) List<Long> ids,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        SysUser user = currentUser(session);
        try {
            int rows = fileInfoService.batchDelete(ids, user.getId());
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, "已删除 " + rows + " 个文件");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/file/list";
    }

    /** 批量冻结 */
    @PostMapping("/batchFreeze")
    public String batchFreeze(@RequestParam(value = "ids", required = false) List<Long> ids,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        SysUser user = currentUser(session);
        try {
            int rows = fileInfoService.batchFreeze(ids, user.getId());
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, "已冻结 " + rows + " 个文件");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/file/list";
    }

    // ==================================================================
    // 冻结 / 解冻下载（只有上传人本人可操作）
    // ==================================================================

    @PostMapping("/freeze")
    public String freeze(@RequestParam("id") Long id, HttpSession session,
                         RedirectAttributes redirectAttributes) {
        changeFreeze(id, session, redirectAttributes, true);
        return "redirect:/file/list";
    }

    @PostMapping("/unfreeze")
    public String unfreeze(@RequestParam("id") Long id, HttpSession session,
                           RedirectAttributes redirectAttributes) {
        changeFreeze(id, session, redirectAttributes, false);
        return "redirect:/file/list";
    }

    private void changeFreeze(Long id, HttpSession session, RedirectAttributes redirectAttributes,
                              boolean freeze) {
        SysUser user = currentUser(session);
        try {
            fileInfoService.changeFreeze(id, user.getId(), freeze);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG,
                    freeze ? "已冻结该文件的下载" : "已恢复该文件的下载");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
    }

    // ==================================================================
    // 逻辑删除（课后拓展）
    // ==================================================================

    @PostMapping("/delete")
    public String delete(@RequestParam("id") Long id, HttpSession session,
                         RedirectAttributes redirectAttributes) {
        SysUser user = currentUser(session);
        try {
            fileInfoService.logicDelete(id, user.getId());
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, "已删除该记录");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/file/list";
    }

    // ==================================================================
    // 下载日志
    // ==================================================================

    @GetMapping("/logs")
    public String logs(HttpSession session, Model model) {
        SysUser user = currentUser(session);
        model.addAttribute("logs", downloadLogService.listMine(user.getId()));
        return "file/logs";
    }

    // ==================================================================
    // 私有方法
    // ==================================================================

    /** 从 Session 取当前登录用户；拦截器已保证存在，这里只是兜底 */
    private SysUser currentUser(HttpSession session) {
        SysUser user = (SysUser) session.getAttribute(WebConst.SESSION_USER);
        if (user == null) {
            throw new BusinessException(401, WebConst.MSG_NOT_LOGIN);
        }
        return user;
    }

    /** 把磁盘文件流式写进响应；下载与预览共用，避免两处拷贝逻辑走岔 */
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

    private String join(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                sb.append("；");
            }
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    private String readableSize(long size) {
        if (size < 1024 * 1024) {
            return String.format("%.1f KB", size / 1024.0);
        }
        return String.format("%.0f MB", size / (1024.0 * 1024.0));
    }
}
