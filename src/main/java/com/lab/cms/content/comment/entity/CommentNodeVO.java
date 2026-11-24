package com.lab.cms.content.comment.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

/**
 * 评论树节点：在 {@link CommentVO} 基础上带子评论列表。
 * <p>组树在 Service 层内存完成（一次查全量再挂父子），不做递归查库，避免 N+1。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CommentNodeVO extends CommentVO {

    private static final long serialVersionUID = 1L;

    /** 子评论，按 create_time 正序 */
    private List<CommentNodeVO> children = new ArrayList<>();
}
