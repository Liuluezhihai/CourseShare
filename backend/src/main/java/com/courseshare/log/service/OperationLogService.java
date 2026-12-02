package com.courseshare.log.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.common.api.PageResult;
import com.courseshare.log.dto.LogQuery;
import com.courseshare.log.dto.OperationLogCommand;
import com.courseshare.log.entity.OperationLog;
import com.courseshare.log.mapper.OperationLogMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class OperationLogService {

    private final OperationLogMapper logMapper;

    public OperationLogService(OperationLogMapper logMapper) {
        this.logMapper = logMapper;
    }

    /**
     * 保存一条操作审计日志
     * REQUIRES_NEW：新开独立事务，就算主业务回滚，日志也能保留入库
     * @param command 切面组装好的日志传输对象
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(OperationLogCommand command) {
        OperationLog log = new OperationLog();
        log.setRequestId(command.requestId());
        log.setUserId(command.userId());
        log.setUsernameSnapshot(command.usernameSnapshot());
        log.setModule(limit(command.module(), 50));
        log.setAction(limit(command.action(), 50));
        log.setHttpMethod(limit(command.httpMethod(), 10));
        log.setUri(limit(command.uri(), 255));
        log.setIp(limit(command.ip(), 45));
        log.setDurationMs(command.durationMs());
        log.setSuccess(command.success() ? 1 : 0);
        log.setErrorCode(limit(command.errorCode(), 50));
        log.setErrorMessage(limit(command.errorMessage(), 500));
        log.setParamsJson(command.paramsJson());
        log.setCreatedAt(LocalDateTime.now());
        logMapper.insert(log);
    }

    /**
     * 分页查询操作日志，给后台管理接口使用
     * @param query 前端传入的筛选、分页条件
     * @return 分页结果包装对象
     */
    public PageResult<OperationLog> page(LogQuery query) {
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        // 关键词模糊检索：requestId / 用户名快照 / 请求URI
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            String keyword = query.getKeyword().trim();
            wrapper.and(condition -> condition
                    .like(OperationLog::getRequestId, keyword)
                    .or()
                    .like(OperationLog::getUsernameSnapshot, keyword)
                    .or()
                    .like(OperationLog::getUri, keyword));
        }
        // 按模块精确匹配
        if (query.getModule() != null && !query.getModule().isBlank()) {
            wrapper.eq(OperationLog::getModule, query.getModule().trim());
        }
        // 按操作人userId精准筛选
        if (query.getUserId() != null) {
            wrapper.eq(OperationLog::getUserId, query.getUserId());
        }
        // 按成功/失败状态筛选
        if (query.getSuccess() != null) {
            wrapper.eq(OperationLog::getSuccess, query.getSuccess());
        }
        // 起始日期：当天0点
        if (query.getDateFrom() != null) {
            wrapper.ge(OperationLog::getCreatedAt, query.getDateFrom().atStartOfDay());
        }
        // 结束日期：取到下一天0点，实现包含dateTo当天全部记录
        if (query.getDateTo() != null) {
            wrapper.lt(OperationLog::getCreatedAt, query.getDateTo().plusDays(1).atStartOfDay());
        }
        // 按创建时间倒序，最新日志排在前面
        wrapper.orderByDesc(OperationLog::getCreatedAt);
        return PageResult.from(logMapper.selectPage(
                new Page<>(query.normalizedPage(), query.normalizedSize()),
                wrapper
        ));
    }

    /**
     * 字符串截断工具，防止字段超长超过数据库varchar长度限制
     * @param value 原始字符串
     * @param length 最大允许长度
     * @return 截断后字符串，null直接返回null
     */
    private String limit(String value, int length) {
        if (value == null) {
            return null;
        }
        return value.length() <= length ? value : value.substring(0, length);
    }
}
