package com.student.electricity.android.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.student.electricity.shared.models.ConnectionType;
import com.student.electricity.shared.models.Tariff;

import java.util.ArrayList;
import java.util.List;

/**
 * Offline SQLite database and pending sync queue for Android.
 */
public class EbmsSqliteHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "ebms_android_v3.db";
    private static final int DB_VERSION = 1;

    public EbmsSqliteHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE customers (id INTEGER PRIMARY KEY AUTOINCREMENT, consumer_id TEXT UNIQUE, full_name TEXT, mobile TEXT, city TEXT, connection_type TEXT, updated_at INTEGER, sync_status TEXT)");
        db.execSQL("CREATE TABLE meter_readings (id INTEGER PRIMARY KEY AUTOINCREMENT, customer_id INTEGER, previous_reading INTEGER, current_reading INTEGER, units_consumed INTEGER, billing_month TEXT, updated_at INTEGER, UNIQUE(customer_id, billing_month))");
        db.execSQL("CREATE TABLE bills (id INTEGER PRIMARY KEY AUTOINCREMENT, bill_number TEXT UNIQUE, customer_name TEXT, billing_month TEXT, units_consumed INTEGER, total_payable REAL, paid_amount REAL, status TEXT, updated_at INTEGER)");
        db.execSQL("CREATE TABLE payments (id INTEGER PRIMARY KEY AUTOINCREMENT, receipt_number TEXT UNIQUE, bill_number TEXT, amount_paid REAL, payment_method TEXT, payment_date TEXT)");
        db.execSQL("CREATE TABLE notifications (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, message TEXT, category TEXT, is_read INTEGER)");
        db.execSQL("CREATE TABLE sync_queue (id INTEGER PRIMARY KEY AUTOINCREMENT, entity_type TEXT, payload_json TEXT, client_updated_at INTEGER, status TEXT)");

        // Seed sample offline data for immediate smartphone/tablet demonstration
        long now = System.currentTimeMillis();
        db.execSQL("INSERT INTO customers (consumer_id, full_name, mobile, city, connection_type, updated_at, sync_status) VALUES ('EB-2026-0001','Aarav Sharma','9876543210','Bengaluru','RESIDENTIAL'," + now + ",'SYNCED')");
        db.execSQL("INSERT INTO bills (bill_number, customer_name, billing_month, units_consumed, total_payable, paid_amount, status, updated_at) VALUES ('BILL-202612-0001','Aarav Sharma','2026-12',210,1265.00,500.00,'PARTIAL'," + now + ")");
        db.execSQL("INSERT INTO payments (receipt_number, bill_number, amount_paid, payment_method, payment_date) VALUES ('RCPT-202612-0001','BILL-202612-0001',500.00,'UPI','2026-12-10')");
        db.execSQL("INSERT INTO notifications (title, message, category, is_read) VALUES ('EBMS V3.0 Ready','Offline SQLite & Sync Queue active.','SYSTEM',0)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {}

    public Tariff getDefaultTariff(ConnectionType type) {
        Tariff t = new Tariff();
        t.setConnectionType(type);
        if (type == ConnectionType.COMMERCIAL) {
            t.setSlab1Limit(100); t.setSlab1Rate(6.5);
            t.setSlab2Limit(250); t.setSlab2Rate(8.0);
            t.setSlab3Limit(500); t.setSlab3Rate(9.5);
            t.setSlab4Rate(11.0);
            t.setFixedCharge(250.0); t.setDutyPercent(8.0); t.setSubsidyPercent(0.0);
        } else {
            t.setSlab1Limit(50); t.setSlab1Rate(4.0);
            t.setSlab2Limit(100); t.setSlab2Rate(5.0);
            t.setSlab3Limit(200); t.setSlab3Rate(6.5);
            t.setSlab4Rate(7.5);
            t.setFixedCharge(75.0); t.setDutyPercent(5.0); t.setSubsidyPercent(5.0);
        }
        return t;
    }

    public List<String> getSummaryRows(String table, String formatSqlCol) {
        List<String> rows = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM " + table + " ORDER BY id DESC", null)) {
            while (c.moveToNext()) {
                if ("customers".equals(table)) {
                    rows.add(c.getString(1) + " • " + c.getString(2) + " (" + c.getString(5) + ")");
                } else if ("bills".equals(table)) {
                    rows.add(c.getString(1) + " | " + c.getString(2) + " | ₹" + c.getDouble(5) + " [" + c.getString(7) + "]");
                } else if ("payments".equals(table)) {
                    rows.add(c.getString(1) + " | " + c.getString(2) + " | ₹" + c.getDouble(3) + " (" + c.getString(4) + ")");
                } else if ("notifications".equals(table)) {
                    rows.add(c.getString(1) + ": " + c.getString(2));
                }
            }
        }
        return rows;
    }

    public void queueOfflineSync(String entityType, String payloadJson) {
        ContentValues cv = new ContentValues();
        cv.put("entity_type", entityType);
        cv.put("payload_json", payloadJson);
        cv.put("client_updated_at", System.currentTimeMillis());
        cv.put("status", "PENDING");
        getWritableDatabase().insert("sync_queue", null, cv);
    }

    public int getPendingSyncCount() {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM sync_queue WHERE status = 'PENDING'", null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }
}
