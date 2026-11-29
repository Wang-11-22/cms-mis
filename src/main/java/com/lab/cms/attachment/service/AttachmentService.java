package com.lab.cms.attachment.service;

import com.lab.cms.attachment.entity.SysAttachment;
import com.lab.cms.attachment.vo.AttachmentVO;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public interface AttachmentService {

    /** 上传并落库；bizType 为空时默认 attachment */
    AttachmentVO upload(MultipartFile file, String bizType, Long bizId, Long uploaderId) throws IOException;

    /** 元数据 */
    AttachmentVO detail(Long id);

    /** 按业务对象查询 */
    List<AttachmentVO> listByBiz(String bizType, Long bizId);

    /** 逻辑删除并删磁盘文件；仅上传者或管理员可删 */
    void delete(Long id, Long operatorId, boolean admin);

    /** 读取元数据并确认磁盘文件存在 */
    SysAttachment requireForDownload(Long id);

    /** 由元数据解析出磁盘绝对路径 */
    Path resolvePath(SysAttachment entity);
}