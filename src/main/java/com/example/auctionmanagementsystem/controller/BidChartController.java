    package com.example.auctionmanagementsystem.controller;

    import com.example.auctionmanagementsystem.dao.BidDAO;
    import com.example.auctionmanagementsystem.observer.AuctionNotifier;
    import com.example.auctionmanagementsystem.observer.Observer;
    import java.util.List;
    import javafx.application.Platform;
    import javafx.fxml.FXML;
    import javafx.scene.chart.LineChart;
    import javafx.scene.chart.NumberAxis;
    import javafx.scene.chart.XYChart;
    import javafx.concurrent.Task;

    /**
     * Controller for the real-time bid history line chart.
     *
     * <p>Displays the highest bid price over time. Updates automatically
     * whenever a new bid is placed via the {@link AuctionNotifier} Observer.
     */
    public class BidChartController implements Observer {

        @FXML private LineChart<Number, Number> bidChart;
        @FXML private NumberAxis                xAxis;
        @FXML private NumberAxis                yAxis;

        private int                              currentAuctionId;
        private XYChart.Series<Number, Number>   series;

        // ---------------------------------------------------------------------------
        // Lifecycle
        // ---------------------------------------------------------------------------

        @FXML
        public void initialize() {
            series = new XYChart.Series<>();
            series.setName("Bid Price");

            if (xAxis != null) {
                xAxis.setLabel("Bid #");
                xAxis.setTickUnit(1);
                xAxis.setMinorTickVisible(false);
            }
            if (yAxis != null) {
                yAxis.setLabel("Price (USD)");
                yAxis.setForceZeroInRange(false);
            }
            if (bidChart != null) {
                bidChart.setAnimated(false); // disable animation for realtime
                bidChart.setCreateSymbols(true);
                bidChart.getData().add(series);
                bidChart.setStyle("-fx-background-color: transparent;");
            }
        }

        // ---------------------------------------------------------------------------
        // Load
        // ---------------------------------------------------------------------------

        /**
         * Loads bid history for the given auction and subscribes to realtime updates.
         *
         * @param auctionId the auction to display
         */
        public void loadChart(int auctionId) {
            this.currentAuctionId = auctionId;

            Task<List<String[]>> task = new Task<>() {
                @Override
                protected List<String[]> call() {
                    return BidDAO.getBidHistory(auctionId);
                }
            };

            task.setOnSucceeded(e -> Platform.runLater(() -> {
                series.getData().clear();
                List<String[]> history = task.getValue();
                for (int i = 0; i < history.size(); i++) {
                    try {
                        double price = Double.parseDouble(
                                history.get(i)[1].replace(",", "").replace(" USD", "").trim());
                        series.getData().add(new XYChart.Data<>(i + 1, price));
                    } catch (NumberFormatException ex) {
                        System.err.println("[BidChart] Cannot parse price: " + history.get(i)[1]);
                    }
                }
            }));

            new Thread(task).start();
            AuctionNotifier.getInstance().registerObserver(this);
        }

        // ---------------------------------------------------------------------------
        // Observer — add new data point on each NEW_BID
        // ---------------------------------------------------------------------------

        @Override
        public void update(String message) {
            if (message == null) return;
            String[] parts = message.split("\\|");
            if (parts.length < 3 || !"NEW_BID".equals(parts[0])) return;

            try {
                int    targetId = Integer.parseInt(parts[1]);
                double newPrice = Double.parseDouble(parts[2]);
                if (targetId != currentAuctionId) return;

                Platform.runLater(() -> {
                    int nextX = series.getData().size() + 1;
                    series.getData().add(new XYChart.Data<>(nextX, newPrice));
                });
            } catch (NumberFormatException e) {
                System.err.println("[BidChart] Realtime update failed: " + e.getMessage());
            }
        }

        // ---------------------------------------------------------------------------
        // Cleanup
        // ---------------------------------------------------------------------------

        /** Unregisters this controller from the observer when the popup closes. */
        public void cleanup() {
            AuctionNotifier.getInstance().removeObserver(this);
        }
    }