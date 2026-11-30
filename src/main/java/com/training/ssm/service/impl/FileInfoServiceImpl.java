package com.training.ssm.service.impl;

import com.training.ssm.common.WebConst;
import com.training.ssm.dto.FileStats;
import com.training.ssm.dto.PageResult;
import com.training.ssm.dto.UploadResult;
import com.training.ssm.entity.FileInfo;
import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.mapper.FileInfoMapper;
import com.training.ssm.service.FileInfoService;
import com.training.ssm.util.FileUtil;
import com.training.ssm.util.Md5Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 文件业务实现。
 *
 * <p>上传链路（服务端三要点，缺一不可，全部不依赖前端）：</p>
 * <ol>
 *   <li>大小校验：单文件不超过 10MB；</li>
 *   <li>类型校验：扩展名必须在白名单内；</li>
 *   <li>安全重命名：落盘名由 UUID + 原扩展名生成，用户原始名只进数据库。</li>
 * </ol>
 *
 * <p>落盘路径：{upload.base.path}/{username}/{yyyy}/{MM}/{category}/{uuid}.{ext}
 * ——既按日期分目录避免单目录堆积，又按类型分类，目录结构本身可读。</p>
 */
@Service
public class FileInfoServiceImpl implements FileInfoService {

    private static final Logger log = LoggerFactory.getLogger(FileInfoServiceImpl.class);

    private final FileInfoMapper fileInfoMapper;

    /** 上传根目录，来自 upload.properties，代码中不出现任何盘符 */
    @Value("${upload.base.path}")
    private String basePath;

    /** 单文件大小上限（字节） */
    @Value("${upload.max.size}")
    private long maxSize;

    /** 扩展名白名单，逗号分隔 */
    @Value("${upload.allowed.ext}")
    private String allowedExt;

    /** 日期目录格式 */
    @Value("${upload.date.pattern}")
    private String datePattern;

    @Autowired
    public FileInfoServiceImpl(FileInfoMapper fileInfoMapper) {
        this.fileInfoMapper = fileInfoMapper;
    }

    @Override
    public List<FileInfo> listMine(Long uploaderId) {
        if (uploaderId == null) {
            return new ArrayList<FileInfo>();
        }
        return fileInfoMapper.selectByUploader(uploaderId);
    }

    @Override
    public PageResult<FileInfo> pageMine(Long uploaderId, int page, int size,
                                         String keyword, Integer status) {
        int safePage = page < 1 ? 1 : page;
        // 每页条数限幅：防止前端传 size=100000 把库拖垮
        int safeSize = size < 1 ? 10 : Math.min(size, 100);
        String kw = keyword == null ? null : keyword.trim();

        long total = fileInfoMapper.countPaged(uploaderId, kw, status);
        int totalPages = (int) ((total + safeSize - 1) / safeSize);
        // 页码越界时回落到最后一页，避免翻过头看到空列表
        if (totalPages > 0 && safePage > totalPages) {
            safePage = totalPages;
        }
        List<FileInfo> rows = fileInfoMapper.selectPage(uploaderId, kw, status,
                (safePage - 1) * safeSize, safeSize);
        return new PageResult<FileInfo>(rows, safePage, safeSize, total);
    }

