package com.courseshare.learning.vo;

import com.courseshare.resource.vo.ResourceListItemVO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户学习资源VO
 * 继承资源基础摘要VO，在资源信息之上叠加【用户个人学习记录】数据
 * 用于 LearningService 的 detail、page 接口返回（我的学习列表、单条学习详情）
 */
@Data
@EqualsAndHashCode(callSuper = true) // equals、hashCode 同时包含父类资源字段 + 子类学习字段
public class LearningResourceVO extends ResourceListItemVO {
    // 学习状态：WISH=1待学、IN_PROGRESS=2学习中、COMPLETED=3已完成
    private Integer learningStatus;
    // 累计学习时长，单位：秒（心跳持续累加、手动编辑修改）
    private Long learningSeconds;
    // 用户填写的学习笔记
    private String note;
    // 最后一次学习时间（最后一次心跳上报时间）
    private LocalDateTime lastStudiedAt;
    // 标记完成的时间
    private LocalDateTime completedAt;
    // 学习记录的乐观锁版本号，修改学习记录时用来做并发控制
    private Integer learningVersion;
    // 资源是否上架可用：true正常，false已下架
    private Boolean resourceAvailable;
}
