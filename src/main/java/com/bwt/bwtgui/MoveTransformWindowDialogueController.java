package com.bwt.bwtgui;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.util.function.Function;


public class MoveTransformWindowDialogueController {
    @FXML
    TextField windowSizeTextbox;
    @FXML
    Label errorLabel;
    @FXML
    Label info;
    private Stage stage;
    private Function<Integer, Void> callback;
    private Function<Integer, Validation> validator;

    public static class Validation {
        boolean isValid;
        String error;

        public Validation(boolean isValid, String error) {
            this.isValid = isValid;
            this.error = error;
        }
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }
    public void setInfoText(String info) {
        this.info.setText(info);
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
        class ValidationException extends Exception {
            final String error;
            public ValidationException(String error) {
                this.error = error;
            }
        }

        int value;
        try {
            value = Integer.parseInt(this.windowSizeTextbox.getText());
            if (this.validator != null) {
                Validation validation = this.validator.apply(value);
                if (!validation.isValid) {
                    throw new ValidationException(validation.error);
                }
            } else {
                if (value <= 1) {
                    throw new InvalidRangeException();
                }
            }
        } catch (NumberFormatException | InvalidRangeException e) {
            this.errorLabel.setText("Invalid integer");
            return;
        } catch (ValidationException e) {
            this.errorLabel.setText(e.error);
            return;
        }

        this.stage.close();
        this.callback.apply(value);
    }

    protected void setValidator(Function<Integer, Validation> validator) {
        this.validator = validator;
    }
}
