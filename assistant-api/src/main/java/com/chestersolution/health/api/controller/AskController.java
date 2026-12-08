package com.chestersolution.health.api.controller;

import com.chestersolution.health.api.model.AskRequest;
import com.chestersolution.health.api.model.AssistantAnswer;
import com.chestersolution.health.api.service.AssistantService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AskController {

    private final AssistantService assistantService;

    public AskController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping("/ask")
    public AssistantAnswer ask(@RequestBody AskRequest request) {
        return assistantService.ask(request.question());
    }
}
