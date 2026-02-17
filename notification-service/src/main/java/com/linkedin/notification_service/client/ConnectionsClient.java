package com.linkedin.notification_service.client;

import com.linkedin.notification_service.dto.PersonDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@FeignClient(name="connections-service", path="/connections")
public interface ConnectionsClient {
    @GetMapping("/first-degree")
    List<PersonDto> getFirstConnections(Long userId);
}
