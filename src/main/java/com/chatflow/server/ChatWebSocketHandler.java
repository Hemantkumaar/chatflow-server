package com.chatflow.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ConcurrentHashMap<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        sessions.put(session.getId(), session);
        System.out.println("New connection established: " + session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();

        try {
            // Parse incoming message
            ChatMessage chatMessage = objectMapper.readValue(payload, ChatMessage.class);

            // Validate message
            String validationError = validateMessage(chatMessage);

            if (validationError != null) {
                // Send error response
                ChatResponse errorResponse = new ChatResponse("error", validationError);
                String errorJson = objectMapper.writeValueAsString(errorResponse);
                System.out.println("Sending error response: " + errorJson);
                session.sendMessage(new TextMessage(errorJson));
                return;
            }

            // Create success response
            ChatResponse response = new ChatResponse(
                    "success",
                    Instant.now().toString(),
                    chatMessage
            );

            String responseJson = objectMapper.writeValueAsString(response);
            System.out.println("Sending response: " + responseJson); // DEBUG LINE
            session.sendMessage(new TextMessage(responseJson));

        } catch (Exception e) {
            // Handle JSON parsing errors
            ChatResponse errorResponse = new ChatResponse("error", "Invalid JSON format: " + e.getMessage());
            String errorJson = objectMapper.writeValueAsString(errorResponse);
            System.out.println("Sending parse error response: " + errorJson);
            session.sendMessage(new TextMessage(errorJson));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        sessions.remove(session.getId());
        System.out.println("Connection closed: " + session.getId());
    }

    private String validateMessage(ChatMessage message) {
        // Validate userId
        if (message.getUserId() == null || message.getUserId().isEmpty()) {
            return "userId is required";
        }

        try {
            int userId = Integer.parseInt(message.getUserId());
            if (userId < 1 || userId > 100000) {
                return "userId must be between 1 and 100000";
            }
        } catch (NumberFormatException e) {
            return "userId must be a valid number";
        }

        // Validate username
        if (message.getUsername() == null || message.getUsername().isEmpty()) {
            return "username is required";
        }
        if (message.getUsername().length() < 3 || message.getUsername().length() > 20) {
            return "username must be between 3 and 20 characters";
        }
        if (!message.getUsername().matches("^[a-zA-Z0-9]+$")) {
            return "username must be alphanumeric";
        }

        // Validate message
        if (message.getMessage() == null || message.getMessage().isEmpty()) {
            return "message is required";
        }
        if (message.getMessage().length() < 1 || message.getMessage().length() > 500) {
            return "message must be between 1 and 500 characters";
        }

        // Validate timestamp
        if (message.getTimestamp() == null || message.getTimestamp().isEmpty()) {
            return "timestamp is required";
        }
        try {
            Instant.parse(message.getTimestamp());
        } catch (DateTimeParseException e) {
            return "timestamp must be valid ISO-8601 format";
        }

        // Validate messageType
        if (message.getMessageType() == null || message.getMessageType().isEmpty()) {
            return "messageType is required";
        }
        if (!message.getMessageType().matches("^(TEXT|JOIN|LEAVE)$")) {
            return "messageType must be TEXT, JOIN, or LEAVE";
        }

        return null; // No errors
    }
}