package com.bwt.bwtgui;

import BWT.Bytes;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.util.*;
import java.util.function.Function;

public class ChangeAlphabetOrderingDialogueController {
    @FXML
    public Label errorLabel;
    @FXML
    public ComboBox<String> presetDropdown;
    @FXML
    public TextField newOrdering;
    @FXML
    public Button cancelButton;
    @FXML
    public Button okButton;
    @FXML
    public Label transformNameLabel;
    @FXML
    public TextField currentOrdering;

    private Stage stage;
    private Function<ArrayList<Byte>, Void> callback;
    private Bytes text;
    private ArrayList<FullTransform> fullTransforms;

    public void setText(Bytes text) {
        this.text = text;
    }

    public void setFullTransforms(ArrayList<FullTransform> fullTransforms) {
        this.fullTransforms = fullTransforms;
    }

    public void setCurrentOrdering(ArrayList<Byte> ordering, ArrayList<Byte> defaultOrdering, FullTransform fullTransform) {
        ObservableList<String> defaultOrders = FXCollections.observableArrayList(
                "ASCII",
                "Reverse ASCII",
                "Lease frequent first",
                "Most frequent first",
                "Chapin Tate order",
                "Order of appearance",
                "Vowels first"
        );
        this.presetDropdown.setItems(defaultOrders);

        this.transformNameLabel.setText(fullTransform.getName());

        String _ord = Bytes.byteToRepresentableHex(ordering);
        this.currentOrdering.setText(_ord);
        this.currentOrdering.setEditable(false);
        this.newOrdering.setText(_ord);

        ArrayList<Function<Bytes, ArrayList<Byte>>> functions = new ArrayList<>(List.of(
                bs -> defaultOrdering,
                bs -> {
                    defaultOrdering.sort(Collections.reverseOrder());
                    //reversedAlphabet.remove(result.getEndMarker());
                    return defaultOrdering;
                },
                bs -> {
                    HashMap<Byte, Integer> frequency = calculateFrequency(bs);
                    ArrayList<Byte> leastFirst = new ArrayList<>(fullTransform.getOrderWithoutEndmarker());
                    leastFirst.sort(Comparator.comparing(frequency::get));
                    return leastFirst;
                },
                bs -> {
                    HashMap<Byte, Integer> frequency = calculateFrequency(bs);
                    ArrayList<Byte> mostFirst = new ArrayList<>(fullTransform.getOrderWithoutEndmarker());
                    mostFirst.sort((t0, t1) -> frequency.get(t1).compareTo(frequency.get(t0)));
                    return mostFirst;
                },
                bs -> {
                    // the chapin tate ordering moves some characters to the beginning
                    // the lookup table is original char -> new position in the alphabet
                    int[] chapinTateOrderLookupTableInts = new int[]{
                            0, 1, 2, 3, 4, 5, 6, 7, 8, 9,
                            10, 11, 12, 13, 14, 15, 16, 17, 18, 19,
                            20, 21, 22, 23, 24, 25, 26, 27, 28, 29,
                            30, 31, 32, 64, 34, 35, 36, 37, 38, 39,    /* move ! next to ? */
                            40, 41, 42, 43, 45, 44, 46, 47, 48, 49,    /* +,-.  to  +-,.  */
                            50, 51, 52, 53, 54, 55, 56, 57, 58, 59,
                            60, 61, 62, 63, 33, 65, 70, 71, 72, 66,    /*   AEIOUBCDGF   */
                            74, 73, 75, 67, 83, 84, 77, 79, 80, 68,    /*   HRLSMNPQJKTWVXYZ*/
                            81, 82, 76, 78, 85, 69, 87, 86, 88, 89,
                            90, 91, 92, 93, 94, 95, 96, 97, 102, 103,
                            104, 98, 106, 105, 107, 99, 115, 116, 109, 111,
                            112, 100, 113, 114, 108, 110, 117, 101, 119, 118,
                            120, 121, 122, 123, 124, 125, 126, 127, 128, 129,
                            130, 131, 132, 133, 134, 135, 136, 137, 138, 139,
                            140, 141, 142, 143, 144, 145, 146, 147, 148, 149,
                            150, 151, 152, 153, 154, 155, 156, 157, 158, 159,
                            160, 161, 162, 163, 164, 165, 166, 167, 168, 169,
                            170, 171, 172, 173, 174, 175, 176, 177, 178, 179,
                            180, 181, 182, 183, 184, 185, 186, 187, 188, 189,
                            190, 191, 192, 193, 194, 195, 196, 197, 198, 199,
                            200, 201, 202, 203, 204, 205, 206, 207, 208, 209,
                            210, 211, 212, 213, 214, 215, 216, 217, 218, 219,
                            220, 221, 222, 223, 224, 225, 226, 227, 228, 229,
                            230, 231, 232, 233, 234, 235, 236, 237, 238, 239,
                            240, 241, 242, 243, 244, 245, 246, 247, 248, 249,
                            250, 251, 252, 253, 254, 255
                    };
                    int[] reverseChapinTateOrderLookupTableInts = new int[chapinTateOrderLookupTableInts.length];
                    for (int i = 0; i < chapinTateOrderLookupTableInts.length; i++) {
                        reverseChapinTateOrderLookupTableInts[chapinTateOrderLookupTableInts[i]] = i;
                    }
                    ArrayList<Byte> chapinTateOrder = new ArrayList<>(fullTransform.getOrderWithoutEndmarker());
                    chapinTateOrder.sort((t0, t1) -> {
                        int index0 = Byte.toUnsignedInt(t0);
                        int index1 = Byte.toUnsignedInt(t1);
                        return Integer.compareUnsigned(reverseChapinTateOrderLookupTableInts[index0],
                                reverseChapinTateOrderLookupTableInts[index1]);
                    });
                    return chapinTateOrder;
                },
                bs -> {
                    LinkedHashSet<Byte> alphabetSet = new LinkedHashSet<>();
                    for (Byte c : bs) {
                        alphabetSet.add(c);
                    }

                    return new ArrayList<>(alphabetSet);
                },
                bs -> {
                    ArrayList<Byte> vFirst = new ArrayList<>(fullTransform.getOrderWithoutEndmarker());
                    Collections.sort(vFirst);

                    char[] vowels = new char[]{'a', 'e', 'i', 'o', 'u', 'A', 'E', 'I', 'O', 'U'};
                    int vowelIndex = 0;
                    for (char c : vowels) {
                        vFirst.remove(Byte.valueOf((byte) c));
                        vFirst.add(vowelIndex++, (byte) c);
                    }

                    ArrayList<Byte> removing = new ArrayList<>();
                    for (Byte c : vFirst) {
                        if (!ordering.contains(c)) {
                            removing.add(c);
                        }
                    }
                    vFirst.removeAll(removing);

                    return vFirst;
                }

        ));
        SingleSelectionModel<String> selectionModel = this.presetDropdown.getSelectionModel();
        selectionModel.selectedIndexProperty().addListener((observable, oldValue, newValue) -> this.newOrdering.setText(Bytes.byteToRepresentableHex(functions.get(newValue.intValue()).apply(text))));

        this.newOrdering.setOnAction(event1 -> makeTransformWithNewOrderFromUserInput(fullTransform));
        this.okButton.setOnAction(event1 -> makeTransformWithNewOrderFromUserInput(fullTransform));
    }

