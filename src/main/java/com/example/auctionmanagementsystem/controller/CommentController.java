package com.example.auctionmanagementsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Controller for a single comment card ({@code comment.fxml}).
 *
 * <p>Instances are created dynamically by
 * {@code AuctionDetailController#loadComments()} via {@link javafx.fxml.FXMLLoader}.
 * Call {@link #setComment} after loading to populate the card.
 */
public class CommentController {

    @FXML private Label name;
    @FXML private Label message;
    @FXML private Label time;

    /**
     * Populates the comment card with the given data.
     *
     * @param username the commenter's display name
     * @param text     the comment body
     * @param timeAgo  a human-readable relative timestamp (e.g. {@code "2h ago"})
     */
    public void setComment(String username, String text, String timeAgo) {
        name.setText(username);
        message.setText(text);
        time.setText(timeAgo);
    }
}