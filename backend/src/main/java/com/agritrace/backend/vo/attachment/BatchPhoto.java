package com.agritrace.backend.vo.attachment;

import java.time.LocalDateTime;

public record BatchPhoto(Long id, String relatedType, Long relatedId,
                         boolean publicVisible, LocalDateTime createdAt) {
}
