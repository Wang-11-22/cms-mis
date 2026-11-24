package com.lab.cms.content.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 分类树节点：分类自身字段 + 子节点 + 文章数。
 * <p>前端分类页直接用此结构递归渲染，不必自己把扁平数组拼成树。</p>
 */
@Data
public class CategoryTreeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long parentId;

    private String name;

    private String code;

    private Integer sort;

    /** 1 启用 / 0 停用 */
    private Integer status;

    /** 该分类下直属文章数（不含子分类） */
    private Long articleCount;

    /** 子分类；叶子节点为空列表而非 null，前端可放心递归 */
    private List<CategoryTreeVO> children = new ArrayList<>();

    private LocalDateTime createTime;
}
