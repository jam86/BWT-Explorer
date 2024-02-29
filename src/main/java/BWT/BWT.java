package BWT;

import java.io.EOFException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.*;

import org.json.JSONObject;

public class BWT {
    public enum TransformOptions {
        NonReversable,
        Naive,
        StoreUntransformed
    }

    public static class PartialSuffixArray {
        private final LinkedHashMap<Integer, Integer> data;
        private int storageDistance;
        private _TallyMatrixWrapper tallyMatrix;
        private Result result;

        private PartialSuffixArray(LinkedHashMap<Integer, Integer> data) {
            this.data = data;
            this.storageDistance = data.size() / 50;
            if (this.storageDistance <= 0) {
                this.storageDistance = 1;
            }
        }

        public PartialSuffixArray(int[] SA, int n, Bytes text, byte[] input, Byte endMarker) {
            // the map must remain 75% full to avoid increasing the size and moving items
            this.data = new LinkedHashMap<>((int)((n + 1) * 1.4));
            this.storageDistance = n / 50;
            if (this.storageDistance <= 0) {
                this.storageDistance = 1;
            }

            for (int i = 0; i < n; i++) {
                int pos = SA[i] - 1;
                if (pos < 0) {
                    pos = n + pos;
                }
                if (pos == n - 1) {
                    input[i] = endMarker;
                } else {
                    input[i] = text.get(pos);
                }

                int suffixLength = n - 1 - SA[i];
                if (suffixLength % this.storageDistance == 0) {
                    this.put(i, SA[i]);
                }
            }
        }

        public PartialSuffixArray(ArrayList<Integer> rotations) {
            int n = rotations.size();

            this.data = new LinkedHashMap<>((int)((n + 1) * 1.4));
            this.storageDistance = n / 50;
            if (this.storageDistance <= 0) {
                this.storageDistance = 1;
            }

            for (int i = 0; i < n; i++) {
                int suffixLength = n - rotations.get(i) - 1;
                if (suffixLength % this.storageDistance == 0) {
                    this.put(i, rotations.get(i));
                }
            }
        }

        public String toJSON() {
            JSONObject jsonObject = new JSONObject();
            JSONObject dataObject = new JSONObject();
            for (Map.Entry<Integer, Integer> entry : this.data.entrySet()) {
                dataObject.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            jsonObject.put("data", dataObject);
            return jsonObject.toString();
        }

        public static PartialSuffixArray fromJSON(String jsonString) {
            JSONObject jsonObject = new JSONObject(jsonString);
            JSONObject dataObject = jsonObject.getJSONObject("data");
            LinkedHashMap<Integer, Integer> data = new LinkedHashMap<>((int)((dataObject.length() + 1) * 1.4));
            for (Iterator<String> it = dataObject.keys(); it.hasNext(); ) {
                String key = it.next();
                data.put(Integer.valueOf(key), dataObject.getInt(key));
            }
            return new PartialSuffixArray(data);
        }

        public void setOwningResultObject(Result result) {
            this.result = result;
            this.tallyMatrix = this.result.getTallyMatrix();
        }

        private void put(Integer index, Integer value) {
            this.data.put(index, value);
        }

        private int getNextTransformLFMapping(HashMap<Byte, Integer> fColCounts, int fIndex) {
            Bytes transformed = this.result.getTransformedText();
            Byte lastColChar = transformed.get(fIndex);
            Integer lastColRank = this.tallyMatrix.getRank(lastColChar, fIndex, transformed);
            if (lastColRank == null) {
                throw new CharacterNotInAlphabetException("Character " + lastColChar + " not found in alphabet");
            }
            _RankRangeColL lastColRange = new _RankRangeColL(lastColRank, lastColRank);
            _RowIndexPairF firstColRange = new _RowIndexPairF(fColCounts, this.result.getOrdering(),
                    lastColChar, lastColRange, this.result.getEndMarker());
            return firstColRange.begin;
        }

        public Integer get(Integer index) {
            if (this.data.containsKey(index)) {
                return this.data.get(index);
            } else {
                HashMap<Byte, Integer> fColCounts = this.tallyMatrix.last();
                int currentIndex = index;
                int numLookups = 0;
                while (true) {
                    currentIndex = getNextTransformLFMapping(fColCounts, currentIndex);
                    numLookups += 1;
                    if (this.data.containsKey(currentIndex)) {
                        /* if we have a numLookups > the length of the text, then we have fully wrapped around
                           and are no longer looking at characters preceding the one we want. Instead of adding
                           the number of lookups we did, we need to subtract the number we have moved after the
                           end marker */
                        return (this.data.get(currentIndex) + numLookups) % this.size();
                    }
                }
            }
        }

        public int size() {
            return this.result.getTransformedText().length();
        }
    }

