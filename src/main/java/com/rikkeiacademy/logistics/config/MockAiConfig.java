package com.rikkeiacademy.logistics.config;

import org.mockito.Mockito;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.List;

@Configuration
public class MockAiConfig {

    @Bean
    @Primary
    public ChatModel mockChatModel() {
        ChatModel mock = Mockito.mock(ChatModel.class);
        
        Mockito.when(mock.call(Mockito.any(Prompt.class))).thenAnswer(invocation -> {
            Prompt prompt = invocation.getArgument(0);
            String input = prompt.getInstructions().get(0).getContent();
            String mockResponse;

            if (input.contains("ORD001")) {
                mockResponse = "```json\n" +
                        "{\n" +
                        "  \"orderCode\": \"ORD001\",\n" +
                        "  \"licensePlate\": \"29A-12345\",\n" +
                        "  \"incidentType\": \"Xịt lốp\",\n" +
                        "  \"urgency\": \"CRITICAL\"\n" +
                        "}\n" +
                        "```";
            } else if (input.contains("thiếu mã đơn")) {
                mockResponse = "{\n" +
                        "  \"orderCode\": null,\n" +
                        "  \"licensePlate\": \"51H-99999\",\n" +
                        "  \"incidentType\": \"Tai nạn\",\n" +
                        "  \"urgency\": \"HIGH\"\n" +
                        "}";
            } else if (input.contains("ORD003")) {
                mockResponse = "{\n" +
                        "  \"orderCode\": \"ORD003\",\n" +
                        "  \"licensePlate\": \"SH150I\",\n" +
                        "  \"incidentType\": \"Hỏng xe\",\n" +
                        "  \"urgency\": \"MEDIUM\"\n" +
                        "}";
            } else {
                mockResponse = "{}";
            }
            
            return new ChatResponse(List.of(new Generation(mockResponse)));
        });
        
        return mock;
    }
}
