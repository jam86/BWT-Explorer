package com.bwt.bwtgui;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.util.function.Function;

public class ChangeGridSizeDialogueController {
    @FXML
    TextField windowSizeTextbox;
    @FXML
    Label errorLabel;
    private Stage stage;
    private Function<Integer, Void> callback;

    public void setStage(Stage stage) {
        this.stage = stage;
    }
    public void onSubmit(Function<Integer, Void> callback) {
        this.callback = callback;
    }
    public void setSize(int maxGridSize) {
        this.windowSizeTextbox.setText(String.valueOf(maxGridSize));
    }

    public void onCancel(ActionEvent actionEvent) {
        this.stage.close();
    }

    public void onOk(ActionEvent actionEvent) {
        class InvalidRangeException extends Exception {}

        int value;
        try {
            value = Integer.parseInt(this.windowSizeTextbox.getText());
            if (value <= 1) {
                throw new InvalidRangeException();
            }
        } catch (NumberFormatException | InvalidRangeException e) {
            this.errorLabel.setText("Invalid integer");
            return;
        }

        this.stage.close();
        this.callback.apply(value);
    }
}
