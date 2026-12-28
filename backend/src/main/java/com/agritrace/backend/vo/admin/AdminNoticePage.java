package com.agritrace.backend.vo.admin;

import java.util.List;

public record AdminNoticePage(long total, List<AdminNoticeRow> records) {}
