package com.ladno.finance;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.ladno.finance.core.ContractException;
import com.ladno.finance.storage.LedgerStore;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** End to end on Android: a Webkassa (consumer.wofd.kz) QR payload becomes a posted expense. Run on its own. */
@RunWith(AndroidJUnit4.class)
public final class QrPayloadRuntimeTest {
    @Test public void webkassaReceiptIsPostedAsExpense() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        LedgerStore store = LedgerStore.get(context);
        try {
            JSONObject settings = new JSONObject().put("primaryCurrency", "KZT").put("zoneId", "Asia/Almaty").put("datePolicy", "POST_TIME_IN_ZONE");
            store.execute("settings", settings);
        } catch (ContractException alreadyInitialized) { }
        long unique = System.nanoTime() % 9_000_000_000L + 1_000_000_000L;
        String amount = (System.nanoTime() % 90000 + 10000) + ".00";
        String payload = "http://consumer.wofd.kz?i=" + unique + "&f=620504456256&s=" + amount + "&t=20330126T130759";
        NativeRuntime runtime = NativeRuntime.get(context);
        runtime.processQr("00000000-0000-4000-8000-000000000000", payload);
        JSONObject found = null;
        for (int attempt = 0; attempt < 60 && found == null; attempt++) {
            Thread.sleep(500);
            JSONArray records = store.state("2033-01", "KZT").getJSONArray("records");
            for (int i = 0; i < records.length(); i++)
                if (amount.equals(records.getJSONObject(i).getString("amount"))) found = records.getJSONObject(i);
        }
        assertNotNull("QR receipt was not recorded", found);
        assertEquals("expense", found.getString("kind"));
        assertEquals("receipt", found.getString("source"));
        assertEquals("2033-01-26", found.getString("date"));
    }
}
