package com.lab.cms.attachment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.cms.attachment.entity.SysAttachment;
import com.lab.cms.attachment.mapper.SysAttachmentMapper;
import com.lab.cms.attachment.service.AttachmentService;
import com.lab.cms.attachment.vo.AttachmentVO;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AttachmentServiceImpl implements AttachmentService {

    private static final Logger log = LoggerFactory.getLogger(AttachmentServiceImpl.class);

    /** 允许的扩展名白名单：不做内容嗅探，但至少挡住 .jsp/.exe 这类危险后缀 */
    private static final Set<String> ALLOWED_EXT = new HashSet<>(Arrays.asList(
            "jpg", "jpeg", "png", "gif", "webp", "bmp",
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "txt", "md", "zip"));

    private static final long MAX_SIZE = 15L * 1024 * 1024;
    private static final DateTimeFormatter DIR_FMT = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private final SysAttachmentMapper attachmentMapper;

    /** 上传根目录：外部目录，重新部署 war 不会丢文件 */
    private final String uploadDir;

    public AttachmentServiceImpl(SysAttachmentMapper attachmentMapper,
                                 @Value("${upload.dir:}") String uploadDir) {
        this.attachmentMapper = attachmentMapper;
        // 未配置 upload.dir 时放到当前用户主目录，避免教师机器没有 D: 盘导致上传失败
        this.uploadDir = StringUtils.hasText(uploadDir)
                ? uploadDir.trim()
                : System.getProperty("user.home") + "/cms-mis-upload";
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AttachmentVO upload(MultipartFile file, String bizType, Long bizId, Long uploaderId) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "请选择要上传的文件");
        }
        // 先按大小拦截，避免把超大文件写进磁盘
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "文件不能超过 15MB");
        }

        String originName = StringUtils.cleanPath(file.getOriginalFilename() == null
                ? "unknown" : file.getOriginalFilename());
        String ext = extensionOf(originName);
        // 前端 accept 只是提示，后端必须再按白名单校验一次
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "不支持的文件类型：" + (ext.isEmpty() ? "无扩展名" : ext));
        }

        // 磁盘名用 UUID，彻底避免原名中的中文、空格与 ../ 造成的路径穿越
        String storeName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String relativeDir = LocalDate.now().format(DIR_FMT);
        String relativePath = relativeDir + "/" + storeName;

        Path rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = rootDir.resolve(relativePath).normalize();
        if (!target.startsWith(rootDir)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "非法的文件路径");
        }
        // 按年月日分层建目录；目录已存在时 createDirectories 不会报错
        Files.createDirectories(target.getParent());
        file.transferTo(target.toFile());

        // 落盘成功后再写库：file_path 存相对路径，换部署根目录不用改数据
        SysAttachment entity = new SysAttachment();
        entity.setOriginName(originName);
        entity.setStoreName(storeName);
        entity.setFilePath(relativePath);
        entity.setExt(ext);
        entity.setFileSize(file.getSize());
        entity.setContentType(file.getContentType());
        entity.setBizType(StringUtils.hasText(bizType) ? bizType : "attachment");
        entity.setBizId(bizId);
        entity.setUploaderId(uploaderId);
        entity.setStatus(1);
        attachmentMapper.insert(entity);

        log.info("附件上传成功: id={}, name={}, size={}, biz={}/{}",
                entity.getId(), originName, file.getSize(), entity.getBizType(), bizId);
        return toVO(entity);
    }

    @Override
    public AttachmentVO detail(Long id) {
        return toVO(getExisting(id));
    }

    @Override
    public List<AttachmentVO> listByBiz(String bizType, Long bizId) {
        LambdaQueryWrapper<SysAttachment> wrapper = new LambdaQueryWrapper<SysAttachment>()
                .eq(SysAttachment::getStatus, 1)
                .orderByDesc(SysAttachment::getId);
        if (StringUtils.hasText(bizType)) {
            wrapper.eq(SysAttachment::getBizType, bizType);
        }
        if (bizId != null) {
            wrapper.eq(SysAttachment::getBizId, bizId);
        }
        return attachmentMapper.selectList(wrapper).stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, Long operatorId, boolean admin) {
        SysAttachment entity = getExisting(id);
        if (!admin && !entity.getUploaderId().equals(operatorId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能删除自己上传的附件");
        }
        entity.setStatus(0);
        attachmentMapper.updateById(entity);

        // 物理文件删除失败不影响业务，仅记录
        try {
            Path path = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(entity.getFilePath());
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("删除附件文件失败: {}", ex.getMessage());
        }
    }

    @Override
    public SysAttachment requireForDownload(Long id) {
        SysAttachment entity = getExisting(id);
        Path path = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(entity.getFilePath());
        if (!Files.exists(path)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "文件不存在或已被删除");
        }
        return entity;
    }

    @Override
    public Path resolvePath(SysAttachment entity) {
        return Paths.get(uploadDir).toAbsolutePath().normalize().resolve(entity.getFilePath());
    }

    private SysAttachment getExisting(Long id) {
        SysAttachment entity = attachmentMapper.selectById(id);
        if (entity == null || entity.getStatus() == null || entity.getStatus() != 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "附件不存在：" + id);
        }
        return entity;
    }

    private String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private AttachmentVO toVO(SysAttachment entity) {
        AttachmentVO vo = new AttachmentVO();
        vo.setId(entity.getId());
        vo.setOriginName(entity.getOriginName());
        vo.setExt(entity.getExt());
        vo.setFileSize(entity.getFileSize());
        vo.setContentType(entity.getContentType());
        vo.setBizType(entity.getBizType());
        vo.setBizId(entity.getBizId());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUrl("/api/attachments/" + entity.getId() + "/download");
        return vo;
    }
}