    public static class Result {
        private final WrappedString transformedText;
        private final Byte endMarker;
        private final _OrderingWrapper ordering;
        private final PartialSuffixArray partialSuffixArray;
        private WrappedString untransformed = null;
        private final _TallyMatrixWrapper tallyMatrix;
        private final Integer inputTextRowIndex;

        public Result(Bytes transformedText, Byte endMarker, _OrderingWrapper ordering,
                      PartialSuffixArray partialSuffixArray, Integer inputTextRowIndex) {
            this.transformedText = new WrappedString(transformedText);
            this.endMarker = endMarker;
            this.ordering = ordering;
            this.partialSuffixArray = partialSuffixArray;
            this.tallyMatrix = new _TallyMatrixWrapper(30, this);
            this.partialSuffixArray.setOwningResultObject(this);
            this.inputTextRowIndex = inputTextRowIndex;
        }

        public PartialSuffixArray getPartialSuffixArray() {
            return this.partialSuffixArray;
        }

        public String toJSON() {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("transformed", new String(this.transformedText.getOriginalText().toArray(), StandardCharsets.UTF_8));
            jsonObject.put("end", this.endMarker);
            jsonObject.put("SA", partialSuffixArray.toJSON());
            jsonObject.put("index", this.inputTextRowIndex);
            return jsonObject.toString();
        }

        public static Result fromJSON(String data, ArrayList<Byte> ordering) {
            JSONObject jsonObject = new JSONObject(data);
            Bytes transformed = new Bytes(jsonObject.getString("transformed").getBytes(StandardCharsets.UTF_8));
            Byte endMarker = (byte) jsonObject.getInt("end");
            PartialSuffixArray partialSuffixArray = PartialSuffixArray.fromJSON(jsonObject.getString("SA"));
            _OrderingWrapper orderingWrapper = new _OrderingWrapper(ordering);
            orderingWrapper.addFirst(endMarker);
            int index = jsonObject.getInt("index");
            return new Result(transformed, endMarker, orderingWrapper, partialSuffixArray, index);
        }

        public Bytes getTransformedText() {
            return transformedText.getOriginalText();
        }

        public WrappedString getTransformedWrappedString() {
            return transformedText;
        }

        @SuppressWarnings("unused")
        public Byte getEndMarker() {
            return endMarker;
        }

        public int length() {
            return transformedText.length();
        }

        public _OrderingWrapper getOrdering() {
            return this.ordering;
        }

        public void setUntransformedText(WrappedString untransformed) {
            this.untransformed = untransformed;
        }

        /**
         * Return the row of the output matrix for the given row index
         * @param rowIndex The output row of the matrix
         * @return A Bytes object of the specified row in the output matrix
         */
        @Deprecated
        public Bytes getTransformRow(int rowIndex) {
            if (rowIndex >= this.partialSuffixArray.size() || rowIndex < 0) {
                throw new IndexOutOfBoundsException();
            }

            if (this.untransformed == null) {
                throw new IllegalStateException("No untransformed set");
            }

            //int indexKey = this.partialSuffixArray.getRowIndex(rowIndex);
            Integer suffixIndex = this.partialSuffixArray.get(rowIndex);
            this.untransformed.setOffset(suffixIndex);
            return this.untransformed.getRotatedText();
        }

        public Integer getTransformRowIndex(int rowIndex) {
            if (rowIndex >= this.partialSuffixArray.size() || rowIndex < 0) {
                throw new IndexOutOfBoundsException();
            }

            //int indexKey = this.partialSuffixArray.getRowIndex(rowIndex);
            return this.partialSuffixArray.get(rowIndex);
        }

