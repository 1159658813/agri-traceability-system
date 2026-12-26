package com.agritrace.backend.vo.admin;

import java.util.List;

public record AdminLogisticsPage(long total, int pageNum, int pageSize,
                                 List<AdminLogisticsRow> records) {
}
