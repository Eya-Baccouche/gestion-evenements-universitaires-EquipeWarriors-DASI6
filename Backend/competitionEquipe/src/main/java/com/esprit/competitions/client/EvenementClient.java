package com.esprit.competitions.client;

import com.esprit.competitions.dto.EvenementDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "evenements", url = "http://localhost:8081")
public interface EvenementClient {

    @GetMapping("/evenements/events")
    List<EvenementDTO> findAll();

    @GetMapping("/evenements/events/{id}")
    EvenementDTO findById(@PathVariable("id") Long id);
}