        /**
         * Return the row of the output matrix for the given row index
         * @param rowIndex The output row of the matrix
         * @param is The RandomAccessFile input
         * @return A Bytes object of the specified row in the output matrix
         * @throws IOException If file access raises exceptions or EOFException if the end of the file is reached
         */
        public Bytes getTransformRow(int rowIndex, RandomAccessFile is) throws IOException {
            if (rowIndex >= this.partialSuffixArray.size() || rowIndex < 0) {
                throw new IndexOutOfBoundsException();
            }
            is.seek(0);

            //int indexKey = this.partialSuffixArray.getRowIndex(rowIndex);
            Integer suffixIndex = this.partialSuffixArray.get(rowIndex);

            Bytes row = new Bytes(this.length());
            // read the file in parts so we don't need to allocate as much memory
            final int maxReadLen = 4096;
            byte[] bytes = new byte[maxReadLen];
            is.seek(suffixIndex);
            int remaining = this.length() - suffixIndex;
            int readSize;
            while (remaining > 0) {
                readSize = is.read(bytes, suffixIndex, maxReadLen);
                if (readSize < 0) {
                    throw new EOFException();
                }
                row.append(bytes, readSize);
                remaining -= readSize;
            }

            remaining = suffixIndex;
            while (remaining > 0) {
                readSize = is.read(bytes, suffixIndex, maxReadLen);
                if (readSize < 0) {
                    throw new EOFException();
                }
                row.append(bytes, readSize);
                remaining -= readSize;
            }
            row.append(this.endMarker);

            return row;
        }

        public _TallyMatrixWrapper getTallyMatrix() {
            return this.tallyMatrix;
        }

        @Deprecated
        public Bytes getColF() {
            ArrayList<Integer> rotationsColF = new ArrayList<>();
            for (int i = 0; i < this.length(); i++) {
                rotationsColF.add(i);
            }

            WrappedString transformedWrapped = this.getTransformedWrappedString();
            rotationsColF.sort(new BWTStringComparator(transformedWrapped, this.getOrdering()));

            /// TODO: optimise this away
            Bytes colFCopyBuilder = new Bytes(this.length());
            transformedWrapped.setOffset(0);
            for (int i = 0; i < this.length(); i++) {
                colFCopyBuilder.append(transformedWrapped.charAt(rotationsColF.get(i)));
            }

            /// TODO: replace this with a tally of the chars in the string instead?
            return colFCopyBuilder;
        }

        public Integer getInputTextRowIndex() {
            return this.inputTextRowIndex;
        }
    }

    private static class BWTStringComparator implements Comparator<Integer> {
        private final WrappedString text;
        private final int length;
        private final _OrderingWrapper ordering;

        public BWTStringComparator(WrappedString text, _OrderingWrapper ordering) {
            super();

            this.text = text;
            this.length = text.length();
            this.ordering = ordering;
        }

        @Override
        public int compare(Integer t0, Integer t1) {
            for (int i = 0; i < length; i++) {
                text.setOffset(t0);
                //Integer pos0 = ordering.indexOf(text.charAt(i));
                Byte c0 = text.charAt(i);
                text.setOffset(t1);
                //Integer pos1 = ordering.indexOf(text.charAt(i));
                Byte c1 = text.charAt(i);

                //int compare = pos0.compareTo(pos1);
                int compare = ordering.compare(c0, c1);
                if (compare != 0) {
                    return compare;
                }
            }

            return 0;
        }
    }

    public static int indexOf(Bytes text, Byte ch, int fromIndex) {
        int index = -1;
        for (int i = fromIndex; i < text.length(); i++) {
            if (text.get(i).equals(ch)) {
                index = i;
                break;
            }
        }

        return index;
    }

    @SuppressWarnings("unused")
    public static Result transform(Bytes text) {
        ArrayList<Byte> ordering = new ArrayList<>();
        for(Byte c : text) {
            if (!ordering.contains(c)) {
                ordering.add(c);
            }
        }
        Collections.sort(ordering);

        return transform(text, ordering);
    }

    public static class _OrderingWrapper implements Iterable<Byte> {
        private ArrayList<Byte> orderingList;
        private HashMap<Byte, Integer> orderingListOrderLookup;

        public _OrderingWrapper(ArrayList<Byte> ordering) {
            orderingList = new ArrayList<>(ordering);
        }

        public void addFirst(Byte first) {
            ArrayList<Byte> temp = new ArrayList<>();
            temp.add(first);
            temp.addAll(orderingList);
            orderingList = temp;

        }

