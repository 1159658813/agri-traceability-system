package com.agritrace.backend.service.impl;

import com.agritrace.backend.dao.AdminProductCategoryMapper;
import com.agritrace.backend.dto.admin.AdminProductCategoryForm;
import com.agritrace.backend.service.AdminProductCategoryProblem;
import com.agritrace.backend.service.AdminProductCategoryService;
import com.agritrace.backend.vo.admin.AdminProductCategoryRow;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminProductCategoryServiceImpl implements AdminProductCategoryService {
    private final AdminProductCategoryMapper mapper;

    public AdminProductCategoryServiceImpl(AdminProductCategoryMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminProductCategoryRow> list() {
        return mapper.list();
    }

    @Override
    @Transactional
    public void create(AdminProductCategoryForm form) {
        String name = form == null || form.categoryName() == null ? "" : form.categoryName().strip();
        if (name.isBlank() || name.length() > 60 || name.chars().anyMatch(Character::isISOControl)
                || name.contains("【演示】")) {
            throw new AdminProductCategoryProblem(400, "请输入1至60字的正式分类名称，不含控制字符");
        }
        Integer sortOrder = form.sortOrder();
        if (sortOrder == null || sortOrder < 0 || sortOrder > 9999) {
            throw new AdminProductCategoryProblem(400, "排序值须为0至9999的整数");
        }
        try {
            if (mapper.create(name, sortOrder) != 1) {
                throw new AdminProductCategoryProblem(409, "分类保存失败，请刷新后核对");
            }
        } catch (DuplicateKeyException error) {
            throw new AdminProductCategoryProblem(409, "该分类名称已存在，请勿重复创建");
        }
    }
}
