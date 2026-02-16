package com.linkedin.posts_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@FeignClient(name="connections-service", path="/connections")
public interface ConnectionsClient {
    @GetMapping("/first-degree")
    List<com.linkedin.posts_service.dto.PersonDto> getFirstConnections();
}