        public int compare(Byte c0, Byte c1) {
            if (c0.equals(c1)) {
                return 0;
            }

            if (orderingListOrderLookup == null) {
                orderingListOrderLookup = new HashMap<>();
                for (int i = 0; i < orderingList.size(); i++) {
                    orderingListOrderLookup.put(orderingList.get(i), i);
                }
            }
            Integer pos0 = orderingListOrderLookup.get(c0);
            Integer pos1 = orderingListOrderLookup.get(c1);
            return pos0.compareTo(pos1);

        }

        @Override
        public Iterator<Byte> iterator() {
            return orderingList.iterator();
        }

        public boolean contains(Byte c) {
            return orderingList.contains(c);
        }

        /**
         * Return the ordering list or null if the ordering initially used for the transform was not total
         * @return The total ordering or null
         */
        public ArrayList<Byte> getTotalOrdering() {
            if (orderingList == null) {
                return null;
            }
            return new ArrayList<>(orderingList);
        }
    }

    public static Result transform(Bytes text, ArrayList<Byte> ordering) {
        return transform(text, ordering, EnumSet.noneOf(TransformOptions.class));
    }

    public static class TooManyAlphabetCharactersException extends IllegalArgumentException {}

    public static Result transform(Bytes text, ArrayList<Byte> ordering, EnumSet<TransformOptions> options) {
        char endMarker = '$';
        // if the ordering has space before $, and ascii alphabet ordering is used, then there will be problems!

        _OrderingWrapper wrappedOrdering = new _OrderingWrapper(new ArrayList<>(ordering));
        boolean hasPreviouslyChecked255 = false;
        while(wrappedOrdering.contains((byte) endMarker)) {
            if (endMarker == 255) {
                if (hasPreviouslyChecked255) {
                    throw new TooManyAlphabetCharactersException();
                } else {
                    endMarker = 0;
                    hasPreviouslyChecked255 = true;
                }
            }
            endMarker += 1;
        }
        wrappedOrdering.addFirst((byte) endMarker);

        return _transform(text, wrappedOrdering, (byte) endMarker, options);
    }

    private static Result _transform(Bytes text, _OrderingWrapper ordering, Byte endMarker, EnumSet<TransformOptions> options) {
        if (options.contains(TransformOptions.Naive)) {
            return _transformNaive(text, ordering, endMarker, options);
        }
        return _transformSais(text, ordering, endMarker, options);
    }

    private static Result _transformSais(Bytes text, _OrderingWrapper ordering, Byte endMarker, EnumSet<TransformOptions> options) {
        byte[] input = new byte[text.length() + 1];
        text.copyToArray(input, 0);
        input[input.length - 1] = endMarker;
        Bytes copiedBytes = null;
        if (options.contains(TransformOptions.StoreUntransformed)) {
            copiedBytes = new Bytes();
            copiedBytes.append(input);
        }

        HashMap<Byte, Byte> mapping = new HashMap<>();
        char c = 0;
        for (Byte b : ordering.getTotalOrdering()) {
            mapping.put(b, (byte) c);
            c++;
        }
        for (int i = 0; i < input.length; i++) {
            Byte b = input[i];
            input[i] = mapping.get(b);
        }

        int n = input.length;
        int[] SA = new int[n];

        Sais.suffixsort(input, SA, n);

        PartialSuffixArray partialSuffixArray = null;
        if (!options.contains(TransformOptions.NonReversable)) {
            // input is modified in the constructor
            partialSuffixArray = new PartialSuffixArray(SA, n, text, input, endMarker);
        } else {
            // if we do not store the SA, we must change the input array back here since it is done in the partial suffix constructor
            for (int i = 0; i < n; i++) {
                int pos = SA[i] - 1;
                if (pos < 0) {
                    pos = n + pos;
                }
                if (pos == n - 1) {
                    input[i] = endMarker;
                } else {
                    input[i] = text.get(pos);
                }
            }
        }

        Integer originalIndex = null;
        for (int i = 0; i < SA.length; i++) {
            if (SA[i] == 0) {
                originalIndex = i;
            }
        }
        Result result = new Result(new Bytes(input), endMarker, ordering, partialSuffixArray, originalIndex);
        if (options.contains(TransformOptions.StoreUntransformed)) {
            assert copiedBytes != null;
            result.setUntransformedText(new WrappedString(copiedBytes));
        }
        return result;
    }

