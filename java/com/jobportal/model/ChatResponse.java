package com.jobportal.model;

/**
 * Chat response from AI provider.
 */
public class ChatResponse {
    private String reply;
    private boolean success;
    private String errorMessage;

    public ChatResponse() {
    }

    public ChatResponse(String reply, boolean success) {
        this.reply = reply;
        this.success = success;
    }

    public ChatResponse(String reply, boolean success, String errorMessage) {
        this.reply = reply;
        this.success = success;
        this.errorMessage = errorMessage;
    }

    public static ChatResponse success(String reply) {
        return new ChatResponse(reply, true);
    }

    public static ChatResponse failure(String errorMessage) {
        return new ChatResponse(null, false, errorMessage);
    }

    public String getReply() {
        return reply;
    }

    public void setReply(String reply) {
        this.reply = reply;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
