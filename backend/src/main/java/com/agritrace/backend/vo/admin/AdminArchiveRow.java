package com.agritrace.backend.vo.admin;

import java.time.LocalDateTime;

public record AdminArchiveRow(long id, String batchNo, String productName,
                              String baseName, String farmerName, String subject,
                              String status, LocalDateTime eventAt, String detail) {
}