    private static Result _transformNaive(Bytes text, _OrderingWrapper ordering, Byte endMarker, EnumSet<TransformOptions> options) {
        text = new Bytes(text);
        text.append(endMarker);

        WrappedString wrappedText = new WrappedString(text);

        int length = text.length();
        ArrayList<Integer> rotations = new ArrayList<>();

        for (int i = 0; i < length; i++) {
            rotations.add(i);
        }

        rotations.sort(new BWTStringComparator(wrappedText, ordering));

        byte[] colL = new byte[length];
        for (int i = 0; i < length; i++) {
            wrappedText.setOffset(rotations.get(i));
            colL[i] = wrappedText.charAt(wrappedText.getLength() - 1);
        }
        wrappedText.setOffset(0);

        PartialSuffixArray partialSuffixArray = null;
        if (!options.contains(TransformOptions.NonReversable)) {
            partialSuffixArray = new PartialSuffixArray(rotations);
        }

        Integer originalIndex = null;
        for (int i = 0; i < rotations.size(); i++) {
            if (rotations.get(i) == 0) {
                originalIndex = i;
            }
        }

        assert partialSuffixArray != null;
        Result result = new Result(new Bytes(colL), endMarker, ordering, partialSuffixArray, originalIndex);
        if (options.contains(TransformOptions.StoreUntransformed)) {
            result.setUntransformedText(wrappedText);
        }
        return result;
    }

    /// TODO: optimise, use https://www.youtube.com/watch?v=kvVGj5V65io as described by langmead. Constant time lookup of ranks
    public static Bytes reverse(Result transformed) {
        int length = transformed.length();
        Bytes colFCopy = transformed.getColF();

        Bytes outputString = new Bytes(length);
        Byte searchChar = transformed.endMarker;
        int searchOccurrence = 0;
        for (int i = 0; i < length - 1; i++) {
            int indexF = findIthOccurrence(searchChar, searchOccurrence, colFCopy);
            Byte charL = transformed.transformedText.charAt(indexF);
            outputString.append(charL);
            searchChar = charL;
            searchOccurrence = countOccurrences(transformed.getTransformedText(), searchChar, indexF);
        }

        outputString.reverse();
        return outputString;
    }

    public static Bytes reverse(WrappedString transformedText, Byte endMarker) {
        int length = transformedText.length();
        List<Byte> colF = Arrays.asList(new Bytes(transformedText.getOriginalText()).toObjectArray());
        Collections.sort(colF);
        Bytes colFCopy = new Bytes(colF.toArray(new Byte[length]));

        Bytes outputString = new Bytes(length);
        Byte searchChar = endMarker;
        int searchOccurrence = 0;
        for (int i = 0; i < length - 1; i++) {
            int indexF = findIthOccurrence(searchChar, searchOccurrence, colFCopy);
            Byte charL = transformedText.charAt(indexF);
            outputString.append(charL);
            searchChar = charL;
            searchOccurrence = countOccurrences(transformedText.getOriginalText(), searchChar, indexF);
        }

        outputString.reverse();
        return outputString;
    }

    private static int countOccurrences(Bytes text, Byte ch, final int maxLen) {
        int count = 0;
        int index = -1;

        while (index != maxLen) {
            index = indexOf(text, ch, index + 1);
            if (index == -1) {
                break;
            }
            count += 1;
        }

        return count;
    }

    private static int findIthOccurrence(int ch, int occurrence, Bytes str) {
        int index;
        int i = 0;
        int from = 0;
        do {
            index = str.indexOf(ch, from);
            if (index == -1) {
                return -1;
            }
            i++;
            from = index + 1;
        } while (i < occurrence);

        return index;
    }

    public static class _RowIndexPairF implements Cloneable {
        protected int begin;
        protected int end;

