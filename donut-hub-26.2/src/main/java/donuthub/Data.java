package donuthub;

import java.nio.file.*;
import java.security.SecureRandom;
import java.util.*;
import java.util.regex.*;
import net.fabricmc.loader.api.FabricLoader;

final class Data {
    // ---- saved ----
    static double income, spent;
    static int width = 360, height = 230;

    // ---- giveaway ----
    static final String[] GAMES = {"Musical Chairs", "Red Light Green Light", "Horse Race"};
    static final List<String> players = new ArrayList<>(), order = new ArrayList<>();
    static int game, ticks;
    static boolean running;

    // ---- auction ----
    static String item = "", value = "", minBid = "";
    static boolean auctionOpen;
    static final Map<String, Double> bids = new LinkedHashMap<>();

    static final int ROUND = 40; // ticks per elimination

    static void start() {
        if (players.size() < 2) return;
        order.clear();
        order.addAll(players);
        // Elimination order; the last name wins. Every player has the same chance.
        Collections.shuffle(order, new SecureRandom());
        ticks = 0;
        running = true;
    }

    static void tick() {
        if (running && ++ticks >= ROUND * (order.size() - 1)) running = false;
    }

    static int eliminated() {
        return order.isEmpty() ? 0 : Math.min(ticks / ROUND, order.size() - 1);
    }

    static String winner() {
        return order.isEmpty() || running ? null : order.get(order.size() - 1);
    }

    static void addPlayer(String name) {
        name = name.trim();
        if (!running && name.matches("\\.?\\w{2,16}") && !players.contains(name)) {
            players.add(name);
            order.clear();
        }
    }

    static double parse(String s) {
        try {
            s = s.trim().toUpperCase().replace("$", "").replace(",", "");
            if (s.isEmpty()) return 0;
            int i = "KMBT".indexOf(s.charAt(s.length() - 1));
            if (i >= 0) s = s.substring(0, s.length() - 1);
            double v = Double.parseDouble(s) * (i < 0 ? 1 : Math.pow(1000, i + 1));
            return Double.isFinite(v) && v > 0 ? v : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static String money(double v) {
        String sign = v < 0 ? "-" : "";
        v = Math.abs(v);
        int i = 0;
        while (v >= 1000 && i < 4) { v /= 1000; i++; }
        String n = String.format(Locale.US, "%.2f", v).replaceAll("\\.?0+$", "");
        return sign + "$" + n + new String[]{"", "K", "M", "B", "T"}[i];
    }

    private static final String NAME = "(\\.?\\w{2,16})", AMOUNT = "\\$([\\d.,]+[KMBT]?)";
    private static final Pattern RECEIVED = Pattern.compile("^" + NAME + " paid you " + AMOUNT);
    private static final Pattern SENT = Pattern.compile("^You paid " + NAME + " " + AMOUNT);
    private static final Pattern SOLD = Pattern.compile("^" + NAME + " bought your .+ for " + AMOUNT);
    private static final Pattern BOUGHT = Pattern.compile("^You bought .+ for " + AMOUNT);

    static void onMessage(String text) {
        Matcher m;
        if ((m = RECEIVED.matcher(text)).find()) {
            double a = parse(m.group(2));
            income += a;
            if (auctionOpen) bids.merge(m.group(1), a, Double::sum);
        } else if ((m = SENT.matcher(text)).find()) {
            spent += parse(m.group(2));
        } else if ((m = SOLD.matcher(text)).find()) {
            income += parse(m.group(2));
        } else if ((m = BOUGHT.matcher(text)).find()) {
            spent += parse(m.group(1));
        } else return;
        save();
    }

    static String leader() {
        double min = parse(minBid);
        return bids.entrySet().stream().filter(e -> e.getValue() >= min)
                .max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("donuthub.txt");
    }

    static void save() {
        try {
            Files.writeString(file(), income + "\n" + spent + "\n" + width + "\n" + height);
        } catch (Exception ignored) { }
    }

    static void load() {
        try {
            List<String> l = Files.readAllLines(file());
            income = Double.parseDouble(l.get(0));
            spent = Double.parseDouble(l.get(1));
            width = Integer.parseInt(l.get(2));
            height = Integer.parseInt(l.get(3));
        } catch (Exception ignored) { }
    }
}
