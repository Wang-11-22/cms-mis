package com.lab.cms.attachment.controller;

import com.lab.cms.attachment.entity.SysAttachment;
import com.lab.cms.attachment.service.AttachmentService;
import com.lab.cms.attachment.vo.AttachmentVO;
import com.lab.cms.auth.login.LoginContext;
import com.lab.cms.auth.login.LoginUser;
import com.lab.cms.auth.login.PermConstants;
import com.lab.cms.common.Result;
import com.lab.cms.log.annotation.OperLog;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.List;

/**
 * 附件上传与下载。
 * <p>上传只要求登录（头像、文章配图等场景通用）；
 * 删除要求本人或 user:manage。</p>
 */
@RestController
@RequestMapping("/api/attachments")
public class AttachmentController {

    private final AttachmentService attachmentService;

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    /**
     * 上传：file + bizType + bizId。
     * <p>头像传 bizType=user、bizId=用户 id；文章配图传 article。
     * recordParams=false：不把文件流写进日志参数。</p>
     */
    @PostMapping
    @OperLog(module = "附件管理", operation = "上传附件", recordParams = false)
    public Result<AttachmentVO> upload(@RequestParam("file") MultipartFile file,
                                       @RequestParam(value = "bizType", required = false) String bizType,
                                       @RequestParam(value = "bizId", required = false) Long bizId,
                                       HttpServletRequest request) throws IOException {
        // 上传人从会话取，不信任前端传的 userId
        LoginUser loginUser = LoginContext.require(request);
        return Result.ok(attachmentService.upload(file, bizType, bizId, loginUser.getUserId()));
    }

    @GetMapping("/{id}")
    public Result<AttachmentVO> detail(@PathVariable Long id) {
        return Result.ok(attachmentService.detail(id));
    }

    @GetMapping
    public Result<List<AttachmentVO>> list(@RequestParam(required = false) String bizType,
                                           @RequestParam(required = false) Long bizId) {
        return Result.ok(attachmentService.listByBiz(bizType, bizId));
    }

    /** 下载/预览：inline 便于图片直接显示，文件名按原始名编码 */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        SysAttachment entity = attachmentService.requireForDownload(id);
        Resource resource = new FileSystemResource(attachmentService.resolvePath(entity));
        String encoded = URLEncoder.encode(entity.getOriginName(), StandardCharsets.UTF_8).replace("+", "%20");
        MediaType mediaType = entity.getContentType() == null
                ? MediaType.APPLICATION_OCTET_STREAM
                : MediaType.parseMediaType(entity.getContentType());
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename*=UTF-8''" + encoded)
                .body(resource);
    }
    /** 删除：本人或管理员；普通用户不能删别人的附件 */
    @DeleteMapping("/{id}")
    @OperLog(module = "附件管理", operation = "删除附件", recordParams = false)
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        LoginUser loginUser = LoginContext.require(request);
        boolean admin = loginUser.getPermissionCodes() != null
                && loginUser.getPermissionCodes().contains(PermConstants.USER_MANAGE);
        attachmentService.delete(id, loginUser.getUserId(), admin);
        return Result.ok();
    }
}