    @Override
    public FileStats stats(Long uploaderId) {
        Map<String, Object> map = fileInfoMapper.selectStats(uploaderId);
        long count = toLong(map == null ? null : map.get("totalCount"));
        long size = toLong(map == null ? null : map.get("totalSize"));
        long month = toLong(map == null ? null : map.get("monthCount"));
        return new FileStats(count, size, month);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDelete(List<Long> fileIds, Long uploaderId) {
        return batchUpdateStatus(fileIds, uploaderId, FileInfo.STATUS_DELETED);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchFreeze(List<Long> fileIds, Long uploaderId) {
        return batchUpdateStatus(fileIds, uploaderId, FileInfo.STATUS_FROZEN);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rename(Long fileId, Long uploaderId, String newName) {
        FileInfo info = requireOwnedFile(fileId, uploaderId);
        String cleaned = cleanOriginName(newName);
        if (cleaned.length() == 0 || "未命名文件".equals(cleaned)) {
            throw new BusinessException("文件名不能为空");
        }
        // 扩展名必须与磁盘文件一致，否则下载出来的名字会误导用户
        String ext = info.getExt();
        if (ext != null && ext.length() > 0
                && !cleaned.toLowerCase().endsWith("." + ext)) {
            int dot = cleaned.lastIndexOf('.');
            if (dot > 0) {
                cleaned = cleaned.substring(0, dot);
            }
            cleaned = cleaned + "." + ext;
        }
        if (cleaned.equals(info.getOriginName())) {
            return;
        }
        int rows = fileInfoMapper.updateOriginName(fileId, uploaderId, cleaned);
        if (rows == 0) {
            throw new BusinessException(404, WebConst.MSG_FILE_NOT_FOUND);
        }
        log.info("重命名 fileId={} {} -> {}", fileId, info.getOriginName(), cleaned);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<UploadResult> upload(MultipartFile[] files, SysUser user) {
        if (user == null) {
            throw new BusinessException(401, WebConst.MSG_NOT_LOGIN);
        }
        if (files == null || files.length == 0) {
            throw new BusinessException("请至少选择一个文件");
        }

        List<UploadResult> results = new ArrayList<UploadResult>(files.length);
        for (MultipartFile file : files) {
            String originName = cleanOriginName(file.getOriginalFilename());

            // ---------- 校验 1：空文件 ----------
            if (file.isEmpty() || file.getSize() <= 0) {
                results.add(UploadResult.fail(originName, "空文件，已跳过"));
                continue;
            }

            // ---------- 校验 2：大小（服务端判定，前端校验只作体验优化） ----------
            if (file.getSize() > maxSize) {
                results.add(UploadResult.fail(originName,
                        "超过 " + readable(maxSize) + " 上限，当前 " + readable(file.getSize())
                                + "（" + file.getSize() + " 字节）"));
                continue;
            }

            // ---------- 校验 3：扩展名白名单 ----------
            String ext = FileUtil.getExtension(originName);
            if (!FileUtil.isAllowedExtension(ext, allowedExt)) {
                results.add(UploadResult.fail(originName,
                        "不支持的文件类型" + (ext.length() == 0 ? "（无扩展名）" : "（." + ext + "）")
                                + "，仅允许 " + allowedExt));
                continue;
            }

            // ---------- 去重（课后拓展）：同一用户相同内容只保留一份 ----------
            String md5;
            try {
                InputStream in = file.getInputStream();
                try {
                    md5 = Md5Util.md5(in);
                } finally {
                    in.close();
                }
            } catch (IOException e) {
                log.error("计算文件摘要失败 originName={}", originName, e);
                results.add(UploadResult.fail(originName, "读取文件失败，请重试"));
                continue;
            }
            FileInfo exist = fileInfoMapper.selectByUploaderAndMd5(user.getId(), md5);
            if (exist != null) {
                results.add(UploadResult.fail(originName,
                        "已存在内容相同的文件《" + exist.getOriginName() + "》，无需重复提交"));
                continue;
            }

            // ---------- 落盘：UUID 重命名 + 日期目录 + 类型分类 ----------
            Date now = new Date();
            String storeName = FileUtil.buildStoreName(ext);
            String category = FileUtil.getCategory(ext);
            String relativeDir = user.getUsername() + "/"
                    + FileUtil.buildDatePath(now, datePattern) + "/" + category;
            Path targetDir = Paths.get(basePath).resolve(relativeDir).normalize();
            Path targetFile = targetDir.resolve(storeName);
            String relativePath = relativeDir + "/" + storeName;

            try {
                Files.createDirectories(targetDir);
                copy(file, targetFile.toFile());
            } catch (IOException e) {
                log.error("文件落盘失败 target={}", targetFile, e);
                results.add(UploadResult.fail(originName, "文件保存失败，请检查上传目录权限"));
                continue;
            }

            // ---------- 入库：磁盘存文件，数据库存元信息 ----------
            FileInfo info = new FileInfo();
            info.setOriginName(originName);
            info.setStoreName(storeName);
            info.setFilePath(relativePath);
            info.setExt(ext);
            info.setFileSize(file.getSize());
            info.setContentType(file.getContentType());
            info.setUploaderId(user.getId());
            info.setCreateTime(now);
            info.setStatus(FileInfo.STATUS_NORMAL);
            info.setMd5(md5);

            try {
                fileInfoMapper.insert(info);
            } catch (RuntimeException e) {
                // 入库失败必须把刚写的磁盘文件删掉，否则留下无人引用的孤儿文件
                deleteQuietly(targetFile.toFile());
                log.error("元信息入库失败，已回滚磁盘文件 path={}", relativePath, e);
                throw new BusinessException(500, "保存文件信息失败，请重试");
            }

            log.info("上传成功 user={} originName={} storePath={} size={}",
                    user.getUsername(), originName, relativePath, file.getSize());
            results.add(UploadResult.ok(originName));
        }
        return results;
    }

    @Override
    public FileInfo getForDownload(Long fileId, SysUser user) {
        if (user == null) {
            throw new BusinessException(401, WebConst.MSG_NOT_LOGIN);
        }
        if (fileId == null) {
            throw new BusinessException("缺少文件 ID");
        }

        // 关键：只按数据库主键取路径，绝不用前端传来的文件名拼路径
        FileInfo info = fileInfoMapper.selectById(fileId);
        if (info == null || info.getStatus() == null || info.getStatus() == FileInfo.STATUS_DELETED) {
            throw new BusinessException(404, WebConst.MSG_FILE_NOT_FOUND);
        }

        // 归属校验：非本人文件一律拒绝（一票否决项：越权下载）
        if (!user.getId().equals(info.getUploaderId())) {
            log.warn("越权下载被拦截 fileId={} ownerId={} visitorId={}",
                    fileId, info.getUploaderId(), user.getId());
            throw new BusinessException(403, WebConst.MSG_NO_PERMISSION);
        }

        // 冻结校验：上传人可以冻结自己的下载
        if (info.getStatus() == FileInfo.STATUS_FROZEN) {
            throw new BusinessException(403, WebConst.MSG_FILE_FROZEN);
        }
        return info;
    }

    @Override
    public File resolveFile(FileInfo fileInfo) {
        Path base = Paths.get(basePath).toAbsolutePath().normalize();
        Path target = base.resolve(fileInfo.getFilePath()).normalize();
        // 双保险：即便数据库被写入异常路径，也不允许跳出上传根目录
        if (!target.startsWith(base)) {
            log.error("检测到越界文件路径 filePath={}", fileInfo.getFilePath());
            throw new BusinessException(403, "非法的文件路径");
        }
        return target.toFile();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeFreeze(Long fileId, Long uploaderId, boolean freeze) {
        FileInfo info = requireOwnedFile(fileId, uploaderId);
        int target = freeze ? FileInfo.STATUS_FROZEN : FileInfo.STATUS_NORMAL;
        if (info.getStatus() != null && info.getStatus() == target) {
            return;
        }
        fileInfoMapper.updateStatus(fileId, target);
        log.info("{}下载 fileId={} ownerId={}", freeze ? "冻结" : "解冻", fileId, uploaderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void logicDelete(Long fileId, Long uploaderId) {
        requireOwnedFile(fileId, uploaderId);
        fileInfoMapper.updateStatus(fileId, FileInfo.STATUS_DELETED);
        // 逻辑删除：记录置 0，磁盘文件保留，便于追溯与误删恢复
        log.info("逻辑删除 fileId={} ownerId={}", fileId, uploaderId);
    }

    /**
     * 冻结 / 删除的公共前置校验：文件必须存在、未被删除、且属于当前用户。
     */
    private FileInfo requireOwnedFile(Long fileId, Long uploaderId) {
        if (fileId == null) {
            throw new BusinessException("缺少文件 ID");
        }
        FileInfo info = fileInfoMapper.selectById(fileId);
        if (info == null || info.getStatus() == null || info.getStatus() == FileInfo.STATUS_DELETED) {
            throw new BusinessException(404, WebConst.MSG_FILE_NOT_FOUND);
        }
        if (!info.getUploaderId().equals(uploaderId)) {
            log.warn("越权操作被拦截 fileId={} ownerId={} visitorId={}",
                    fileId, info.getUploaderId(), uploaderId);
            throw new BusinessException(403, WebConst.MSG_NO_PERMISSION);
        }
        return info;
    }

    /**
     * 只取文件名本身：浏览器理论上只提交文件名，但仍要防御带路径的构造请求，
     * 同时剔除控制字符，避免响应头注入。
     */
    private String cleanOriginName(String original) {
        if (original == null || original.trim().length() == 0) {
            return "未命名文件";
        }
        String name = original.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.replaceAll("[\\r\\n\\t]", "_").trim();
        if (name.length() == 0) {
            return "未命名文件";
        }
        // 数据库列宽 255，超长截断（保留扩展名）
        if (name.length() > 200) {
            String ext = FileUtil.getExtension(name);
            name = name.substring(0, 190) + (ext.length() > 0 ? "." + ext : "");
        }
        return name;
    }

    /** 流式拷贝，避免一次性把文件读进内存 */
    private void copy(MultipartFile source, File target) throws IOException {
        InputStream in = source.getInputStream();
        try {
            OutputStream out = new BufferedOutputStream(new FileOutputStream(target));
            try {
                byte[] buffer = new byte[8192];
                int len;
                while ((len = in.read(buffer)) != -1) {
                    out.write(buffer, 0, len);
                }
                out.flush();
            } finally {
                out.close();
            }
        } finally {
            in.close();
        }
    }

    private void deleteQuietly(File file) {
        try {
            if (file.exists() && !file.delete()) {
                log.warn("临时文件删除失败 path={}", file.getAbsolutePath());
            }
        } catch (RuntimeException e) {
            log.warn("临时文件删除异常 path={}", file.getAbsolutePath(), e);
        }
    }

    private String readable(long size) {
        if (size < 1024) {
            return size + " B";
        }
        if (size < 1024 * 1024) {
            return String.format("%.1f KB", size / 1024.0);
        }
        // 整 MB 时不带小数，避免「超过 10.00 MB 上限，当前 10.00 MB」这种自相矛盾的提示
        if (size % (1024 * 1024) == 0) {
            return (size / (1024 * 1024)) + " MB";
        }
        return String.format("%.2f MB", size / (1024.0 * 1024.0));
    }

    /** 批量改状态的公共实现：空集合直接返回 0，单次最多 200 条 */
    private int batchUpdateStatus(List<Long> fileIds, Long uploaderId, int status) {
        if (fileIds == null || fileIds.isEmpty()) {
            throw new BusinessException("请先选择要操作的文件");
        }
        if (fileIds.size() > 200) {
            throw new BusinessException("一次最多操作 200 个文件");
        }
        return fileInfoMapper.updateStatusBatch(fileIds, uploaderId, status);
    }

    private long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    /** 仅用于日志时间展示 */
    @SuppressWarnings("unused")
    private String formatTime(Date date) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
    }
}
