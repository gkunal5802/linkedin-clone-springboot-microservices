package com.linkedin.posts_service.event;

import lombok.Builder;
import lombok.Data;

@Data
public class PostCreatedEvent {
    Long creatorId;
    Long postId;
    String content;
}
