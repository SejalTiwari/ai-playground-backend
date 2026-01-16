package com.ai.SpringAiDemo;

import org.springframework.ai.image.ImageResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class GenAiController {

    private final ChatService chatService;
    private final ImageService imageService;
    private final AiGameService aiGameService;

    public GenAiController(ChatService chatService, ImageService imageService, AiGameService aiGameService) {
        this.chatService = chatService;
        this.imageService = imageService;
        this.aiGameService = aiGameService;
    }

    // ---------------- CHAT ENDPOINTS ----------------

    @GetMapping("ask-ai")
    public String getResponse(@RequestParam String prompt) {
        return chatService.getResponse(prompt);
    }

    @GetMapping("ask-ai-options")
    public String getResponseOptions(@RequestParam String prompt) {
        return chatService.getResponseOptions(prompt);
    }

    // ---------------- IMAGE UI ENDPOINT ----------------

    @GetMapping(value = "generate-image", produces = "application/json")
    public List<String> generateImages(
            @RequestParam String prompt,
            @RequestParam(defaultValue = "1") int n,
            @RequestParam(defaultValue = "1024") int width,
            @RequestParam(defaultValue = "1024") int height
    ) {
        return imageService.generateImages(prompt, n, width, height);
    }


    // ---------------- AI GAME ENDPOINTS ----------------

    @GetMapping("game/start")
    public String startGame() {
        return aiGameService.startGame();
    }

    @GetMapping("game/next")
    public String nextRound() {
        return aiGameService.nextRound();
    }

    @GetMapping("game/ask")
    public String askQuestion(@RequestParam String question) {
        return aiGameService.askQuestion(question);
    }

    @GetMapping("game/guess")
    public String guess(@RequestParam String object) {
        return aiGameService.guess(object);
    }
}
