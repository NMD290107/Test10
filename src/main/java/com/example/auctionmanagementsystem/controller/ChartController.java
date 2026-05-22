package com.example.auctionmanagementsystem.controller;

import com.example.auctionmanagementsystem.dao.AdminDAO;
import java.time.Year;
import java.util.List;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

/** Controller for the revenue analytics popup ({@code chart.fxml}). */
public class ChartController {

    private static final String[] MONTH_LABELS = {
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    @FXML private LineChart<String, Number> revenueChart;
    @FXML private Label totalRevenueLabel;
    @FXML private Label monthRevenueLabel;
    @FXML private Label totalBidsLabel;
    @FXML private Label activeUsersLabel;
    @FXML private ImageView closeButton;

    @FXML
    public void initialize() {
        if (closeButton != null) {
            closeButton.setOnMouseClicked(this::handleClose);
        }
        loadData();
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    private void loadData() {
        int currentYear = Year.now().getValue();

        Task<double[]> statsTask = new Task<>() {
            @Override
            protected double[] call() {
                return new double[]{
                        AdminDAO.getTotalRevenue(),
                        AdminDAO.getMonthRevenue(),
                        AdminDAO.getTotalBids(),
                        AdminDAO.getTotalUsers()
                };
            }
        };
        statsTask.setOnSucceeded(e -> Platform.runLater(() -> {
            double[] data = statsTask.getValue();
            if (totalRevenueLabel != null) totalRevenueLabel.setText(String.format("%,.0f USD", data[0]));
            if (monthRevenueLabel != null) monthRevenueLabel.setText(String.format("%,.0f USD", data[1]));
            if (totalBidsLabel    != null) totalBidsLabel.setText(String.valueOf((int) data[2]));
            if (activeUsersLabel  != null) activeUsersLabel.setText(String.valueOf((int) data[3]));
        }));
        new Thread(statsTask).start();

        Task<List<double[]>> chartTask = new Task<>() {
            @Override
            protected List<double[]> call() {
                return AdminDAO.getMonthlyRevenue(currentYear);
            }
        };
        chartTask.setOnSucceeded(e -> Platform.runLater(() -> {
            double[] revenues = new double[12];
            for (double[] row : chartTask.getValue()) {
                int month = (int) row[0] - 1;
                if (month >= 0 && month < 12) {
                    revenues[month] = row[1];
                }
            }
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Revenue " + currentYear);
            for (int i = 0; i < 12; i++) {
                series.getData().add(new XYChart.Data<>(MONTH_LABELS[i], revenues[i]));
            }
            if (revenueChart != null) {
                revenueChart.getData().clear();
                revenueChart.getData().add(series);
                revenueChart.setCreateSymbols(true);
                revenueChart.setAnimated(true);
            }
        }));
        new Thread(chartTask).start();
    }

    @FXML
    private void handleClose(MouseEvent event) {
        if (closeButton != null && closeButton.getScene() != null) {
            ((Stage) closeButton.getScene().getWindow()).close();
        }
    }
}