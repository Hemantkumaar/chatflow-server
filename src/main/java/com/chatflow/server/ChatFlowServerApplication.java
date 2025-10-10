package com.chatflow.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ChatFlowServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChatFlowServerApplication.class, args);
        System.out.println("ChatFlow Server started successfully on port 8080");
        System.out.println("WebSocket endpoint: ws://localhost:8080/chat/{roomId}");
        System.out.println("Health endpoint: http://localhost:8080/health");
    }
}