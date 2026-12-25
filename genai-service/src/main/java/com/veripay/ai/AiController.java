package com.veripay.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
class AiController {
    record Question(@NotBlank @Size(max = 1000) String message, Language language) {}

    private final ChatService chat;
    private final FraudExplainer explainer;

    AiController(ChatService chat, FraudExplainer explainer) {
        this.chat = chat;
        this.explainer = explainer;
    }

    @PostMapping("/chat")
    ChatService.Reply chat(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Question question) {
        return chat.respond(question.message(), question.language(), jwt);
    }

    @GetMapping("/fraud-explain/{txId}")
    FraudExplainer.Explanation explain(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID txId,
                                       @RequestParam(defaultValue = "ENGLISH") Language language) {
        return explainer.explain(txId, jwt.getTokenValue(), language);
    }
}
