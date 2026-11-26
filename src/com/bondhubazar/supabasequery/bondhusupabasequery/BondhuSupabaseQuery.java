
package com.bondhubazar.supabasequery.bondhusupabasequery;

import android.os.Handler;
import android.os.Looper;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.runtime.AndroidNonvisibleComponent;
import com.google.appinventor.components.runtime.ComponentContainer;
import com.google.appinventor.components.runtime.EventDispatcher;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@DesignerComponent(
        version = 1,
        description = "Bondhu Bazar Supabase Dynamic Query Extension",
        category = ComponentCategory.EXTENSION,
        nonVisible = true,
        iconName = "images/extension.png"
)

public class BondhuSupabaseQuery extends AndroidNonvisibleComponent {

    // Main Thread Handler
    private final Handler handler =
            new Handler(Looper.getMainLooper());

    // Network-এর কাজ Background-এ হবে
    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    // Supabase URL
    private String supabaseUrl = "";

    // Supabase Anon / Publishable Key
    private String apiKey = "";

    // Table Name
    private String tableName = "";

    // Select Columns
    private String selectColumns = "*";

    // Filter
    private String filterColumn = "";
    private String filterValue = "";
    private String filterOperator = "eq";

    // Sorting
    private String orderColumn = "";
    private boolean orderAscending = true;

    // Limit
    private int limit = 100;

    // Offset
    private int offset = 0;

    // Initialize
    public BondhuSupabaseQuery(ComponentContainer container) {
        super(container.$form());
    }

    // =====================================
    // ১. Supabase Initialize
    // =====================================

    @SimpleFunction(description = "Supabase URL এবং API Key সেট করবে")
    public void InitializeSupabase(
            String projectUrl,
            String publicKey) {

        supabaseUrl = projectUrl.trim();

        apiKey = publicKey.trim();

        if (!supabaseUrl.endsWith("/")) {
            supabaseUrl += "/";
        }

        ClientInitialized();
    }

    // =====================================
    // ২. Table সেট করা
    // =====================================

    @SimpleFunction(description = "Supabase Table নির্ধারণ করবে")
    public void SetTable(String table) {

        tableName = table.trim();

        TableSet(tableName);
    }

    // =====================================
    // ৩. Select Column সেট করা
    // =====================================

    @SimpleFunction(description = "কোন Column থেকে Data আসবে সেট করবে")
    public void SetSelectColumns(String columns) {

        selectColumns = columns.trim();

        ColumnsSet(selectColumns);
    }

    // =====================================
    // ৪. Filter সেট করা
    // =====================================

    @SimpleFunction(description = "Column অনুযায়ী Filter সেট করবে")
    public void SetFilter(
            String column,
            String operator,
            String value) {

        filterColumn = column.trim();

        filterOperator = operator.trim();

        filterValue = value;

        FilterSet(column, operator, value);
    }

    // =====================================
    // ৫. Sorting সেট করা
    // =====================================

    @SimpleFunction(description = "Data Sorting সেট করবে")
    public void SetOrder(
            String column,
            boolean ascending) {

        orderColumn = column.trim();

        orderAscending = ascending;
    }

    // =====================================
    // ৬. Limit সেট করা
    // =====================================

    @SimpleFunction(description = "Data Limit সেট করবে")
    public void SetLimit(int value) {

        limit = Math.max(1, Math.min(value, 1000));
    }

    // =====================================
    // ৭. Offset সেট করা
    // =====================================

    @SimpleFunction(description = "Data Offset সেট করবে")
    public void SetOffset(int value) {

        offset = Math.max(0, value);
    }

    // =====================================
    // ৮. সব Filter মুছে ফেলা
    // =====================================

    @SimpleFunction(description = "Query Filter পরিষ্কার করবে")
    public void ClearFilters() {

        filterColumn = "";

        filterValue = "";

        filterOperator = "eq";

        orderColumn = "";

        orderAscending = true;

        selectColumns = "*";

        limit = 100;

        offset = 0;
    }

    // =====================================
    // ৯. সব Row নেওয়া
    // =====================================

    @SimpleFunction(description = "Table থেকে সব Row আনবে")
    public void GetAllRows() {

        ExecuteQuery("");
    }

