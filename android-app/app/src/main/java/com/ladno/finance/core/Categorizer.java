package com.ladno.finance.core;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Offline category guess for Kazakhstan merchants and receipt items. Returns one of the
 * starter category names, or null. The user's own merchant rules always win over this.
 */
public final class Categorizer {
    private static final Map<String, Pattern> EXPENSE = new LinkedHashMap<>();
    static {
        // Order matters: specific merchants first, broad words last.
        rule("Кафе и рестораны", "glovo", "wolt", "chocofood", "яндекс[ .]?ед", "yandex[ .]?(?:eats|food)", "кафе", "cafe",
            "coffee", "кофе", "кофейн", "ресторан", "restaurant", "бар\\b", "\\bbar\\b", "пицц", "pizza", "суши", "sushi",
            "burger", "бургер", "kfc", "mcdonald", "макдоналдс", "hardee", "starbucks", "del papa", "salam bro",
            "шаурм", "донер", "doner", "lavash", "столов", "canteen", "чайхан", "bakery", "пекарн", "coffeedelia");
        rule("Продукты", "magnum", "магнум", "small\\b", "смолл", "galmart", "гальмарт", "anvar", "анвар", "metro",
            "ramstore", "рамстор", "арзан", "arzan", "toimart", "той март", "spar\\b", "interfood", "dostyk market",
            "супермаркет", "supermarket", "гипермаркет", "минимаркет", "minimarket", "маркет\\b", "market\\b",
            "продукт", "grocery", "азық", "дүкен", "airba fresh", "arbuz", "арбуз\\.kz",
            "молок", "хлеб", "яйц", "сыр\\b", "мяс", "курин", "колбас", "фрукт", "овощ", "банан", "яблок",
            "картоф", "сахар", "масло", "кефир", "йогурт", "творог", "крупа", "макарон", "вода\\b", "сок\\b");
        rule("Транспорт", "yandex[ .]?go", "яндекс[ .]?go", "яндекс[ .]?такси", "uber", "indriver", "indrive",
            "такси", "taxi", "onay", "онай", "автобус", "метро\\b", "avtobys", "азс", "заправк", "petrol",
            "helios", "гелиос", "sinooil", "qazaq oil", "kazmunaygas", "казмунайгаз", "kmg", "gazprom", "lukoil",
            "бензин", "аи-9", "дизел", "парковк", "parking", "автомойк", "car wash", "шиномонтаж",
            "air astana", "fly arystan", "scat", "aviata", "chocotravel", "жд\\b", "temir zholy", "темір жол");
        rule("Здоровье", "аптек", "apteka", "pharm", "дәріхана", "europharma", "биосфер", "sadyhan", "садыхан",
            "клиник", "clinic", "медицин", "medical", "стомат", "dental", "invivo", "инвиво", "olymp\\b", "олимп\\b",
            "лаборатор", "анализ", "таблет", "лекарств", "витамин", "мазь", "капли", "сироп", "бинт");
        rule("Коммунальные услуги", "алсеко", "alseco", "astana[- ]?ercc", "ерц", "энергосбыт", "energosbyt",
            "водоканал", "su arnasy", "горгаз", "qazaqgaz", "казтрансгаз", "тепло", "жкх", "ксж", "osi\\b", "оси\\b",
            "коммунал", "электроэнерг", "свет за", "газ за", "kazakhtelecom", "казахтелеком", "beeline", "билайн",
            "kcell", "\\bactiv\\b", "\\bактив\\b", "tele2", "теле2", "altel", "алтел", "мобильн", "интернет", "megaline");
        rule("Подписки", "netflix", "spotify", "apple\\.com", "itunes", "google play", "youtube", "yandex[ .]?plus",
            "яндекс[ .]?плюс", "kinopoisk", "кинопоиск", "ivi\\b", "okko", "megogo", "steam", "playstation",
            "xbox", "chatgpt", "openai", "anthropic", "claude", "icloud", "подписк", "subscription");
        rule("Развлечения", "кинотеатр", "cinema", "kinopark", "кинопарк", "chaplin", "чаплин", "театр",
            "концерт", "ticketon", "kassir", "боулинг", "bowling", "караоке", "квест", "аквапарк", "парк развлеч",
            "игров", "game");
        rule("Образование", "курс", "course", "школ", "school", "универс", "university", "колледж", "обучен",
            "учеб", "книг", "book", "меломан", "meloman", "marwin", "марвин", "udemy", "coursera", "skillbox");
        rule("Дом", "leroy", "леруа", "ikea", "икеа", "hoff", "хофф", "mebel", "мебел", "строймаркет",
            "стройматериал", "хозтовар", "хоз\\.?\\s?товар", "fix price", "fixprice", "фикс прайс", "посуд",
            "моющ", "порош", "туалетн", "бытов", "сантех");
        rule("Покупки", "kaspi magazin", "каспи магазин", "kaspi\\.kz shop", "wildberries", "вайлдберриз",
            "ozon", "озон", "lamoda", "aliexpress", "алиэкспресс", "temu", "sulpak", "сулпак", "technodom",
            "технодом", "mechta", "мечта", "alser", "алсер", "zara", "h&m", "lc waikiki", "defacto", "adidas",
            "nike", "одежд", "обув", "магазин", "shop", "store", "mall", "молл", "трц");
    }

