package com.ladno.finance.core;

// Same cases as the JVM CategorizerTest, on the Android regex engine (it differs from the JVM one).

import org.junit.Test;
import static org.junit.Assert.*;

@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4.class)
public class CategorizerRuntimeTest {
    @Test public void commonKazakhstanMerchantsAndItems() {
        assertEquals("Продукты", Categorizer.guessExpense("Покупка 4 500 ₸ MAGNUM CASH&CARRY"));
        assertEquals("Продукты", Categorizer.guessExpense("ТОО Small\nМолоко 2.5% 1л\nХлеб"));
        assertEquals("Кафе и рестораны", Categorizer.guessExpense("-3 200 ₸ GLOVO"));
        assertEquals("Транспорт", Categorizer.guessExpense("Оплата Yandex Go 1 150 ₸"));
        assertEquals("Транспорт", Categorizer.guessExpense("АЗС Helios АИ-92"));
        assertEquals("Здоровье", Categorizer.guessExpense("Аптека Европа\nПарацетамол таблетки"));
        assertEquals("Коммунальные услуги", Categorizer.guessExpense("Оплата Beeline 3 000 ₸"));
        assertEquals("Подписки", Categorizer.guessExpense("NETFLIX.COM 4 990 ₸"));
        assertEquals("Покупки", Categorizer.guessExpense("Kaspi Магазин 12 000 ₸"));
    }

    @Test public void unknownTextAndTransfersToPeopleStayUncategorised() {
        assertNull(Categorizer.guessExpense("Перевод -5 000 ₸ Айгерим С."));
        assertNull(Categorizer.guessExpense("ИП Жумабеков"));
        assertNull(Categorizer.guessExpense(""));
        assertNull(Categorizer.guessExpense(null));
    }

    @Test public void merchantKeyIgnoresAmountsDatesAndServiceWords() {
        String a = Categorizer.merchantKey("Halyk\nПокупка 4 500,00 ₸ ИП Арман 12.11.2026 Доступно 150 000 ₸");
        String b = Categorizer.merchantKey("Halyk\nПокупка 900 ₸ ИП АРМАН 13.11.2026 Доступно 149 100 ₸");
        assertNotNull(a);
        assertEquals(a, b);
        assertNotEquals(a, Categorizer.merchantKey("Halyk\nПокупка 900 ₸ ИП Болат"));
        assertNull(Categorizer.merchantKey("Покупка 900 ₸"));
    }

    @Test public void merchantLabelKeepsOnlyTheShopName() {
        assertEquals("ИП Арман", Categorizer.merchantLabel("Halyk\nПокупка 4 500,00 ₸ ИП Арман 12.11.2026 Доступно: 150 000 ₸"));
        assertEquals("MAGNUM CASH&CARRY", Categorizer.merchantLabel("Samsung Wallet\n₸1,500.00 MAGNUM CASH&CARRY"));
        assertEquals("Айгерим С.", Categorizer.merchantLabel("Перевод -5 000 ₸ Айгерим С."));
        assertNull(Categorizer.merchantLabel("Покупка 900 ₸ карта *1234"));
    }
}