    // =====================================
    // ১০. ID অনুযায়ী Data নেওয়া
    // =====================================

    @SimpleFunction(description = "ID অনুযায়ী Data আনবে")
    public void GetDataByID(
            String idColumn,
            String idValue) {

        String filter = idColumn + "=eq." + encode(idValue);

        ExecuteQuery(filter);
    }

    // =====================================
    // ১১. Column অনুযায়ী Data নেওয়া
    // =====================================

    @SimpleFunction(description = "Column Value অনুযায়ী Row আনবে")
    public void GetDataByColumn(
            String column,
            String value) {

        String filter = column + "=eq." + encode(value);

        ExecuteQuery(filter);
    }

    // =====================================
    // ১২. নির্দিষ্ট Column-এর Value নেওয়া
    // =====================================

    @SimpleFunction(description = "ID অনুযায়ী নির্দিষ্ট Column-এর Value আনবে")
    public void GetSingleValue(
            String idColumn,
            String idValue,
            String targetColumn) {

        String filter =
                idColumn + "=eq." + encode(idValue);

        String oldColumns = selectColumns;

        selectColumns = targetColumn;

        ExecuteQuery(filter, true);

        selectColumns = oldColumns;
    }

    // =====================================
    // ১৩. Row Index অনুযায়ী Data
    // =====================================

    @SimpleFunction(description = "Offset অনুযায়ী একটি Row আনবে")
    public void GetRowByIndex(int rowIndex) {

        if (rowIndex < 0) {
            QueryError("Row Index ভুল");
            return;
        }

        String oldLimit = String.valueOf(limit);
        String oldOffset = String.valueOf(offset);

        limit = 1;
        offset = rowIndex;

        ExecuteQuery("");

        limit = Integer.parseInt(oldLimit);
        offset = Integer.parseInt(oldOffset);
    }

    // =====================================
    // ১৪. একটি Column-এর সব Data
    // =====================================

    @SimpleFunction(description = "একটি Column-এর সব Data আনবে")
    public void GetColumnData(String column) {

        String oldColumns = selectColumns;

        selectColumns = column;

        ExecuteQuery("", true);

        selectColumns = oldColumns;
    }

    // =====================================
    // ১৫. Query চালানো
    // =====================================

    private void ExecuteQuery(String extraFilter) {
        ExecuteQuery(extraFilter, false);
    }

    private void ExecuteQuery(
            String extraFilter,
            boolean singleColumnMode) {

        if (supabaseUrl.isEmpty() || apiKey.isEmpty()) {
            QueryError("আগে InitializeSupabase করতে হবে");
            return;
        }

        if (tableName.isEmpty()) {
            QueryError("Table Name সেট করা হয়নি");
            return;
        }

        final String currentTable = tableName;

        final String currentColumns = selectColumns;

        final String currentFilterColumn = filterColumn;

        final String currentFilterValue = filterValue;

        final String currentOperator = filterOperator;

        final String currentOrder = orderColumn;

        final boolean currentAscending = orderAscending;

        final int currentLimit = limit;

        final int currentOffset = offset;

        final String currentUrl = supabaseUrl;

        final String currentKey = apiKey;

        final boolean columnMode = singleColumnMode;

        executor.execute(new Runnable() {

            @Override
            public void run() {

                HttpURLConnection connection = null;

                try {

                    String endpoint =
                            currentUrl + "rest/v1/" +
                            encodeTable(currentTable);

                    StringBuilder query = new StringBuilder();

                    query.append("?select=")
                            .append(encode(currentColumns));

                    // সাধারণ Filter
                    if (!currentFilterColumn.isEmpty()) {

                        query.append("&")
                                .append(encode(currentFilterColumn))
                                .append("=")
                                .append(currentOperator)
                                .append(".")
                                .append(encode(currentFilterValue));
                    }

                    // ID / Column Query
                    if (!extraFilter.isEmpty()) {

                        query.append("&")
                                .append(extraFilter);
                    }

                    // Sorting
                    if (!currentOrder.isEmpty()) {

                        query.append("&order=")
                                .append(encode(currentOrder))
                                .append(".")
                                .append(currentAscending
                                        ? "asc"
                                        : "desc");
                    }

                    // Limit
                    query.append("&limit=")
                            .append(currentLimit);

                    // Offset
                    query.append("&offset=")
                            .append(currentOffset);

                    URL url = new URL(endpoint + query);

                    connection =
                            (HttpURLConnection) url.openConnection();

                    connection.setRequestMethod("GET");

                    connection.setConnectTimeout(15000);

                    connection.setReadTimeout(15000);

                    connection.setRequestProperty(
                            "apikey", currentKey
                    );

                    connection.setRequestProperty(
                            "Authorization",
                            "Bearer " + currentKey
                    );

                    connection.setRequestProperty(
                            "Accept", "application/json"
                    );

                    int responseCode =
                            connection.getResponseCode();

                    InputStream inputStream;

                    if (responseCode >= 200 &&
                            responseCode < 300) {

                        inputStream =
                                connection.getInputStream();

                    } else {

                        inputStream =
                                connection.getErrorStream();
                    }

                    String response =
                            readStream(inputStream);

                    if (responseCode >= 200 &&
                            responseCode < 300) {

                        final String finalResponse = response;

                        handler.post(new Runnable() {

                            @Override
                            public void run() {

                                QuerySuccess(
                                        finalResponse,
                                        currentTable,
                                        currentColumns
                                );

                                if (columnMode) {
                                    ColumnDataReceived(
                                            finalResponse,
                                            currentColumns
                                    );
                                }
                            }
                        });

                    } else {

                        final String error =
                                "HTTP " + responseCode +
                                " : " + response;

                        handler.post(new Runnable() {

                            @Override
                            public void run() {
                                QueryError(error);
                            }
                        });
                    }

                } catch (Exception e) {

                    final String error = e.toString();

                    handler.post(new Runnable() {

                        @Override
                        public void run() {
                            QueryError(error);
                        }
                    });

                } finally {

                    if (connection != null) {
                        connection.disconnect();
                    }
                }
            }
        });
    }

