package com.agritrace.backend.service;

import com.agritrace.backend.dto.admin.AdminProductCategoryForm;
import com.agritrace.backend.vo.admin.AdminProductCategoryRow;
import java.util.List;

public interface AdminProductCategoryService {
    List<AdminProductCategoryRow> list();
    void create(AdminProductCategoryForm form);
}
