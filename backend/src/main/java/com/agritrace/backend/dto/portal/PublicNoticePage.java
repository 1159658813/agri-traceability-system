package com.agritrace.backend.dto.portal;

import java.util.List;

public record PublicNoticePage(long total, List<PublicNotice> records) {}
