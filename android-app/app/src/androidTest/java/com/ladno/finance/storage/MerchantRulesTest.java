package com.ladno.finance.storage;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.ladno.finance.core.ContractException;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import static com.ladno.finance.storage.LedgerRuntimeFixtures.*;
import static org.junit.Assert.*;

/** Dictionary guess on capture, and learning from the user's category change. Run on its own. */
@RunWith(AndroidJUnit4.class)
public final class MerchantRulesTest {
    @Test public void guessThenLearnFromUserChoice() throws Exception {
        LedgerRuntimeFixtures f = new LedgerRuntimeFixtures("merchant-rules");
        try { f.store.execute("settings", object("primaryCurrency", "KZT", "zoneId", "Asia/Almaty", "datePolicy", "POST_TIME_IN_ZONE")); }
        catch (ContractException alreadyInitialized) { }
        f.store.execute("saveSources", object("packages", new JSONArray().put(BANK)));
        String run = Long.toString(System.nanoTime());
        String merchant = token("merchant-" + run), other = token("other-" + run);
        String products = categoryId(f, "Продукты"), cafe = categoryId(f, "Кафе и рестораны");
        long base = System.nanoTime() % 900000 + 100000;
        String a1 = base + ".11", a2 = base + ".22", a3 = base + ".33";

        JSONObject guessed = f.store.ingestCandidate(source("notification", "a-" + run, "a-rev-" + run, null, null),
            candidate(a1, "2031-04-01"), merchant, "Продукты");
        assertEquals("posted", guessed.getString("outcome"));
        JSONObject record = guessed.getJSONObject("record");
        assertEquals(products, record.getString("categoryId"));

        // An earlier uncategorised purchase at the same merchant (no dictionary guess)...
        String a0 = base + ".44";
        JSONObject earlier = f.store.ingestCandidate(source("notification", "z-" + run, "z-rev-" + run, null, null),
            candidate(a0, "2031-04-04"), merchant, null);
        // (the existing rule-less merchant has no rule yet, so the dictionary-less push stays uncategorised)
        assertTrue(earlier.getJSONObject("record").isNull("categoryId"));
        // The user moves it to "Кафе": the next purchase at the same merchant follows the user.
        f.store.execute("saveTransaction", transaction(record.getString("id"), record.getLong("revision"), "expense",
            "2031-04-01", a1, "KZT", cafe, ""));
        JSONObject learned = f.store.ingestCandidate(source("notification", "b-" + run, "b-rev-" + run, null, null),
            candidate(a2, "2031-04-02"), merchant, "Продукты");
        assertEquals(cafe, learned.getJSONObject("record").getString("categoryId"));
        // ...and the earlier uncategorised one was filled in by the new rule too.
        JSONArray april = f.store.state("2031-04", "KZT").getJSONArray("records");
        for (int i = 0; i < april.length(); i++)
            if (april.getJSONObject(i).getString("id").equals(earlier.getJSONObject("record").getString("id")))
                assertEquals(cafe, april.getJSONObject(i).getString("categoryId"));

        JSONObject unrelated = f.store.ingestCandidate(source("notification", "c-" + run, "c-rev-" + run, null, null),
            candidate(a3, "2031-04-03"), other, null);
        assertTrue(unrelated.getJSONObject("record").isNull("categoryId"));
    }

    private static String categoryId(LedgerRuntimeFixtures f, String name) throws Exception {
        JSONArray categories = f.store.state("2031-04", "KZT").getJSONArray("categories");
        for (int i = 0; i < categories.length(); i++) {
            JSONObject category = categories.getJSONObject(i);
            if (name.equals(category.getString("name")) && "expense".equals(category.getString("kind"))) return category.getString("id");
        }
        throw new AssertionError("missing starter category " + name);
    }
}
