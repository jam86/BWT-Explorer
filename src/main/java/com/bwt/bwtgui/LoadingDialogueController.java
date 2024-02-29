package com.bwt.bwtgui;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ProgressBar;


public class LoadingDialogueController {
    @FXML
    public ProgressBar loadingProgressBar;

    private Task<?> task;
    private Thread taskThread;

    public void setTask(Task<?> task) {
        loadingProgressBar.progressProperty().bind(task.progressProperty());
        this.task = task;
        this.taskThread = new Thread(task);
        this.taskThread.start();
    }

    public void stopTask() {
        this.task.cancel(true);
        try {
            this.taskThread.join();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }
}
