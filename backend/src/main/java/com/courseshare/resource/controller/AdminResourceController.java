package com.courseshare.resource.controller;

import com.courseshare.auth.annotation.RequirePermission;
import com.courseshare.auth.model.CurrentUser;
import com.courseshare.auth.service.CurrentUserService;
import com.courseshare.common.api.ApiResponse;
import com.courseshare.common.api.PageResult;
import com.courseshare.log.annotation.OperationLog;
import com.courseshare.resource.dto.AuditApproveRequest;
import com.courseshare.resource.dto.AuditRejectRequest;
import com.courseshare.resource.dto.BatchPublishRequest;
import com.courseshare.resource.dto.ResourceQuery;
import com.courseshare.resource.service.FileService;
import com.courseshare.resource.service.ResourceService;
import com.courseshare.resource.vo.ResourceListItemVO;
import com.courseshare.resource.vo.ResourceDetailVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * 管理员端资源管理接口
 * 提供资源审核列表、详情、下载、审核通过/驳回、批量发布、下架、删除等后台能力
 */
@RestController
@RequestMapping("/api/admin/resources")
public class AdminResourceController {

    // 资源业务服务
    private final ResourceService resourceService;
    // 获取当前登录用户服务
    private final CurrentUserService currentUserService;

    /**
     * 构造注入
     * @param resourceService 资源业务Service
     * @param currentUserService 当前用户服务
     */
    public AdminResourceController(ResourceService resourceService, CurrentUserService currentUserService) {
        this.resourceService = resourceService;
        this.currentUserService = currentUserService;
    }

    /**
     * 分页查询资源审核列表
     * @param query 查询条件，分页、筛选参数
     * @return 分页资源列表
     */
    @RequirePermission("resource:audit:list")
    @GetMapping
    public ApiResponse<PageResult<ResourceListItemVO>> page(@ModelAttribute ResourceQuery query) {
        return ApiResponse.success(resourceService.adminPage(query));
    }

    /**
     * 获取资源详情（管理员后台查看）
     * @param id 资源id
     * @return 资源详情VO
     */
    @RequirePermission("resource:audit:list")
    @GetMapping("/{id}")
    public ApiResponse<ResourceDetailVO> detail(@PathVariable Long id) {
        return ApiResponse.success(resourceService.adminDetail(id));
    }

    /**
     * 管理员后台下载资源文件
     * @param id 资源id
     * @return 流式响应，返回文件流
     */
    @RequirePermission("resource:audit:list")
    @GetMapping("/{id}/download")
    public ResponseEntity<StreamingResponseBody> download(@PathVariable Long id) {
        // 准备管理员下载文件信息，包含文件路径、原始文件名
        FileService.DownloadFile download = resourceService.prepareAdminDownload(id);
        // 文件名兜底，为空则默认叫resource
        String filename = download.originalName() == null || download.originalName().isBlank()
                ? "resource"
                : download.originalName();
        // 流式输出，避免大文件全加载进内存
        StreamingResponseBody body = outputStream -> {
            try (InputStream input = Files.newInputStream(download.path())) {
                input.transferTo(outputStream);
            }
        };

        // 获取文件大小
        long contentLength;
        try {
            contentLength = Files.size(download.path());
        } catch (IOException exception) {
            contentLength = 0;
        }
        // 组装响应头：附件下载、禁用缓存、防MIME嗅探
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(contentLength)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(filename, StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(body);
    }

    /**
     * 审核通过资源
     * @param id 资源id
     * @param body 审核请求体（版本号）
     * @param request http请求对象，用于获取登录用户
     * @return 无返回数据
     */
    @RequirePermission("resource:audit")
    @OperationLog(module = "审核", action = "审核通过")
    @PostMapping("/{id}/approve")
    public ApiResponse<Void> approve(
            @PathVariable Long id,
            @Valid @RequestBody AuditApproveRequest body,
            HttpServletRequest request) {
        // 获取当前登录管理员
        CurrentUser user = currentUserService.require(request);
        // 调用审核通过逻辑
        resourceService.approve(id, body.version(), user.id());
        return ApiResponse.success();
    }

    /**
     * 驳回资源
     * @param id 资源id
     * @param body 驳回请求体（版本、驳回备注）
     * @param request http请求对象，用于获取登录用户
     * @return 无返回数据
     */
    @RequirePermission("resource:audit")
    @OperationLog(module = "审核", action = "驳回资源")
    @PostMapping("/{id}/reject")
    public ApiResponse<Void> reject(
            @PathVariable Long id,
            @Valid @RequestBody AuditRejectRequest body,
            HttpServletRequest request) {
        CurrentUser user = currentUserService.require(request);
        resourceService.reject(id, body.version(), body.remark(), user.id());
        return ApiResponse.success();
    }

    /**
     * 批量发布资源
     * @param body 批量发布请求，包含资源id列表
     * @param request http请求对象，用于获取登录用户
     * @return 成功发布数量
     */
    @RequirePermission("resource:publish")
    @OperationLog(module = "审核", action = "批量发布")
    @PostMapping("/batch-publish")
    public ApiResponse<Integer> batchPublish(
            @Valid @RequestBody BatchPublishRequest body,
            HttpServletRequest request) {
        CurrentUser user = currentUserService.require(request);
        return ApiResponse.success(resourceService.batchPublish(body, user.id()));
    }

    /**
     * 管理员手动下架资源
     * @param id 资源id
     * @param body 请求体，携带版本号做乐观锁
     * @return 无返回数据
     */
    @RequirePermission("resource:offline:any")
    @OperationLog(module = "资源", action = "管理员下架")
    @PostMapping("/{id}/offline")
    public ApiResponse<Void> offline(
            @PathVariable Long id,
            @Valid @RequestBody AuditApproveRequest body) {
        resourceService.adminOffline(id, body.version());
        return ApiResponse.success();
    }

    /**
     * 管理员删除资源
     * @param id 资源id
     * @return 204 NoContent
     */
    @RequirePermission("resource:delete:any")
    @OperationLog(module = "资源", action = "管理员删除")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        resourceService.adminDelete(id);
        return ResponseEntity.noContent().build();
    }
}
