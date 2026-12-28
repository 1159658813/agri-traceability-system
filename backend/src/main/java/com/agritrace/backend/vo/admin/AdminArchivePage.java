package com.agritrace.backend.vo.admin;

import java.util.List;

public record AdminArchivePage(long total, List<AdminArchiveRow> records) {
}
