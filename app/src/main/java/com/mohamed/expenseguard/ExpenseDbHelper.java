package com.mohamed.expenseguard;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ExpenseDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "expense_guard.db";
    private static final int DB_VERSION = 1;

    public ExpenseDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE settings(key TEXT PRIMARY KEY, value TEXT NOT NULL)");
        db.execSQL("CREATE TABLE transactions(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "type TEXT, status TEXT, amount REAL, currency TEXT," +
                "title TEXT, merchant TEXT, category TEXT, source TEXT, raw TEXT," +
                "dateMillis INTEGER, fingerprint TEXT UNIQUE, card TEXT, extra TEXT," +
                "affectsBudget INTEGER, createdAt INTEGER)");
        db.execSQL("CREATE TABLE debts(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT, amount REAL, paid REAL, whatsapp TEXT, facebook TEXT," +
                "notes TEXT, status TEXT, createdAt INTEGER, updatedAt INTEGER)");
        db.execSQL("CREATE TABLE debt_payments(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "debtId INTEGER, amount REAL, note TEXT, dateMillis INTEGER, txId INTEGER)");
        setSetting(db, "monthly_budget", "0");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {}

    public double getBudget() { return getDoubleSetting("monthly_budget", 0); }
    public void setBudget(double value) { setSetting("monthly_budget", String.valueOf(Math.max(0, value))); }
    public void addToBudget(double delta) { setBudget(getBudget() + delta); }

    public String getSetting(String key, String fallback) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT value FROM settings WHERE key=?", new String[]{key})) {
            if (c.moveToFirst()) return c.getString(0);
        }
        return fallback;
    }

    public double getDoubleSetting(String key, double fallback) {
        try { return Double.parseDouble(getSetting(key, String.valueOf(fallback))); } catch (Exception e) { return fallback; }
    }

    public void setSetting(String key, String value) { setSetting(getWritableDatabase(), key, value); }
    private void setSetting(SQLiteDatabase db, String key, String value) {
        ContentValues cv = new ContentValues();
        cv.put("key", key); cv.put("value", value);
        db.insertWithOnConflict("settings", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public long insertParsed(MessageParser.ParsedTransaction tx) {
        if (tx == null) return -1;
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("type", tx.type);
        cv.put("status", tx.status);
        cv.put("amount", tx.amount);
        cv.put("currency", tx.currency);
        cv.put("title", tx.title);
        cv.put("merchant", tx.merchant);
        cv.put("category", guessCategory(tx.title + " " + tx.merchant));
        cv.put("source", tx.source);
        cv.put("raw", tx.raw);
        cv.put("dateMillis", tx.dateMillis);
        cv.put("fingerprint", tx.fingerprint);
        cv.put("card", tx.card);
        cv.put("extra", tx.extra);
        cv.put("affectsBudget", tx.affectsBudget);
        cv.put("createdAt", System.currentTimeMillis());
        return db.insertWithOnConflict("transactions", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public long insertManual(String type, String status, double amount, String title, int affectsBudget, String raw) {
        MessageParser.ParsedTransaction tx = new MessageParser.ParsedTransaction();
        tx.type = type; tx.status = status; tx.amount = amount; tx.currency = "SAR";
        tx.title = title; tx.merchant = title; tx.source = "manual"; tx.raw = raw;
        tx.dateMillis = System.currentTimeMillis();
        tx.fingerprint = MessageParser.sha256("manual|" + raw + "|" + tx.dateMillis);
        tx.affectsBudget = affectsBudget; tx.card = ""; tx.extra = "";
        return insertParsed(tx);
    }

    public double getMonthlySpent() {
        long start = monthStart();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE affectsBudget=1 AND status='CONFIRMED' AND dateMillis>=?", new String[]{String.valueOf(start)})) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    public double getExtraIncome() {
        long start = monthStart();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE type='EXTRA_INCOME' AND status='CONFIRMED' AND dateMillis>=?", new String[]{String.valueOf(start)})) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    public int getPendingCount() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM transactions WHERE status LIKE 'PENDING%'", null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public List<Tx> getPending() {
        return queryTx("SELECT * FROM transactions WHERE status LIKE 'PENDING%' ORDER BY dateMillis DESC", null);
    }

    public List<Tx> getRecent(int limit) {
        return queryTx("SELECT * FROM transactions ORDER BY dateMillis DESC LIMIT " + limit, null);
    }

    private List<Tx> queryTx(String sql, String[] args) {
        List<Tx> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, args)) {
            while (c.moveToNext()) list.add(Tx.from(c));
        }
        return list;
    }

    public void approveOnline(long id) {
        ContentValues cv = new ContentValues();
        cv.put("status", "CONFIRMED"); cv.put("affectsBudget", 1); cv.put("type", "ONLINE_PURCHASE_APPROVED");
        getWritableDatabase().update("transactions", cv, "id=?", new String[]{String.valueOf(id)});
    }

    public void saveOnly(long id) {
        ContentValues cv = new ContentValues();
        cv.put("status", "SAVED_ONLY"); cv.put("affectsBudget", 0);
        getWritableDatabase().update("transactions", cv, "id=?", new String[]{String.valueOf(id)});
    }

    public void markExtraIncome(long id) {
        ContentValues cv = new ContentValues();
        cv.put("status", "CONFIRMED"); cv.put("affectsBudget", 0); cv.put("type", "EXTRA_INCOME");
        getWritableDatabase().update("transactions", cv, "id=?", new String[]{String.valueOf(id)});
    }

    public void markDebtPayment(long id) {
        ContentValues cv = new ContentValues();
        cv.put("status", "CONFIRMED"); cv.put("affectsBudget", 0); cv.put("type", "DEBT_PAYMENT");
        getWritableDatabase().update("transactions", cv, "id=?", new String[]{String.valueOf(id)});
    }

    public void updateTransactionAmount(long id, double amount) {
        ContentValues cv = new ContentValues(); cv.put("amount", amount);
        getWritableDatabase().update("transactions", cv, "id=?", new String[]{String.valueOf(id)});
    }

    public void updateTransaction(long id, double amount, String title, String category, int affectsBudget) {
        ContentValues cv = new ContentValues();
        cv.put("amount", amount);
        cv.put("title", title == null ? "" : title.trim());
        cv.put("merchant", title == null ? "" : title.trim());
        cv.put("category", category == null || category.trim().isEmpty() ? "عام" : category.trim());
        cv.put("affectsBudget", affectsBudget);
        getWritableDatabase().update("transactions", cv, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteTransaction(long id) {
        getWritableDatabase().delete("transactions", "id=?", new String[]{String.valueOf(id)});
    }

    public void adjustMonthlySpentTo(double targetSpent) {
        targetSpent = Math.max(0, targetSpent);
        double current = getMonthlySpent();
        double delta = targetSpent - current;
        if (Math.abs(delta) < 0.01) return;
        String title = delta >= 0 ? "تصحيح زيادة المصروف" : "تصحيح تقليل المصروف";
        insertManual("SPENT_ADJUSTMENT", "CONFIRMED", delta, title, 1, "تعديل إجمالي المصروف إلى " + targetSpent);
    }

    public long addDebt(String name, double amount, String whatsapp, String facebook, String notes) {
        ContentValues cv = new ContentValues();
        cv.put("name", name); cv.put("amount", amount); cv.put("paid", 0);
        cv.put("whatsapp", whatsapp); cv.put("facebook", facebook); cv.put("notes", notes);
        cv.put("status", "OPEN"); cv.put("createdAt", System.currentTimeMillis()); cv.put("updatedAt", System.currentTimeMillis());
        return getWritableDatabase().insert("debts", null, cv);
    }

    public List<Debt> getDebts() {
        List<Debt> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT * FROM debts ORDER BY status ASC, updatedAt DESC", null)) {
            while (c.moveToNext()) list.add(Debt.from(c));
        }
        return list;
    }

    public void addDebtPayment(long debtId, double amount, String note, long txId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues p = new ContentValues();
        p.put("debtId", debtId); p.put("amount", amount); p.put("note", note); p.put("dateMillis", System.currentTimeMillis()); p.put("txId", txId);
        db.insert("debt_payments", null, p);
        try (Cursor c = db.rawQuery("SELECT amount, paid FROM debts WHERE id=?", new String[]{String.valueOf(debtId)})) {
            if (c.moveToFirst()) {
                double total = c.getDouble(0); double paid = c.getDouble(1) + amount;
                ContentValues cv = new ContentValues(); cv.put("paid", paid); cv.put("updatedAt", System.currentTimeMillis());
                cv.put("status", paid >= total ? "PAID" : "PARTIAL");
                db.update("debts", cv, "id=?", new String[]{String.valueOf(debtId)});
            }
        }
    }

    public double getOpenDebtsTotal() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COALESCE(SUM(amount-paid),0) FROM debts WHERE status!='PAID'", null)) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    public double getTodaySpent() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
        long start = cal.getTimeInMillis();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE affectsBudget=1 AND status='CONFIRMED' AND dateMillis>=?", new String[]{String.valueOf(start)})) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    public int getMonthlyExpenseCount() {
        long start = monthStart();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM transactions WHERE affectsBudget=1 AND status='CONFIRMED' AND dateMillis>=?", new String[]{String.valueOf(start)})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public double getPendingTotal() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE status LIKE 'PENDING%'", null)) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    public List<CatTotal> getSpendingByCategory(int limit) {
        long start = monthStart();
        List<CatTotal> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COALESCE(category,'عام') AS cat, COALESCE(SUM(amount),0) AS total FROM transactions WHERE affectsBudget=1 AND status='CONFIRMED' AND dateMillis>=? GROUP BY category ORDER BY total DESC LIMIT " + limit, new String[]{String.valueOf(start)})) {
            while (c.moveToNext()) {
                CatTotal ct = new CatTotal();
                ct.category = c.getString(0) == null ? "عام" : c.getString(0);
                ct.total = c.getDouble(1);
                list.add(ct);
            }
        }
        return list;
    }

    private long monthStart() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private String guessCategory(String text) {
        String t = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if (t.contains("google") || t.contains("netflix") || t.contains("apple")) return "اشتراكات/أونلاين";
        if (t.contains("مطعم") || t.contains("raghif") || t.contains("قهوة") || t.contains("كوفي")) return "أكل ومشروبات";
        if (t.contains("بنزين") || t.contains("وقود")) return "مواصلات";
        if (t.contains("حوالة")) return "تحويلات";
        return "عام";
    }

    public static String money(double v) { return String.format(Locale.US, "%.2f SAR", v); }
    public static String date(long ms) { return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(ms); }

    public static class CatTotal {
        public String category;
        public double total;
    }

    public static class Tx {
        public long id; public String type; public String status; public double amount; public String title; public String merchant;
        public String category; public String raw; public long dateMillis; public String card; public String extra; public int affectsBudget;
        static Tx from(Cursor c) {
            Tx t = new Tx();
            t.id = c.getLong(c.getColumnIndexOrThrow("id"));
            t.type = c.getString(c.getColumnIndexOrThrow("type"));
            t.status = c.getString(c.getColumnIndexOrThrow("status"));
            t.amount = c.getDouble(c.getColumnIndexOrThrow("amount"));
            t.title = c.getString(c.getColumnIndexOrThrow("title"));
            t.merchant = c.getString(c.getColumnIndexOrThrow("merchant"));
            t.category = c.getString(c.getColumnIndexOrThrow("category"));
            t.raw = c.getString(c.getColumnIndexOrThrow("raw"));
            t.dateMillis = c.getLong(c.getColumnIndexOrThrow("dateMillis"));
            t.card = c.getString(c.getColumnIndexOrThrow("card"));
            t.extra = c.getString(c.getColumnIndexOrThrow("extra"));
            t.affectsBudget = c.getInt(c.getColumnIndexOrThrow("affectsBudget"));
            return t;
        }
    }

    public static class Debt {
        public long id; public String name; public double amount; public double paid; public String whatsapp; public String facebook; public String notes; public String status;
        static Debt from(Cursor c) {
            Debt d = new Debt();
            d.id = c.getLong(c.getColumnIndexOrThrow("id"));
            d.name = c.getString(c.getColumnIndexOrThrow("name"));
            d.amount = c.getDouble(c.getColumnIndexOrThrow("amount"));
            d.paid = c.getDouble(c.getColumnIndexOrThrow("paid"));
            d.whatsapp = c.getString(c.getColumnIndexOrThrow("whatsapp"));
            d.facebook = c.getString(c.getColumnIndexOrThrow("facebook"));
            d.notes = c.getString(c.getColumnIndexOrThrow("notes"));
            d.status = c.getString(c.getColumnIndexOrThrow("status"));
            return d;
        }
    }
}
