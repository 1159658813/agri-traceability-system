package com.agritrace.backend.vo.admin;

import java.util.List;

public record AdminStatisticsOverview(AdminStatisticsCounts counts,
                                      List<AdminStatisticsItem> categories,
                                      long logisticsCount,
                                      List<AdminStatisticsItem> logisticsTypes) {
}