    private HashMap<Byte, Integer> calculateFrequency(Bytes text) {
        HashMap<Byte, Integer> frequency = new HashMap<>();
        for (Byte b : text) {
            if (!frequency.containsKey(b)) {
                frequency.put(b, 0);
            }
            frequency.put(b, frequency.get(b) + 1);
        }
        return frequency;
    }

    private void makeTransformWithNewOrderFromUserInput(FullTransform fullTransform) {
        class DuplicatedAlphabetException extends Exception {
            private final String name;

            public DuplicatedAlphabetException(String name) {
                this.name = name;
            }

            public String getName() {
                return name;
            }
        }
        class InvalidAlphabetOrderingException extends Exception {}
        ArrayList<Byte> newAlphabetOrder = new ArrayList<>();
        try {
            if (AlphabetDataFileHelper.orderingFromStringFormat(newAlphabetOrder, this.newOrdering.getText())) {
                throw new InvalidAlphabetOrderingException();
            }
            if (newAlphabetOrder.isEmpty()) {
                throw new InvalidAlphabetOrderingException();
            }
            newAlphabetOrder = addRemainingAlphabet(removeRepeatLetters(newAlphabetOrder));
            for (FullTransform fullTransform1 : fullTransforms) {
                if (newAlphabetOrder.equals(fullTransform1.getOrderWithoutEndmarker())) {
                    throw new DuplicatedAlphabetException(fullTransform1.getName());
                }
            }
            newAlphabetOrder.remove(fullTransform.getResult().getEndMarker());
        } catch (DuplicatedAlphabetException e) {
            this.errorLabel.setText("Alphabet ordering already exists\n(" + e.getName() + ")");
            return;
        } catch (Exception e) {
            this.errorLabel.setText("Invalid alphabet ordering");
            return;
        }

        if (this.callback != null) {
            this.callback.apply(newAlphabetOrder);
        }
        this.stage.close();
    }

    private ArrayList<Byte> addRemainingAlphabet(ArrayList<Byte> alphabetOrdering) {
        for (Byte b : text) {
            if (!alphabetOrdering.contains(b)) {
                alphabetOrdering.add(b);
            }
        }
        return alphabetOrdering;
    }

    private ArrayList<Byte> removeRepeatLetters(ArrayList<Byte> alphabetOrdering) {
        ArrayList<Byte> newAlphabetOrder = new ArrayList<>();
        for (Byte b : alphabetOrdering) {
            if (!newAlphabetOrder.contains(b)) {
                newAlphabetOrder.add(b);
            }
        }
        for (Byte b : alphabetOrdering) {
            if (!fullTransforms.get(0).getResult().getOrdering().contains(b)) {
                newAlphabetOrder.remove(b);
            }
        }
        return newAlphabetOrder;
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    public void onSubmit(Function<ArrayList<Byte>, Void> callback) {
        this.callback = callback;
    }

    public void onCancel() {
        this.stage.close();
    }
}