    private static final String EDGE = "(?:(?<=[\\p{L}\\p{N}])(?![\\p{L}\\p{N}])|(?<![\\p{L}\\p{N}])(?=[\\p{L}\\p{N}]))";

    private Categorizer() { }

    private static void rule(String category, String... keywords) {
        // Android's regex engine has no UNICODE_CHARACTER_CLASS flag and its \\b is ASCII-only for
        // Cyrillic, so word edges are spelled out with Unicode letter/digit look-arounds.
        StringBuilder pattern = new StringBuilder("(?iu)(?:");
        for (int i = 0; i < keywords.length; i++) {
            if (i > 0) pattern.append('|');
            pattern.append(keywords[i].replace("\\b", EDGE));
        }
        EXPENSE.put(category, Pattern.compile(pattern.append(')').toString()));
    }

    /** Expense category guess from merchant/receipt text, or null when nothing is recognised. */
    public static String guessExpense(String text) {
        if (text == null || text.isEmpty()) return null;
        String value = normalize(text);
        for (Map.Entry<String, Pattern> entry : EXPENSE.entrySet())
            if (entry.getValue().matcher(value).find()) return entry.getKey();
        return null;
    }

    private static final Pattern SERVICE_WORDS = Pattern.compile("(?iu)(?<![\\p{L}])(?:"
        + "покупка|оплата|оплачено|списание|списано|платеж|платёж|перевод|переводы|пополнение|поступление|зачисление|"
        + "зачислено|поступило|успешно|успешная|операция|баланс|доступно|остаток|карта|карты|картой|счет|счёт|"
        + "kaspi|gold|halyk|freedom|bank|банк|homebank|samsung|wallet|pay|google|visa|mastercard|вы|вам|от|на|в|по|с|за|для|"
        + "kzt|тг|тенге|теңге|purchase|payment|paid|debited|credited|received|card|balance|available|"
        + "төлем|сатып|алу|аударым|толықтыру|түсті|қалдық)(?![\\p{L}])");

    /**
     * Stable merchant/counterparty key from a bank push: digits, money, dates, card masks and
     * service words are removed so the same shop yields the same key. Null when nothing remains.
     */
    public static String merchantKey(String text) {
        if (text == null) return null;
        String value = normalize(text);
        value = value.replaceAll("[0-9]+", " ");
        value = SERVICE_WORDS.matcher(value).replaceAll(" ");
        value = value.replaceAll("[^\\p{L}&]+", " ").replaceAll("\\s+", " ").trim();
        if (value.replace(" ", "").length() < 3) return null;
        return value.length() > 120 ? value.substring(0, 120) : value;
    }

    /**
     * Human-readable shop/counterparty name from a bank push, e.g. "ИП Арман" or "MAGNUM CASH&CARRY":
     * every word with digits, money, dates, card masks or service words is dropped. Null if none.
     */
    public static String merchantLabel(String text) {
        if (text == null) return null;
        StringBuilder out = new StringBuilder();
        for (String raw : Normalizer.normalize(text, Normalizer.Form.NFKC).split("[\\s\\u00a0\\u202f]+")) {
            String word = raw.replaceAll("^[^\\p{L}\\p{N}&]+|[^\\p{L}\\p{N}&.]+$", "").replaceAll("\\.+$", "");
            if (word.isEmpty() || word.matches(".*[0-9].*") || !word.matches(".*\\p{L}.*")) continue;
            boolean initial = word.matches("\\p{Lu}") && raw.matches(".*\\p{Lu}\\.[^\\p{L}]*");
            if (initial) word = word + ".";
            else if (SERVICE_WORDS.matcher(normalize(word)).matches()) continue;
            if (out.length() + word.length() + 1 > 60) break;
            if (out.length() > 0) out.append(' ');
            out.append(word);
        }
        return out.length() < 3 ? null : out.toString();
    }

    static String normalize(String text) {
        String value = Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(new Locale("ru"));
        return value.replace('ё', 'е');
    }
}
