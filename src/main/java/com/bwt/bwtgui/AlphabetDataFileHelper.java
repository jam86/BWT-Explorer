package com.bwt.bwtgui;

import BWT.BWT;
import BWT.Bytes;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static java.util.Map.entry;

/**
 * Read and write from data files containing alphabet orderings and optionally data
 */
public class AlphabetDataFileHelper {

    private static final String KEY_DATA = "data";
    private static final String KEY_ORDERINGS = "orderings/";
    private static final String KEY_TRANSFORM_CACHE = "transform_cache/";
    private static final String KEY_ORDERING_LOAD_ORDER = "orderings_load_order";
    private static final String KEY_TRANSFORM_ORDERING_META = "ordering_meta/";
    private static final String ORDERING_META_KEY_LABEL = "label";
    private static final String ORDERING_META_KEY_HIGHLIGHTED_ROWS = "highlighted_rows";
    private final HashMap<String, Function<AlphabetDataFileHelper, String>> metaFunctionMap = new HashMap<>(
            Map.ofEntries(
                entry(ORDERING_META_KEY_LABEL, dataFile ->
                        dataFile.alphabetOrderings.keySet().stream().map(key -> key + "\n")
                        .collect(Collectors.joining())),
                entry(ORDERING_META_KEY_HIGHLIGHTED_ROWS, dataFile -> {
                    JSONObject highlightedRowsBaseObject = new JSONObject();

                    for (Map.Entry<Integer, ArrayList<Integer>> entry : dataFile.highlightedRowIndexes.entrySet()) {
                        JSONArray highlightedRowsArray = new JSONArray();
                        for (Integer row : entry.getValue()) {
                            highlightedRowsArray.put(row);
                        }

                        highlightedRowsBaseObject.put(String.valueOf(entry.getKey()), highlightedRowsArray);
                    }

                    return highlightedRowsBaseObject.toString();
                })
            )
    );
    private final ArrayList<String> orderingsLoadOrder;
    private final HashMap<String, ArrayList<Byte>> alphabetOrderings;
    private Bytes data;
    private final HashMap<String, BWT.Result> cachedTransforms;
    private final ArrayList<String> availableCachedTransforms;
    private final HashMap<Integer, ArrayList<Integer>> highlightedRowIndexes;
    private final ZipFile openZipStream;
    private final boolean allowSaving;

    public AlphabetDataFileHelper() {
        this.data = null;
        this.alphabetOrderings = new HashMap<>();
        this.cachedTransforms = new HashMap<>();
        this.availableCachedTransforms = new ArrayList<>();
        this.openZipStream = null;
        this.allowSaving = true;
        this.orderingsLoadOrder = new ArrayList<>();
        this.highlightedRowIndexes = new HashMap<>();
    }

    private AlphabetDataFileHelper(Bytes data, HashMap<String, ArrayList<Byte>> alphabetOrderings,
                                   ArrayList<String> availableCachedTransforms, ZipFile inputStream,
                                   ArrayList<String> orderingsLoadOrder,
                                   HashMap<Integer, ArrayList<Integer>> highlightedRowIndexes) {
        this.data = data;
        this.alphabetOrderings = alphabetOrderings;
        this.cachedTransforms = null;
        this.availableCachedTransforms = availableCachedTransforms;
        this.openZipStream = inputStream;
        this.allowSaving = false;
        this.orderingsLoadOrder = orderingsLoadOrder;
        this.highlightedRowIndexes = highlightedRowIndexes;
    }