    // =====================================
    // ১৬. Response Read
    // =====================================

    private String readStream(InputStream stream)
            throws Exception {

        if (stream == null) {
            return "";
        }

        BufferedReader reader =
                new BufferedReader(
                        new InputStreamReader(
                                stream,
                                StandardCharsets.UTF_8
                        )
                );

        StringBuilder result = new StringBuilder();

        String line;

        while ((line = reader.readLine()) != null) {
            result.append(line);
        }

        reader.close();

        return result.toString();
    }

    // =====================================
    // ১৭. URL Encode
    // =====================================

    private String encode(String value) {

        try {

            return URLEncoder.encode(
                    value,
                    "UTF-8"
            ).replace("+", "%20");

        } catch (Exception e) {

            return value;
        }
    }

    private String encodeTable(String table) {

        return encode(table);
    }

    // =====================================
    // ১৮. Events
    // =====================================

    @SimpleEvent(description = "Supabase Initialize হলে")
    public void ClientInitialized() {
        EventDispatcher.dispatchEvent(
                this, "ClientInitialized"
        );
    }

    @SimpleEvent(description = "Table Set হলে")
    public void TableSet(String tableName) {
        EventDispatcher.dispatchEvent(
                this, "TableSet", tableName
        );
    }

    @SimpleEvent(description = "Column Set হলে")
    public void ColumnsSet(String columns) {
        EventDispatcher.dispatchEvent(
                this, "ColumnsSet", columns
        );
    }

    @SimpleEvent(description = "Filter Set হলে")
    public void FilterSet(
            String column,
            String operator,
            String value) {

        EventDispatcher.dispatchEvent(
                this, "FilterSet",
                column, operator, value
        );
    }

    @SimpleEvent(description = "Query সফল হলে")
    public void QuerySuccess(
            String json,
            String tableName,
            String columns) {

        EventDispatcher.dispatchEvent(
                this, "QuerySuccess",
                json, tableName, columns
        );
    }

    @SimpleEvent(description = "Column Data পাওয়া গেলে")
    public void ColumnDataReceived(
            String json,
            String columnName) {

        EventDispatcher.dispatchEvent(
                this, "ColumnDataReceived",
                json, columnName
        );
    }

    @SimpleEvent(description = "Query Error হলে")
    public void QueryError(String error) {
        EventDispatcher.dispatchEvent(
                this, "QueryError", error
        );
    }
}
