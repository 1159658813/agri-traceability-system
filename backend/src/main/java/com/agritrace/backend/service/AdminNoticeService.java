package com.agritrace.backend.service;

import com.agritrace.backend.dao.AdminNoticeMapper;
import com.agritrace.backend.dto.admin.AdminNoticeForm;
import com.agritrace.backend.vo.admin.AdminNoticePage;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminNoticeService {
    private static final Set<String> TYPES = Set.of("GENERAL", "POLICY", "MAINTENANCE");
    private static final Set<String> STATUSES = Set.of("", "DRAFT", "PUBLISHED", "WITHDRAWN");
    private final AdminNoticeMapper mapper;

    public AdminNoticeService(AdminNoticeMapper mapper) { this.mapper = mapper; }

    @Transactional(readOnly = true)
    public AdminNoticePage list(String status, String type, String keyword, int page, int size) {
        String s = status == null ? "" : status.trim();
        String t = type == null ? "" : type.trim();
        String q = keyword == null ? "" : keyword.trim();
        if (!STATUSES.contains(s) || (!t.isEmpty() && !TYPES.contains(t))
                || q.length() > 100 || page < 1 || page > 100000 || size < 1 || size > 50)
            throw new AdminNoticeProblem(400, "公告查询参数不正确");
        long offset = ((long) page - 1) * size;
        long total = mapper.count(s, t, q);
        return new AdminNoticePage(total, offset >= total ? List.of() : mapper.list(s,t,q,size,offset));
    }

    @Transactional
    public void create(AdminNoticeForm form, long adminId) {
        if (mapper.insertDraft(validate(form), adminId) != 1)
            throw new AdminNoticeProblem(409, "公告保存失败，请重试");
    }

    @Transactional
    public void update(long id, AdminNoticeForm form, long adminId) {
        var clean = validate(form);
        requireEditable(lock(id));
        // MySQL 在未实际修改列时可能报告 0 行；锁定且状态已校验，允许相同内容保存。
        mapper.updateDraft(id, clean, adminId);
    }

    @Transactional
    public void publish(long id, long adminId) {
        requireEditable(lock(id));
        if (mapper.publish(id, adminId) != 1)
            throw new AdminNoticeProblem(409, "公告内容、有效期或状态不符合发布条件，请检查后重试");
    }

    @Transactional
    public void withdraw(long id, long adminId) {
        if (!"PUBLISHED".equals(lock(id))) throw new AdminNoticeProblem(409, "只有已发布公告可以撤回");
        if (mapper.withdraw(id, adminId) != 1) throw new AdminNoticeProblem(409, "公告撤回失败，请刷新");
    }

    private String lock(long id) {
        if (id <= 0) throw new AdminNoticeProblem(400, "公告编号无效");
        String status = mapper.lockStatus(id);
        if (status == null) throw new AdminNoticeProblem(404, "公告不存在");
        return status;
    }

    private void requireEditable(String status) {
        if (!"DRAFT".equals(status) && !"WITHDRAWN".equals(status))
            throw new AdminNoticeProblem(409, "已发布公告须先撤回才能编辑或重新发布");
    }

    private AdminNoticeForm validate(AdminNoticeForm form) {
        if (form == null || form.title() == null || form.content() == null
                || form.noticeType() == null || !TYPES.contains(form.noticeType()) || form.top() == null)
            throw new AdminNoticeProblem(400, "请完整填写公告内容和类型");
        String title = form.title().strip();
        String content = form.content().strip();
        if (title.isBlank() || title.length() > 150 || content.isBlank() || content.length() > 10000)
            throw new AdminNoticeProblem(400, "公告标题须为1至150字，正文须为1至10000字");
        if (form.expiresAt() != null && (form.expiresAt().getYear() < 1000 || form.expiresAt().getYear() > 9999))
            throw new AdminNoticeProblem(400, "公告有效期超出范围");
        return new AdminNoticeForm(title, content, form.noticeType(), form.top(), form.expiresAt());
    }
}
