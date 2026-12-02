package com.RQ.tuyunthinktank.vector;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * description: 大模型理解后的图片检索计划，供普通画面向量检索和 AI 多路检索共用
 *
 * @author richdu
 * @date 2026/12/2 18:10
 */
@Data
public class PictureQueryPlan implements Serializable {

    /**
     * 用户原始输入
     */
    private String originalQuery;

    /**
     * 供多模态向量模型编码的结构化画面描述
     */
    private String structuredText;

    /**
     * 画面主体
     */
    private String subject;

    /**
     * 画面场景
     */
    private String scene;

    /**
     * 光线
     */
    private String lighting;

    /**
     * 色调
     */
    private String colorTone;

    /**
     * 构图
     */
    private String composition;

    /**
     * 画幅
     */
    private String aspectRatio;

    /**
     * 明确排除项
     */
    private List<String> exclusions = new ArrayList<>();

    /**
     * 关键词和同义视觉词，用于标题、简介、标签和图谱召回
     */
    /**
     * 供画面向量召回的短视觉描述
     */
    private List<String> visualQueries = new ArrayList<>();

    private List<String> keywords = new ArrayList<>();

    /**
     * 用户明确要求必须出现的视觉条件
     */
    private List<String> mustInclude = new ArrayList<>();

    /**
     * 用户明确不希望出现的视觉条件
     */
    private List<String> avoid = new ArrayList<>();

    private static final long serialVersionUID = 1L;
}