    /**
     * Create a new instance using the data stored in the given file path
     * @param f The File path to read from
     * @return A new instance containing the orderings and data from the file
     * @throws IOException If the file cannot be read
     * @throws IllegalStateException If the file is invalid
     */
    public static AlphabetDataFileHelper fromFile(File f) throws IOException, IllegalStateException {
        ZipFile in = new ZipFile(f);

        Bytes data = null;
        HashMap<String, ArrayList<Byte>> orderings = new HashMap<>();
        ArrayList<String> availableCachedTransforms = new ArrayList<>();
        ArrayList<String> orderingsLoadOrder = new ArrayList<>();
        HashMap<Integer, ArrayList<Integer>> highlightedRowIndexes = new HashMap<>();

        Enumeration<? extends ZipEntry> entries = in.entries();
        ZipEntry entry;
        while (entries.hasMoreElements()) {
            entry = entries.nextElement();
            if (entry.getName().equals(KEY_DATA)) {
                byte[] bytes = in.getInputStream(entry).readAllBytes();
                if (bytes.length == 0) {
                    data = null;
                } else {
                    data = new Bytes(bytes);
                }
            } else if (entry.getName().equals(KEY_ORDERING_LOAD_ORDER)) {
                String loadOrder = new String(in.getInputStream(entry).readAllBytes());
                JSONObject loadOrderBase = new JSONObject(loadOrder);
                JSONArray loadOrderArray = loadOrderBase.getJSONArray("loadOrder");
                for (int i = 0; i < loadOrderArray.length(); i++) {
                    orderingsLoadOrder.add((String) loadOrderArray.get(i));
                }
            } else if (entry.getName().equals(KEY_ORDERINGS) || entry.getName().equals(KEY_TRANSFORM_CACHE)) {
                continue;
            } else if (entry.getName().startsWith(KEY_ORDERINGS)) {
                ArrayList<Byte> ordering = new ArrayList<>();
                if (orderingFromStringFormat(ordering, new String(in.getInputStream(entry).readAllBytes()))) {
                    throw new IllegalStateException();
                }
                if (ordering.isEmpty()) {
                    continue;
                }
                orderings.put(entry.getName().replaceFirst("^" + KEY_ORDERINGS, ""), ordering);
            } else if (entry.getName().startsWith(KEY_TRANSFORM_CACHE)) {
                availableCachedTransforms.add(entry.getName().replaceFirst("^" + KEY_TRANSFORM_CACHE, ""));
            } else if (entry.getName().equals(KEY_TRANSFORM_ORDERING_META)) {
                continue;
            } else if (entry.getName().startsWith(KEY_TRANSFORM_ORDERING_META)) {
                String metaKey = entry.getName().replaceFirst("^" + KEY_TRANSFORM_ORDERING_META, "");
                if (metaKey.equals(ORDERING_META_KEY_LABEL)) {
                    continue;
                } else if (metaKey.equals(ORDERING_META_KEY_HIGHLIGHTED_ROWS)) {
                    JSONObject highlightedRowsBaseObject = new JSONObject(new String(in.getInputStream(entry).readAllBytes()));

                    int index = 0;
                    for (Iterator<String> it = highlightedRowsBaseObject.keys(); it.hasNext(); ) {
                        String key = it.next();

                        ArrayList<Integer> highlightedRows = new ArrayList<>();
                        JSONArray highlightedRowsArray = highlightedRowsBaseObject.getJSONArray(key);
                        for (int i = 0; i < highlightedRowsArray.length(); i++) {
                            Integer row = highlightedRowsArray.getInt(i);
                            highlightedRows.add(row);
                        }
                        highlightedRowIndexes.put(index, highlightedRows);
                        index++;
                    }
                } else {
                    throw new IllegalStateException();
                }
            } else {
                throw new IllegalStateException();
            }
        }

        return new AlphabetDataFileHelper(data, orderings, availableCachedTransforms, in,
                                          orderingsLoadOrder, highlightedRowIndexes);
    }

    public static boolean orderingFromStringFormat(ArrayList<Byte> ordering, String orderingString) {
        /// TODO: replace orderingString with a byte array
        if (orderingString.startsWith("[")) {
            orderingString = orderingString.substring(1);
        }
        if (orderingString.endsWith("]")) {
            orderingString = orderingString.substring(0, orderingString.length() - 1);
        }
        Matcher matcher = Pattern.compile("(?:(0x..|.)(?:, )?)+?").matcher(orderingString);
        while (matcher.find()) {
            byte b = 0;
            String match = matcher.group(1);
            if (match.startsWith("0x")) {
                if (match.length() == 2) {
                    System.err.printf("Format error for %s%n", match);
                    return true;
                }
                b = (byte) ((Character.digit(match.charAt(2), 16) << 4)
                        + Character.digit(match.charAt(3), 16));
            } else {
                if (match.length() > 1) {
                    System.err.printf("Format error for single byte %s%n", match);
                    return true;
                }
                b = (byte) match.charAt(0);
            }
            ordering.add(b);
        }
        return false;
    }

    public boolean hasData() {
        return data != null;
    }

    public void setData(Bytes data) {
        this.data = data;
    }

    public Bytes getData() {
        return this.data;
    }

    public void addOrdering(String key, ArrayList<Byte> ordering, int orderPosition) {
        this.alphabetOrderings.put(key, ordering);
        this.orderingsLoadOrder.add(orderPosition, key);
    }

    public void addHighlightedRows(Integer index, ArrayList<Integer> highlightedRowsIndexes) {
        this.highlightedRowIndexes.put(index, highlightedRowsIndexes);
    }

    public ArrayList<Integer> getHighlightedRows(Integer index) {
        return this.highlightedRowIndexes.get(index);
    }

    public HashMap<String, ArrayList<Byte>> getOrderings() {
        return new HashMap<>(this.alphabetOrderings);
    }

    public boolean hasCachedTransform(String key) {
        return this.availableCachedTransforms.contains(key);
    }

