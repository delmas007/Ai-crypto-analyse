package com.example.mcp.web;

import com.example.mcp.service.CryptoBot;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.telegram.telegrambots.meta.api.objects.Update;

@RestController
@RequestMapping("/telegram")
@RequiredArgsConstructor
public class TelegramController {

    private final CryptoBot cryptoBot;

    @PostMapping("/webhook")
    public ResponseEntity<String> onUpdateReceived(@RequestBody String updateJson) throws JsonProcessingException {
        System.out.println("Message reçu : " + updateJson);
        ObjectMapper mapper = new ObjectMapper();
        Update update = mapper.readValue(updateJson, Update.class);
        cryptoBot.onUpdateReceived(update);
        return ResponseEntity.ok("Message traité");
    }
}