        public _RowIndexPairF(HashMap<Byte, Integer> totalTally, _OrderingWrapper alphabet,
                              Byte c, _RankRangeColL rankRange, Byte endMarker) {
            int cumulative = 0;
            boolean found = false;
            for(Byte _c : alphabet) {
                if (Objects.equals(_c, endMarker)) {
                    if (c.equals(endMarker)) {
                        found = true;
                        break;
                    }
                    // we still need to count the row
                    cumulative += 1;
                    continue;
                }
                if (Objects.equals(_c, c)) {
                    found = true;
                    break;
                } else {
                    cumulative += totalTally.get(_c);
                }
            }
            if (!found) {
                throw new CharacterNotInAlphabetException("Character " + c + " not found in alphabet");
            }

            this.begin = cumulative + (rankRange == null? 0 : Math.max(0, rankRange.begin));
            int tally;
            if (c.equals(endMarker)) {
                tally = 1;
            } else {
                tally = totalTally.get(c);
            }
            this.end = this.begin + tally - 1 - (tally - 1 - (rankRange == null? tally - 1 : rankRange.end)) -
                    (rankRange == null? 0 : rankRange.begin);
        }

        @Override
        public BWT._RowIndexPairF clone() {
            BWT._RowIndexPairF clone = null;
            try {
                clone = (BWT._RowIndexPairF) super.clone();
            } catch (CloneNotSupportedException e) {
                e.printStackTrace();
            }

            assert clone != null;
            clone.begin = this.begin;
            clone.end = this.end;

            return clone;
        }
    }

    public static class _RankRangeColL {
        protected int begin;
        protected int end;

        public _RankRangeColL(int begin, int end) {
            this.begin = begin;
            this.end = end;
        }
    }

    public static class _TallyMatrixWrapper {
        private final HashMap<Integer, HashMap<Byte, Integer>> tallyMatrix;
        private final int checkpointDistance;
        private int maxTallyIndex = 0;
        private final Byte endMarker;

        public _TallyMatrixWrapper(int checkpointDistance, Result transformed) {
            this.checkpointDistance = checkpointDistance;
            this.tallyMatrix = new HashMap<>((int) (checkpointDistance * 1.4));
            this.endMarker = transformed.endMarker;

            int length = transformed.length();
            HashMap<Byte, Integer> currentTally = new HashMap<>();
            for (Byte c : transformed.getOrdering()) {
                if (Objects.equals(c, transformed.endMarker)) {
                    continue;
                }
                currentTally.put(c, 0);
            }

            for (int i = 0; i < length; i++) {
                Byte c = transformed.transformedText.charAt(i);
                if (!Objects.equals(c, transformed.endMarker)) {
                    currentTally.put(c, currentTally.get(c) + 1);
                }

                if (i % checkpointDistance == 0) {
                    this.put(i, new HashMap<>(currentTally));
                }
            }
            this.put(length - 1, new HashMap<>(currentTally)); // also store the very last row
        }

        private void put(int i, HashMap<Byte, Integer> clone) {
            tallyMatrix.put(i, clone);
            if (i > maxTallyIndex) {
                maxTallyIndex = i;
            }
        }

        @SuppressWarnings("unused")
        public int size() {
            return tallyMatrix.size();
        }

        @SuppressWarnings("unused")
        public HashMap<Byte, Integer> get(int i) {
            return tallyMatrix.get(i);
        }

        private int closestCheckpoint(int index) {
            // we checkpoint at 0, the last row, and every checkpointDistance number of rows
            int modDistance = index % this.checkpointDistance;
            if (modDistance == 0 || index == this.maxTallyIndex) {
                // don't need to check index == 0 because 0 % distance = 0
                return index;
            }

            int newIndex;
            if (modDistance <= this.checkpointDistance / 2) {
                // closer to the previous checkpoint
                newIndex = index - modDistance;
            } else {
                newIndex = index - modDistance + this.checkpointDistance;
            }

            if (newIndex < 0) {
                newIndex = 0;
            } else if (newIndex > this.maxTallyIndex) {
                newIndex = this.maxTallyIndex;
            }

            return newIndex;
        }

        private Integer getRank(Byte c, int index, Bytes transformedText) {
            if (c.equals(this.endMarker)) {
                return 0;
            }

            int closestCheckpoint = this.closestCheckpoint(index);
            if (closestCheckpoint == index) {
                return this.tallyMatrix.get(index).get(c) - 1;
            }

            int closestTally;
            try {
                closestTally = this.tallyMatrix.get(closestCheckpoint).get(c);
            } catch (Exception e) {
                return null;
            }
            int extra = 0;
            if (closestCheckpoint > index) {
                for(int i = closestCheckpoint; i > index; i--) {
                    extra += (Objects.equals(transformedText.get(i), c) ? 1 : 0);
                }

                return closestTally - extra - 1;
            } else {
                for(int i = closestCheckpoint + 1; i <= index; i++) {
                    extra += (Objects.equals(transformedText.get(i), c) ? 1 : 0);
                }

                return closestTally + extra - 1;
            }
        }