    public BWT.Result getCachedTransform(String key) throws IOException {
        if (this.openZipStream == null) {
            throw new IllegalStateException("No open zip stream");
        }

        Enumeration<? extends ZipEntry> entries = this.openZipStream.entries();
        ZipEntry entry;
        while (entries.hasMoreElements()) {
            entry = entries.nextElement();
            if (entry.getName().startsWith(KEY_TRANSFORM_CACHE)) {
                String cacheName = entry.getName().replaceFirst("^" + KEY_TRANSFORM_CACHE, "");
                if (cacheName.equals(key)) {
                    return BWT.Result.fromJSON(new String(this.openZipStream.getInputStream(entry).readAllBytes(),
                                    StandardCharsets.UTF_8),
                            this.alphabetOrderings.get(key));
                }
            }
        }

        throw new IllegalStateException("No such key in cache");
    }

    public void addCachedTransform(String key, BWT.Result result) {
        if (this.cachedTransforms == null) {
            throw new IllegalStateException("Cannot add new cached transforms");
        }
        this.cachedTransforms.put(key, result);
    }

    /**
     * Get the max size of the number of entries in the data file, the callback function will be called this many times
     * with the value of the current progress saving the file.
     * @return The number of times the callback function should be called
     */
    public int getCallbackSize() {
        int cachedSize = 0;
        if (this.cachedTransforms != null) {
            cachedSize = this.cachedTransforms.size();
        }
        return 3 + this.alphabetOrderings.size() + cachedSize + this.metaFunctionMap.size();
    }

    /**
     * Write the orderings and data if set to the given file path
     * @param f The File path to write to
     * @param callback A function to call with the progress of saving the file, optional and nullable
     * @throws IOException If the file cannot be written
     */
    public void toFile(File f, Function<Integer, Void> callback) throws IOException {
        if (!this.allowSaving) {
            throw new IllegalStateException("Cannot write data file after reading");
        }
        int callbackIndex = 0;

        ZipOutputStream out;
        try {
            out = new ZipOutputStream(new FileOutputStream(f));
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }

        ZipEntry dataEntry = new ZipEntry(KEY_DATA);
        out.putNextEntry(dataEntry);
        if (this.data != null) {
            byte[] dataArray = this.data.toArray();
            out.write(dataArray, 0, dataArray.length);
        }
        out.closeEntry();
        if (callback != null) {
            callback.apply(callbackIndex++);
        }

        for (Map.Entry<String, ArrayList<Byte>> entry : this.alphabetOrderings.entrySet()) {
            ZipEntry orderingEntry = new ZipEntry(KEY_ORDERINGS + entry.getKey());
            out.putNextEntry(orderingEntry);
            out.write(Bytes.byteArrayToRepresentableHex(entry.getValue()).getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
            if (callback != null) {
                callback.apply(callbackIndex++);
            }
        }

        if (this.cachedTransforms != null) {
            for (Map.Entry<String, BWT.Result> entry : this.cachedTransforms.entrySet()) {
                ZipEntry cacheEntry = new ZipEntry(KEY_TRANSFORM_CACHE + entry.getKey());
                out.putNextEntry(cacheEntry);
                out.write(entry.getValue().toJSON().getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
                if (callback != null) {
                    callback.apply(callbackIndex++);
                }
            }
        }

        ZipEntry loadOrderEntry = new ZipEntry(KEY_ORDERING_LOAD_ORDER);
        out.putNextEntry(loadOrderEntry);
        JSONObject loadOrderBase = new JSONObject();
        JSONArray loadOrderArray = new JSONArray();
        for (String ordering : this.orderingsLoadOrder) {
            loadOrderArray.put(ordering);
        }
        loadOrderBase.put("loadOrder", loadOrderArray);
        out.write(loadOrderBase.toString().getBytes());
        out.closeEntry();
        if (callback != null) {
            callback.apply(callbackIndex++);
        }

        for (Map.Entry<String, Function<AlphabetDataFileHelper, String>> entry : this.metaFunctionMap.entrySet()) {
            ZipEntry orderingMetaEntry = new ZipEntry(KEY_TRANSFORM_ORDERING_META + entry.getKey());
            out.putNextEntry(orderingMetaEntry);
            out.write(entry.getValue().apply(this).getBytes());
            if (callback != null) {
                callback.apply(callbackIndex++);
            }
        }

        out.close();
    }

    public ArrayList<String> getSortedOrderings() {
        ArrayList<String> orderingKeys = new ArrayList<>(this.alphabetOrderings.keySet());
        orderingKeys.sort((t0, t1) ->
                Integer.compare(this.orderingsLoadOrder.indexOf(t0), this.orderingsLoadOrder.indexOf(t1)));
        return orderingKeys;
    }
}
