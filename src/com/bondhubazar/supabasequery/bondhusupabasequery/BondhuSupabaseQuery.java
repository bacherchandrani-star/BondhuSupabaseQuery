
package com.bondhubazar.supabasequery.bondhusupabasequery;

// ==========================================
// Android Imports
// ==========================================

import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// ==========================================
// App Inventor Extension Imports
// ==========================================

import com.google.appinventor.components.annotations.Extension;
import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleEvent;

import com.google.appinventor.components.common.ComponentCategory;

import com.google.appinventor.components.runtime.AndroidNonvisibleComponent;
import com.google.appinventor.components.runtime.ComponentContainer;
import com.google.appinventor.components.runtime.EventDispatcher;

// ==========================================
// Extension Information
// ==========================================

@Extension
@DesignerComponent(
        version = 1,
        description = "Bondhu Bazar Supabase Dynamic Query Extension",
        category = ComponentCategory.EXTENSION,
        nonVisible = true,
        iconName = "images/extension.png"
)

public class BondhuSupabaseQuery
        extends AndroidNonvisibleComponent {

    // ======================================
    // Main Thread Handler
    // ======================================

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    // ======================================
    // Background Thread
    // ======================================

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    // ======================================
    // Supabase Configuration
    // ======================================

    private String supabaseUrl = "";
    private String apiKey = "";
    private String tableName = "";

    // ======================================
    // Query Configuration
    // ======================================

    private String selectColumns = "*";

    private String filterColumn = "";
    private String filterValue = "";
    private String filterOperator = "eq";

    private String orderColumn = "";
    private boolean orderAscending = true;

    private int limit = 100;
    private int offset = 0;

    // ======================================
    // Constructor
    // ======================================

    public BondhuSupabaseQuery(ComponentContainer container) {
        super(container.$form());
    }

    // ======================================
    // 1. Initialize Supabase
    // ======================================

    @SimpleFunction(
            description = "Supabase URL এবং Public API Key সেট করবে"
    )
    public void InitializeSupabase(
            String projectUrl,
            String publicKey) {

        if (projectUrl == null || publicKey == null ||
                projectUrl.trim().isEmpty() ||
                publicKey.trim().isEmpty()) {

            QueryError("Supabase URL অথবা API Key খালি");
            return;
        }

        supabaseUrl = projectUrl.trim();
        apiKey = publicKey.trim();

        while (supabaseUrl.endsWith("/")) {
            supabaseUrl =
                    supabaseUrl.substring(
                            0, supabaseUrl.length() - 1
                    );
        }

        ClientInitialized();
    }

    // ======================================
    // 2. Set Table
    // ======================================

    @SimpleFunction(
            description = "Supabase Table নির্ধারণ করবে"
    )
    public void SetTable(String table) {

        if (table == null || table.trim().isEmpty()) {
            QueryError("Table Name খালি");
            return;
        }

        tableName = table.trim();

        TableSet(tableName);
    }

    // ======================================
    // 3. Set Select Columns
    // ======================================

    @SimpleFunction(
            description = "কোন Column থেকে Data আসবে সেট করবে"
    )
    public void SetSelectColumns(String columns) {

        if (columns == null || columns.trim().isEmpty()) {
            QueryError("Select Column খালি");
            return;
        }

        selectColumns = columns.trim();

        ColumnsSet(selectColumns);
    }

    // ======================================
    // 4. Set Filter
    // ======================================

    @SimpleFunction(
            description = "Column অনুযায়ী Filter সেট করবে"
    )
    public void SetFilter(
            String column,
            String operator,
            String value) {

        if (column == null || column.trim().isEmpty() ||
                operator == null || value == null) {

            QueryError("Filter-এর তথ্য সঠিক নয়");
            return;
        }

        String op = operator.trim().toLowerCase();

        if (!isValidOperator(op)) {
            QueryError("Invalid Filter Operator: " + op);
            return;
        }

        filterColumn = column.trim();
        filterOperator = op;
        filterValue = value;

        FilterSet(
                filterColumn,
                filterOperator,
                filterValue
        );
    }

    // ======================================
    // 5. Set Sorting
    // ======================================

    @SimpleFunction(
            description = "Data Ascending অথবা Descending সাজাবে"
    )
    public void SetOrder(
            String column,
            boolean ascending) {

        if (column == null || column.trim().isEmpty()) {
            QueryError("Order Column খালি");
            return;
        }

        orderColumn = column.trim();
        orderAscending = ascending;
    }

    // ======================================
    // 6. Set Limit
    // ======================================

    @SimpleFunction(
            description = "কতগুলি Row আনবে সেট করবে"
    )
    public void SetLimit(int value) {

        limit = Math.max(1, Math.min(value, 1000));
    }

    // ======================================
    // 7. Set Offset
    // ======================================

    @SimpleFunction(
            description = "কত নম্বর Row থেকে শুরু হবে সেট করবে"
    )
    public void SetOffset(int value) {

        offset = Math.max(0, value);
    }

    // ======================================
    // 8. Clear Filters
    // ======================================

    @SimpleFunction(
            description = "শুধু Query Filter পরিষ্কার করবে"
    )
    public void ClearFilters() {

        filterColumn = "";
        filterValue = "";
        filterOperator = "eq";
    }

    // ======================================
    // 9. Clear All Query Settings
    // ======================================

    @SimpleFunction(
            description = "সব Query Settings Default করবে"
    )
    public void ResetQuerySettings() {

        selectColumns = "*";

        filterColumn = "";
        filterValue = "";
        filterOperator = "eq";

        orderColumn = "";
        orderAscending = true;

        limit = 100;
        offset = 0;
    }

    // ======================================
    // 10. Get All Rows
    // ======================================

    @SimpleFunction(
            description = "Table থেকে সব Row আনবে"
    )
    public void GetAllRows() {

        ExecuteQuery("", selectColumns, limit, offset, false);
    }

    // ======================================
    // 11. Get Data By ID
    // ======================================

    @SimpleFunction(
            description = "ID অনুযায়ী Data আনবে"
    )
    public void GetDataByID(
            String idColumn,
            String idValue) {

        ExecuteQuery(
                idColumn,
                "eq",
                idValue,
                selectColumns,
                limit,
                offset,
                false
        );
    }

    // ======================================
    // 12. Get Data By Column
    // ======================================

    @SimpleFunction(
            description = "Column Value অনুযায়ী Row আনবে"
    )
    public void GetDataByColumn(
            String column,
            String value) {

        ExecuteQuery(
                column,
                "eq",
                value,
                selectColumns,
                limit,
                offset,
                false
        );
    }

    // ======================================
    // 13. Get Single Value
    // ======================================

    @SimpleFunction(
            description = "ID অনুযায়ী নির্দিষ্ট Column-এর Value আনবে"
    )
    public void GetSingleValue(
            String idColumn,
            String idValue,
            String targetColumn) {

        ExecuteQuery(
                idColumn,
                "eq",
                idValue,
                targetColumn,
                1,
                0,
                false
        );
    }

    // ======================================
    // 14. Get Row By Index
    // ======================================

    @SimpleFunction(
            description = "Index অনুযায়ী একটি Row আনবে"
    )
    public void GetRowByIndex(int rowIndex) {

        if (rowIndex < 0) {
            QueryError("Row Index ভুল");
            return;
        }

        ExecuteQuery(
                "",
                selectColumns,
                1,
                rowIndex,
                false
        );
    }

    // ======================================
    // 15. Get Column Data
    // ======================================

    @SimpleFunction(
            description = "একটি Column-এর সব Data আনবে"
    )
    public void GetColumnData(String column) {

        if (column == null || column.trim().isEmpty()) {
            QueryError("Column Name খালি");
            return;
        }

        ExecuteQuery(
                "",
                column.trim(),
                limit,
                offset,
                true
        );
    }

    // ======================================
    // 16. Execute Query - Normal
    // ======================================

    private void ExecuteQuery(
            String extraColumn,
            String columns,
            int queryLimit,
            int queryOffset,
            boolean columnMode) {

        ExecuteQuery(
                extraColumn,
                "eq",
                "",
                columns,
                queryLimit,
                queryOffset,
                columnMode
        );
    }

    // ======================================
    // 17. Execute Query - With Filter
    // ======================================

    private void ExecuteQuery(
            String extraColumn,
            String extraOperator,
            String extraValue,
            String columns,
            int queryLimit,
            int queryOffset,
            boolean columnMode) {

        // Configuration Validation

        if (supabaseUrl.isEmpty() || apiKey.isEmpty()) {
            QueryError("আগে InitializeSupabase করতে হবে");
            return;
        }

        if (tableName.isEmpty()) {
            QueryError("Table Name সেট করা হয়নি");
            return;
        }

        if (columns == null || columns.trim().isEmpty()) {
            QueryError("Select Column সঠিক নয়");
            return;
        }

        // ==================================
        // Query Configuration Snapshot
        // ==================================

        final String currentUrl = supabaseUrl;
        final String currentKey = apiKey;
        final String currentTable = tableName;

        final String currentColumns = columns.trim();

        final String currentFilterColumn = filterColumn;
        final String currentFilterValue = filterValue;
        final String currentOperator = filterOperator;

        final String currentExtraColumn = extraColumn;
        final String currentExtraOperator = extraOperator;
        final String currentExtraValue = extraValue;

        final String currentOrder = orderColumn;
        final boolean currentAscending = orderAscending;

        final int currentLimit =
                Math.max(1, Math.min(queryLimit, 1000));

        final int currentOffset =
                Math.max(0, queryOffset);

        final boolean currentColumnMode = columnMode;

        // ==================================
        // Background Network Request
        // ==================================

        executor.execute(new Runnable() {

            @Override
            public void run() {

                HttpURLConnection connection = null;

                try {

                    String endpoint =
                            currentUrl +
                            "/rest/v1/" +
                            encode(currentTable);

                    StringBuilder query =
                            new StringBuilder();

                    // Select Columns

                    query.append("?select=")
                            .append(encode(currentColumns));

                    // Normal Filter

                    if (!currentFilterColumn.isEmpty()) {

                        query.append("&")
                                .append(encode(currentFilterColumn))
                                .append("=")
                                .append(currentOperator)
                                .append(".")
                                .append(encode(currentFilterValue));
                    }

                    // Extra Filter

                    if (currentExtraColumn != null &&
                            !currentExtraColumn.trim().isEmpty()) {

                        if (!isValidOperator(currentExtraOperator)) {
                            throw new Exception(
                                    "Invalid Extra Filter Operator"
                            );
                        }

                        query.append("&")
                                .append(encode(currentExtraColumn))
                                .append("=")
                                .append(currentExtraOperator)
                                .append(".")
                                .append(encode(currentExtraValue));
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

                    // Create URL

                    URL url = new URL(
                            endpoint + query.toString()
                    );

                    connection =
                            (HttpURLConnection) url.openConnection();

                    connection.setRequestMethod("GET");

                    connection.setConnectTimeout(15000);
                    connection.setReadTimeout(15000);

                    connection.setRequestProperty(
                            "apikey",
                            currentKey
                    );

                    connection.setRequestProperty(
                            "Authorization",
                            "Bearer " + currentKey
                    );

                    connection.setRequestProperty(
                            "Accept",
                            "application/json"
                    );

                    // Response Code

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

                    // Read Response

                    String response =
                            readStream(inputStream);

                    final String finalResponse = response;

                    final int finalResponseCode = responseCode;

                    // ==================================
                    // Main Thread Event
                    // ==================================

                    if (responseCode >= 200 &&
                            responseCode < 300) {

                        handler.post(new Runnable() {

                            @Override
                            public void run() {

                                QuerySuccess(
                                        finalResponse,
                                        currentTable,
                                        currentColumns
                                );

                                if (currentColumnMode) {

                                    ColumnDataReceived(
                                            finalResponse,
                                            currentColumns
                                    );
                                }
                            }
                        });

                    } else {

                        final String error =
                                "HTTP " + finalResponseCode +
                                " : " + finalResponse;

                        handler.post(new Runnable() {

                            @Override
                            public void run() {
                                QueryError(error);
                            }
                        });
                    }

                } catch (final Exception e) {

                    final String error =
                            e.getMessage() != null
                                    ? e.getMessage()
                                    : e.toString();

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

    // ======================================
    // 18. Read Input Stream
    // ======================================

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

        StringBuilder result =
                new StringBuilder();

        String line;

        while ((line = reader.readLine()) != null) {
            result.append(line);
        }

        reader.close();

        return result.toString();
    }

    // ======================================
    // 19. URL Encode
    // ======================================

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

    // ======================================
    // 20. Validate Filter Operator
    // ======================================

    private boolean isValidOperator(String operator) {

        if (operator == null) {
            return false;
        }

        return operator.equals("eq") ||
                operator.equals("neq") ||
                operator.equals("gt") ||
                operator.equals("gte") ||
                operator.equals("lt") ||
                operator.equals("lte") ||
                operator.equals("like") ||
                operator.equals("ilike") ||
                operator.equals("is");
    }

    // ======================================
    // 21. Supabase Initialized Event
    // ======================================

    @SimpleEvent(
            description = "Supabase Initialize হলে"
    )
    public void ClientInitialized() {

        EventDispatcher.dispatchEvent(
                this,
                "ClientInitialized"
        );
    }

    // ======================================
    // 22. Table Set Event
    // ======================================

    @SimpleEvent(
            description = "Table Set হলে"
    )
    public void TableSet(String tableName) {

        EventDispatcher.dispatchEvent(
                this,
                "TableSet",
                tableName
        );
    }

    // ======================================
    // 23. Columns Set Event
    // ======================================

    @SimpleEvent(
            description = "Columns Set হলে"
    )
    public void ColumnsSet(String columns) {

        EventDispatcher.dispatchEvent(
                this,
                "ColumnsSet",
                columns
        );
    }

    // ======================================
    // 24. Filter Set Event
    // ======================================

    @SimpleEvent(
            description = "Filter Set হলে"
    )
    public void FilterSet(
            String column,
            String operator,
            String value) {

        EventDispatcher.dispatchEvent(
                this,
                "FilterSet",
                column,
                operator,
                value
        );
    }

    // ======================================
    // 25. Query Success Event
    // ======================================

    @SimpleEvent(
            description = "Supabase Query সফল হলে"
    )
    public void QuerySuccess(
            String json,
            String tableName,
            String columns) {

        EventDispatcher.dispatchEvent(
                this,
                "QuerySuccess",
                json,
                tableName,
                columns
        );
    }

    // ======================================
    // 26. Column Data Event
    // ======================================

    @SimpleEvent(
            description = "Column Data পাওয়া গেলে"
    )
    public void ColumnDataReceived(
            String json,
            String columnName) {

        EventDispatcher.dispatchEvent(
                this,
                "ColumnDataReceived",
                json,
                columnName
        );
    }

    // ======================================
    // 27. Query Error Event
    // ======================================

    @SimpleEvent(
            description = "Supabase Query Error হলে"
    )
    public void QueryError(String error) {

        EventDispatcher.dispatchEvent(
                this,
                "QueryError",
                error
        );
    }
}