        public ArrayList<_RankRangeColL> getIndexLForRangeF(BWT._RowIndexPairF rangeF,
                                                            Byte c, Bytes transformedText) {
            // this won't always be a range so return a list of ranges
            ArrayList<_RankRangeColL> ranges = new ArrayList<>();

            /// TODO: improve using the tally matrix properly?
            boolean insideRange = false;
            boolean first = true;
            Integer prevRank = this.getRank(c, rangeF.begin, transformedText);
            int rangeBegin = 0;
            for (int i = rangeF.begin; i <= rangeF.end; i++) {
                Integer rankAtRow = this.getRank(c, i, transformedText);
                if (rankAtRow == null) {
                    // character must not be present in the text
                    return new ArrayList<>();
                }
                if (insideRange && rankAtRow.equals(prevRank) && !first) {
                    Integer rankBegin = this.getRank(c, rangeBegin, transformedText);
                    Integer rankEnd = this.getRank(c, i - 1, transformedText);
                    if (rankBegin == null || rankEnd == null) {
                        return null;
                    }
                    ranges.add(new _RankRangeColL(rankBegin, rankEnd));
                    insideRange = false;
                } else if (!rankAtRow.equals(prevRank) || (first && Objects.equals(transformedText.get(i), c))) {
                    prevRank = rankAtRow;
                    if (!insideRange) {
                        insideRange = true;
                        rangeBegin = i;
                    }
                }
                first = false;
            }
            if (insideRange) {
                //ranges.add(new _RankRangeColL(rangeBegin, rangeF.end));
                Integer rankBegin = this.getRank(c, rangeBegin, transformedText);
                Integer rankEnd = this.getRank(c, rangeF.end, transformedText);
                if (rankBegin == null || rankEnd == null) {
                    return null;
                }
                ranges.add(new _RankRangeColL(rankBegin, rankEnd));
            }

            return ranges;
        }

        public HashMap<Byte, Integer> last() {
            return this.tallyMatrix.get(this.maxTallyIndex);
        }
    }

    public static class QueryableBWT {
        public final Result transformed;
        private final BWT._TallyMatrixWrapper tallyMatrix;
        private final HashMap<Byte, Integer> totalTally;

        public int length() {
            return transformed.length();
        }

        public ArrayList<QueryResult> query(String pattern, QueryModifier partialSuffix) {
            return this.query(new Bytes(pattern.getBytes(StandardCharsets.UTF_8)), partialSuffix);
        }

        public enum QueryModifier {
            /**
             * Match the whole pattern
             */
            None,
            /**
             * Match the whole pattern and return the row indexes instead of the original indexes
             */
            ReturnRowIndexes
        }

        public QueryableBWT(Result transformed) {
            this.transformed = transformed;
            this.tallyMatrix = transformed.getTallyMatrix(); //new BWT.BWT._TallyMatrixWrapper(30, transformed);
            this.totalTally = this.tallyMatrix.last();
        }

        public static class QueryResult implements Comparable<QueryResult> {
            public Integer originalIndex;
            public Integer length;
            public QueryModifier partialMatchType;

            public QueryResult(Integer originalIndex, Integer length, QueryModifier partialMatchType) {
                this.originalIndex = originalIndex;
                this.length = length;
                this.partialMatchType = partialMatchType;
            }

            public boolean equals(Object o) {
                if (o instanceof Integer) {
                    return o.equals(this.originalIndex);
                } else if (o instanceof QueryResult) {
                    if (o == this) {
                        return true;
                    }
                    return this.originalIndex.equals(((QueryResult) o).originalIndex) &&
                            this.length.equals(((QueryResult) o).length) &&
                            this.partialMatchType == ((QueryResult) o).partialMatchType;
                }
                throw new UnsupportedOperationException();
            }

            @Override
            public int compareTo(QueryResult queryResult) {
                return this.originalIndex.compareTo(queryResult.originalIndex);
            }
        }

