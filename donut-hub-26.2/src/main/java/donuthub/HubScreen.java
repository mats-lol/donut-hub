package donuthub;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class HubScreen extends Screen {
    private static final int BG = 0xF0141621, CARD = 0xFF1E2130, PINK = 0xFFFF6FB5,
            WHITE = 0xFFFFFFFF, GREY = 0xFF8A8FA8, GREEN = 0xFF4ADE80, RED = 0xFFF87171, GOLD = 0xFFFACC15;
    private static int tab;
    private static String nameText = "", manual = "";
    private int x, y, w, h, shown;

    public HubScreen() { super(Component.literal("Donut Hub")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        w = Math.max(300, Math.min(Data.width, width - 10));
        h = Math.max(200, Math.min(Data.height, height - 10));
        x = (width - w) / 2;
        y = (height - h) / 2;
        String[] tabs = {"Giveaway", "Auction", "Live Profit"};
        for (int i = 0; i < 3; i++) {
            int t = i;
            button((tab == i ? "> " : "") + tabs[i], x + 8 + i * 74, y + 24, 72, () -> tab = t);
        }
        button("W-", x + w - 92, y + 4, 20, () -> resizeWindow(-20, 0));
        button("W+", x + w - 70, y + 4, 20, () -> resizeWindow(20, 0));
        button("H-", x + w - 48, y + 4, 20, () -> resizeWindow(0, -20));
        button("H+", x + w - 26, y + 4, 20, () -> resizeWindow(0, 20));

        if (tab == 0) {
            button("Game: " + Data.GAMES[Data.game], x + 8, y + 48, 160, () -> {
                if (!Data.running) { Data.game = (Data.game + 1) % 3; Data.order.clear(); }
            });
            box(x + 8, y + 72, 110, "Player name", nameText, s -> nameText = s);
            button("Add", x + 122, y + 72, 46, () -> { Data.addPlayer(nameText); nameText = ""; });
            button("Start", x + 8, y + h - 26, 60, Data::start);
            button("Clear", x + 72, y + h - 26, 60, () -> {
                if (!Data.running) { Data.players.clear(); Data.order.clear(); }
            });
            button("Copy winner", x + 136, y + h - 26, 90, () -> {
                if (Data.winner() != null) copy("The winner of the giveaway is " + Data.winner() + "! GG!");
            });
        } else if (tab == 1) {
            int f = (w - 28) / 3;
            box(x + 8, y + 60, f, "Item name", Data.item, s -> Data.item = s);
            box(x + 14 + f, y + 60, f, "e.g. 25M", Data.value, s -> Data.value = s);
            box(x + 20 + f * 2, y + 60, f, "e.g. 1M", Data.minBid, s -> Data.minBid = s);
            button(Data.auctionOpen ? "Stop auction" : "Start auction", x + 8, y + h - 26, 90,
                    () -> Data.auctionOpen = !Data.auctionOpen);
            button("Clear", x + 102, y + h - 26, 50, () -> { if (!Data.auctionOpen) Data.bids.clear(); });
            // Copies one refund command at a time; you send it yourself
            button("Copy next refund", x + 156, y + h - 26, 110, () -> {
                if (Data.auctionOpen) return;
                String lead = Data.leader();
                for (var e : Data.bids.entrySet()) {
                    if (e.getKey().equals(lead)) continue;
                    copy("/pay " + e.getKey() + " " + Math.round(e.getValue()));
                    Data.bids.remove(e.getKey());
                    break;
                }
            });
        } else {
            box(x + 8, y + h - 26, 90, "Amount", manual, s -> manual = s);
            button("+ Income", x + 102, y + h - 26, 60, () -> { Data.income += Data.parse(manual); Data.save(); });
            button("+ Expense", x + 166, y + h - 26, 66, () -> { Data.spent += Data.parse(manual); Data.save(); });
            button("Reset", x + 236, y + h - 26, 50, () -> { Data.income = Data.spent = 0; Data.save(); });
        }
        shown = state();
    }

    private void resizeWindow(int dw, int dh) {
        Data.width = w + dw;
        Data.height = h + dh;
        Data.save();
    }

    private void button(String label, int bx, int by, int bw, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            action.run();
            rebuildWidgets();
        }).bounds(bx, by, bw, 20).build());
    }

    private void box(int bx, int by, int bw, String hint, String text, Consumer<String> save) {
        EditBox e = new EditBox(font, bx, by, bw, 20, Component.literal(hint));
        e.setHint(Component.literal(hint));
        e.setValue(text);
        e.setResponder(save);
        addRenderableWidget(e);
    }

    private int state() { return Data.auctionOpen ? 1 : 0; }

    private void copy(String s) { minecraft.keyboardHandler.setClipboard(s); }

    private void text(GuiGraphicsExtractor g, String s, int tx, int ty, int color) {
        g.text(font, s, tx, ty, color, true);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, PINK);
        g.fill(x, y, x + w, y + h, BG);
        g.fill(x, y, x + w, y + 3, PINK);
        g.fill(x + 6, y + 46, x + w - 6, y + h - 30, CARD);
        super.extractRenderState(g, mx, my, delta);
        text(g, "DONUT HUB", x + 8, y + 10, PINK);
        if (tab == 0) giveaway(g);
        else if (tab == 1) auction(g);
        else profit(g);
    }

    private void giveaway(GuiGraphicsExtractor g) {
        int left = x + 176, top = y + 52, bottom = y + h - 34;
        int out = Data.eliminated();
        List<String> list = Data.order.isEmpty() ? Data.players : Data.players;
        String status = Data.players.size() + " players";
        boolean red = Data.running && Data.ticks % Data.ROUND >= Data.ROUND / 2;
        if (Data.running) status = switch (Data.game) {
            case 0 -> red ? "Music stopped! Grab a chair!" : "Music playing...";
            case 1 -> red ? "RED LIGHT!" : "GREEN LIGHT!";
            default -> "The horses are racing!";
        };
        text(g, status, left, top, red ? RED : GREEN);
        if (Data.winner() != null) text(g, "WINNER: " + Data.winner(), x + 8, y + 100, GOLD);
        else if (Data.running && Data.game == 0)
            text(g, "Chairs: " + (Data.order.size() - out - 1), x + 8, y + 100, WHITE);

        int rows = Math.max(1, (bottom - top - 14) / 12);
        // While running, show only the players still in the game
        if (!Data.order.isEmpty()) {
            list = new ArrayList<>(Data.players);
            list.removeAll(Data.order.subList(0, out));
        }
        for (int i = 0; i < Math.min(rows, list.size()); i++) {
            String p = list.get(i);
            int py = top + 14 + i * 12;
            text(g, p, left, py, p.equals(Data.winner()) ? GOLD : WHITE);
            if (Data.game > 0 && !Data.order.isEmpty()) {
                // Track: the winner is the only one who reaches the finish
                int start = left + 90, end = x + w - 14;
                float done = Math.min(1f, Data.ticks / (float) (Data.ROUND * (Data.order.size() - 1)));
                float pace = p.equals(Data.order.get(Data.order.size() - 1)) ? 1f
                        : 0.75f + Math.floorMod(p.hashCode() + Data.ticks / 10, 20) / 100f;
                int pos = start + (int) ((end - start) * done * pace);
                g.fill(start, py + 3, end, py + 5, GREY);
                g.fill(pos - 3, py, pos + 3, py + 8, PINK);
            }
        }
        if (list.size() > rows) text(g, "+" + (list.size() - rows), x + w - 30, top, GREY);
    }

    private void auction(GuiGraphicsExtractor g) {
        int f = (w - 28) / 3;
        text(g, "Item", x + 8, y + 49, GREY);
        text(g, "Value ($)", x + 14 + f, y + 49, GREY);
        text(g, "Minimum bid ($)", x + 20 + f * 2, y + 49, GREY);
        String lead = Data.leader();
        text(g, (Data.auctionOpen ? "LIVE" : "CLOSED") + "  Value: " + Data.money(Data.parse(Data.value))
                + "  Min: " + Data.money(Data.parse(Data.minBid)), x + 10, y + 85, Data.auctionOpen ? GREEN : GREY);
        text(g, lead == null ? "No valid bid yet"
                : (Data.auctionOpen ? "Leading: " : "Winner: ") + lead, x + 10, y + 97, GOLD);
        int py = y + 112;
        var sorted = Data.bids.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed()).toList();
        for (var e : sorted) {
            if (py > y + h - 42) break;
            boolean low = e.getValue() < Data.parse(Data.minBid);
            text(g, e.getKey() + "  paid " + Data.money(e.getValue()) + (low ? "  (below minimum)" : ""),
                    x + 10, py, low ? RED : WHITE);
            py += 11;
        }
    }

    private void profit(GuiGraphicsExtractor g) {
        double p = Data.income - Data.spent;
        text(g, "Income:   " + Data.money(Data.income), x + 16, y + 60, GREEN);
        text(g, "Expenses: " + Data.money(Data.spent), x + 16, y + 76, RED);
        text(g, "LIVE PROFIT", x + 16, y + 102, GREY);
        text(g, Data.money(p), x + 16, y + 116, p >= 0 ? GREEN : RED);
    }
}
