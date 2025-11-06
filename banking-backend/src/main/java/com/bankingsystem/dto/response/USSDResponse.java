package com.bankingsystem.dto.response;

import lombok.Data;

@Data
public class USSDResponse {

    private String response;
    private String sessionId;
    private boolean shouldClose;
    private String menuLevel;
    private String userInput;
    private String phoneNumber;

    public USSDResponse(String response, String sessionId, boolean shouldClose) {
        this.response = response;
        this.sessionId = sessionId;
        this.shouldClose = shouldClose;
    }

    public USSDResponse(String response, String sessionId, boolean shouldClose, String menuLevel) {
        this.response = response;
        this.sessionId = sessionId;
        this.shouldClose = shouldClose;
        this.menuLevel = menuLevel;
    }

    // Helper methods for common responses
    public static USSDResponse endSession(String response, String sessionId) {
        return new USSDResponse(response, sessionId, true);
    }

    public static USSDResponse continueSession(String response, String sessionId) {
        return new USSDResponse(response, sessionId, false);
    }

    public static USSDResponse continueSession(String response, String sessionId, String menuLevel) {
        return new USSDResponse(response, sessionId, false, menuLevel);
    }
}