        @SuppressWarnings("unused")
        public ArrayList<QueryResult> query(Bytes pattern) {
            return query(pattern, QueryModifier.None);
        }

        public ArrayList<QueryResult> query(Bytes pattern, QueryModifier queryModifier) {
            ArrayList<BWT._RowIndexPairF> rowIndexesFList = new ArrayList<>();
            ArrayList<_RankRangeColL> rankRangeList = null;
            for (int i = pattern.length() - 1; i >= 0; i-=1) {
                // find range in F containing the character
                // find L range containing the next character
                // repeat
                rowIndexesFList = new ArrayList<>();
                if (rankRangeList == null) {
                    try {
                        rowIndexesFList.add(new BWT._RowIndexPairF(totalTally, transformed.ordering,
                                pattern.get(i), null, transformed.endMarker));
                    } catch (CharacterNotInAlphabetException e) {
                        return new ArrayList<>();
                    }
                } else {
                    if (rankRangeList.isEmpty()) {
                        break;
                    }
                    for (_RankRangeColL rankRange : rankRangeList) {
                        rowIndexesFList.add(new BWT._RowIndexPairF(totalTally, transformed.ordering, pattern.get(i),
                                rankRange, transformed.endMarker));
                    }
                }
                if (i == 0) {
                    // we don't need to find the values in L after the last prefix search
                    break;
                }

                ArrayList<_RankRangeColL> nextRankRangeList = new ArrayList<>();
                for (BWT._RowIndexPairF rowIndexesF : rowIndexesFList) {
                    /*if (i - 1 < 0) {
                        throw new ArrayIndexOutOfBoundsException("Cannot continue query");
                    }*/
                    if (rowIndexesF.begin > rowIndexesF.end || rowIndexesF.begin >= this.transformed.length()) {
                        // the pattern must not be present in the bwt
                        continue;
                    }
                    ArrayList<_RankRangeColL> newRankRangeList = tallyMatrix.getIndexLForRangeF(rowIndexesF,
                            pattern.get(i - 1), transformed.transformedText.getOriginalText());
                    assert newRankRangeList != null;
                    if (!newRankRangeList.isEmpty()) {
                        // if we actually found some matches
                        nextRankRangeList.addAll(newRankRangeList);
                    }
                }
                rankRangeList = nextRankRangeList;
            }

            switch (queryModifier) {
                case ReturnRowIndexes:
                    return this.getTransformRowIndexes(rowIndexesFList, pattern.length(), queryModifier);
                case None:
                default:
                    // rankRangeList will always have our longest matches
                    return this.getOriginalTextPositions(rowIndexesFList, transformed, pattern.length(), queryModifier);
            }
        }

        private ArrayList<QueryResult> getOriginalTextPositions(ArrayList<BWT._RowIndexPairF> lastIndexListF,
                                                                Result transformed, Integer patternLength, QueryModifier queryModifier) {
            ArrayList<QueryResult> originalPositions = new ArrayList<>();

            for (BWT._RowIndexPairF rowIndexPairF : lastIndexListF) {
                if (rowIndexPairF.begin > rowIndexPairF.end || rowIndexPairF.begin >= this.transformed.length()) {
                    // the pattern must not be present in the bwt
                    continue;
                }
                for (int i = rowIndexPairF.begin; i <= rowIndexPairF.end; i++) {
                    /// TODO: use L -> F mapping for lookup in a partial suffix array
                    originalPositions.add(new QueryResult(transformed.partialSuffixArray.get(i), patternLength, queryModifier));
                }
            }

            return originalPositions;
        }

        private ArrayList<QueryResult> getTransformRowIndexes(ArrayList<BWT._RowIndexPairF> lastIndexListF,
                                                              Integer patternLength, QueryModifier queryModifier) {
            ArrayList<QueryResult> originalPositions = new ArrayList<>();

            for (BWT._RowIndexPairF rowIndexPairF : lastIndexListF) {
                if (rowIndexPairF.begin > rowIndexPairF.end || rowIndexPairF.begin >= this.transformed.length()) {
                    // the pattern must not be present in the bwt
                    continue;
                }
                for (int i = rowIndexPairF.begin; i <= rowIndexPairF.end; i++) {
                    originalPositions.add(new QueryResult(i, patternLength, queryModifier));
                }
            }

            return originalPositions;
        }
    }
}
