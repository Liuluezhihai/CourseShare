package com.courseshare.recommendation.vo;

/**
 * 向量重建任务接收响应VO
 * 用于接收触发重建接口的返回结果
 */
public record RebuildAcceptedVO(boolean started, long totalPublished, String message) {
}
