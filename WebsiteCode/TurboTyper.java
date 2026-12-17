import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Turbo Typer - Java Swing port of the HTML/JS game.
 * Race four computer drivers. A wrong key stalls your engine; keep missing and the stall gets longer.
 *
 * Compile:  javac TurboTyper.java
 * Run:      java TurboTyper
 *
 * Note: the online "Race friends" mode of the web version uses PeerJS/WebRTC in the browser
 * and is not part of this desktop port.
 */
public class TurboTyper {

    /* ---------- settings ---------- */
    static final int[] DURATIONS = {30, 60, 300, 600};
    static final String[] DUR_LABELS = {"30 seconds", "1 minute", "5 minutes", "10 minutes"};
    static final String[] DIFFS = {"easy", "medium", "hard"};
    static final String[] DIFF_LABELS = {"Easy, cars about 30 WPM", "Medium, cars about 45 WPM", "Hard, cars about 65 WPM"};
    static final int[] BOT_WPM = {30, 45, 65};

    static final String[] BOTS = {"Turbo", "Blaze", "Nitro", "Viper", "Bolt"};
    static final Color[] COLORS = {
        new Color(0xe4572e), new Color(0x1f6fd1), new Color(0xe8b400), new Color(0x1a9c8a), new Color(0x8a94a6),
        new Color(0xc2307a), new Color(0x4f9d2d), new Color(0xd97b1d), new Color(0x2a3d8f), new Color(0xa3472c)};
    static final String[] NUMS = {"7", "14", "27", "33", "44", "55", "63", "77", "88", "99"};

    /* palette (light theme from the web version) */
    static final Color BG = new Color(0xdcebf3), INK = new Color(0x0f2a4a), ACCENT = new Color(0xf26a1b),
        ON_ACCENT = new Color(0x1c1206), CARD = new Color(0xfffdf9), MUTED = new Color(0x4d6279),
        BAD = new Color(0xc8321e), GOOD = new Color(0x15784a), ROAD = new Color(0x2f3b4b), PANEL = new Color(0x0f2a4a),
        PANEL_INK = new Color(0xeef5fa), LINE = new Color(15, 42, 74, 50);

    static final int W = 900, H = 790, MX = 30;
    static final Random R = new Random();

    /* ====================== text generation ====================== */
    static final String[] EASY = ("the and run fast car road race time hand key type fox dog sun blue red light wind jump over near far good best win play "
        + "home day night step move turn stop start line lap wheel speed flag track team big small quick slow wave fire ring drive ride point "
        + "word text cloud rain tree stone river fish bird gold hill lake sand wood ball door book cake moon star ship tent").split(" ");

    // order: adj, noun, transitive verb, intransitive verb, adverb
    static final int ADJ = 0, NOUN = 1, TV = 2, IV = 3, ADV = 4;
    static final String[][] MED = {
        "quick calm bright steady brave clever quiet heavy gentle sharp young golden narrow loud smooth patient cheerful".split(" "),
        "driver engine mountain river tiger keyboard window garden captain teacher bridge lantern farmer pilot harbor racer valley rocket market".split(" "),
        "followed crossed watched passed reached carried noticed repaired chased remembered studied".split(" "),
        "smiled waited stopped arrived laughed shouted vanished".split(" "),
        "carefully quickly quietly slowly bravely easily safely early".split(" ")};
    static final String[][] HARD = {
        "relentless treacherous meticulous enormous unpredictable ancient fragile magnificent stubborn exhausted".split(" "),
        "mechanic championship thunderstorm architect circuit sculptor expedition volcano apprentice laboratory".split(" "),
        "reconstructed investigated outmaneuvered documented rehearsed overtook".split(" "),
        "hesitated collapsed celebrated disappeared protested".split(" "),
        "relentlessly methodically unexpectedly gracefully reluctantly".split(" ")};

    static String rnd(String[] a) { return a[R.nextInt(a.length)]; }

    static String sentence(boolean hard) {
        String[][] w = hard ? HARD : MED;
        int k = R.nextInt(3);
        String s;
        if (!hard) {
            switch (k) {
                case 0:
                    s = "The " + rnd(w[ADJ]) + " " + rnd(w[NOUN]) + " " + rnd(w[TV]) + " the " + rnd(w[ADJ]) + " " + rnd(w[NOUN]) + " " + rnd(w[ADV]) + ".";
                    break;
                case 1:
                    s = "The " + rnd(w[NOUN]) + " " + rnd(w[IV]) + " " + rnd(w[ADV]) + " before the " + rnd(w[NOUN]) + " " + rnd(w[IV]) + ".";
                    break;
                default:
                    s = "Every " + rnd(w[NOUN]) + " " + rnd(w[TV]) + " a " + rnd(w[ADJ]) + " " + rnd(w[NOUN]) + ", and the " + rnd(w[NOUN]) + " " + rnd(w[IV]) + ".";
            }
        } else {
            switch (k) {
                case 0:
                    s = "On lap " + (2 + R.nextInt(98)) + ", the " + rnd(w[ADJ]) + " " + rnd(w[NOUN]) + " " + rnd(w[TV]) + " the " + rnd(w[ADJ]) + " " + rnd(w[NOUN]) + " " + rnd(w[ADV]) + ".";
                    break;
                case 1:
                    s = "\"" + rnd(w[ADJ]) + " " + rnd(w[NOUN]) + " " + rnd(w[IV]) + ",\" said the " + rnd(w[NOUN]) + "; nobody believed it.";
                    break;
                default:
                    s = (2 + R.nextInt(98)) + " " + rnd(w[NOUN]) + "s (all " + rnd(w[ADJ]) + ") " + rnd(w[TV]) + " the " + rnd(w[NOUN]) + ", then " + rnd(w[IV]) + ": " + (2 + R.nextInt(98)) + "% sure!";
            }
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static String makeText(String diff, int sec) {
        int need = Math.max(240, (int) Math.round(sec / 60.0 * 115 * 5)); // only a very fast typist reaches the end
        StringBuilder out = new StringBuilder();
        while (out.length() < need) {
            if (diff.equals("easy")) {
                for (int i = 0; i < 8; i++) { out.append(rnd(EASY)); out.append(i < 7 ? " " : ""); }
                out.append(" ");
            } else {
                out.append(sentence(diff.equals("hard"))).append(" ");
            }
        }
        return out.toString().trim();
    }

    /* ====================== model ====================== */
    static class Player {
        String name;
        boolean bot, fin, full;
        int place, err;
        double p, wpm, cps, seed;
        long stallUntil;
        Player(String name) { this.name = name; }
    }

    static String ordinal(int n) {
        String[] s = {"th", "st", "nd", "rd"};
        int v = n % 100;
        int idx = (v - 20) % 10;
        String suf = (idx >= 0 && idx < 4) ? s[idx] : (v < 4 ? s[v] : s[0]);
        return n + suf;
    }

    /* ====================== race panel ====================== */
    static class Race extends JPanel implements ActionListener, KeyListener {
        final Runnable onMenu;
        final javax.swing.Timer timer = new javax.swing.Timer(16, this);
        final JButton againBtn = new JButton("Race again");
        final JButton menuBtn = new JButton("Back to menu");

        String text = "", diff = "medium", note = "", title = "";
        boolean noteBad;
        final List<String> lines = new ArrayList<>();
        final List<Integer> starts = new ArrayList<>();
        final List<Player> players = new ArrayList<>();
        Player me;

        int pos, errors, streak, sec = 60;
        double stallSec;
        long startT, endT, durMs = 60000, lockUntil, flashUntil, lastBotT;
        boolean running, done, botsOn;

        Race(Runnable onMenu) {
            this.onMenu = onMenu;
            setPreferredSize(new Dimension(W, H));
            setLayout(null);
            setFocusable(true);
            addKeyListener(this);
            addMouseListener(new MouseAdapter() { public void mousePressed(MouseEvent e) { requestFocusInWindow(); } });

            againBtn.setBounds(MX + 22, 416 + 190 - 56, 150, 38);
            menuBtn.setBounds(MX + 22 + 162, 416 + 190 - 56, 170, 38);
            againBtn.setFocusable(false);
            menuBtn.setFocusable(false);
            againBtn.setBackground(ACCENT);
            againBtn.setForeground(ON_ACCENT);
            againBtn.setFont(againBtn.getFont().deriveFont(Font.BOLD, 14f));
            menuBtn.setFont(menuBtn.getFont().deriveFont(Font.BOLD, 14f));
            againBtn.setVisible(false);
            menuBtn.setVisible(false);
            againBtn.addActionListener(e -> start(me.name, sec, diff));
            menuBtn.addActionListener(e -> leave());
            add(againBtn);
            add(menuBtn);
        }

        /* ---------- lifecycle ---------- */
        void start(String name, int seconds, String difficulty) {
            sec = seconds;
            diff = difficulty;
            durMs = seconds * 1000L;
            int di = Arrays.asList(DIFFS).indexOf(difficulty);
            double base = BOT_WPM[Math.max(0, di)];

            List<String> names = new ArrayList<>(Arrays.asList(BOTS));
            Collections.shuffle(names, R);
            players.clear();
            me = new Player(name);
            players.add(me);
            for (int i = 0; i < 4; i++) {
                Player b = new Player(names.get(i));
                b.bot = true;
                b.cps = base * (0.75 + R.nextDouble() * 0.5) * 5 / 60;
                b.seed = R.nextDouble() * 9;
                players.add(b);
            }

            setText(makeText(diff, sec));
            pos = 0; errors = 0; streak = 0; stallSec = 0; startT = 0; endT = 0;
            lockUntil = 0; flashUntil = 0; done = false; running = true; botsOn = false;
            title = "";
            note = "Start typing to begin the race.";
            noteBad = false;
            againBtn.setVisible(false);
            menuBtn.setVisible(false);
            timer.start();
            requestFocusInWindow();
        }

        void leave() {
            timer.stop();
            running = false;
            botsOn = false;
            onMenu.run();
        }

        void setText(String t) {
            text = t;
            lines.clear();
            starts.clear();
            int i = 0;
            while (i < text.length()) {
                int j = i + 52;
                if (j < text.length()) {
                    int k = text.lastIndexOf(' ', j - 1);
                    if (k > i) j = k + 1;
                } else j = text.length();
                lines.add(text.substring(i, j));
                starts.add(i);
                i = j;
            }
        }

        /* ---------- typing engine ---------- */
        long now() { return System.currentTimeMillis(); }
        long elapsed() { return startT != 0 ? (done ? endT : now()) - startT : 0; }
        int wpm() { long e = elapsed(); return e > 1500 ? (int) Math.round(pos / 5.0 / (e / 60000.0)) : 0; }
        int acc() { int t = pos + errors; return t > 0 ? (int) Math.round(pos * 100.0 / t) : 100; }
        static String fmt(long ms) {
            long s = Math.max(0, (long) Math.ceil(ms / 1000.0));
            return (s / 60) + ":" + String.format("%02d", s % 60);
        }

        void typeChar(char ch) {
            boolean locked = now() < lockUntil;
            if (!running || locked || done) return;
            if (startT == 0) {            // first key: the cars start moving
                startT = now();
                botsOn = true;
                lastBotT = startT;
                note = "";
                noteBad = false;
            }
            if (ch == text.charAt(pos)) {
                pos++;
                streak = 0;
                if (pos >= text.length()) finish();
            } else {
                errors++;
                streak++;
                int ms = Math.min(2000, 700 + (streak - 1) * 300);   // repeated mistakes = longer stall
                lockUntil = now() + ms;
                flashUntil = now() + 350;
                stallSec += ms / 1000.0;
                note = "Wrong key. Engine stalled for " + String.format("%.1f", ms / 1000.0) + "s.";
                noteBad = true;
            }
        }

        void finish() {
            done = true; endT = now(); running = false; botsOn = false;
            showResult();
        }

        void timeUp() {
            done = true; endT = startT + durMs; running = false; lockUntil = 0;
            note = ""; noteBad = false; botsOn = false;
            showResult();
        }

        void showResult() {
            againBtn.setVisible(true);
            menuBtn.setVisible(true);
        }

        /* ---------- standings ---------- */
        void markFinish(Player r) {
            r.fin = true;
            if (r.p >= 1) {
                r.full = true;
                int c = 0;
                for (Player x : players) if (x.full) c++;
                r.place = c;
            }
        }

        List<Player> sorted() {
            List<Player> l = new ArrayList<>(players);
            l.sort((a, b) -> {
                if (a.full != b.full) return a.full ? -1 : 1;
                if (a.full) return a.place - b.place;
                int c = Double.compare(b.p, a.p);
                return c != 0 ? c : Double.compare(b.wpm, a.wpm);
            });
            return l;
        }

        int rank() { return sorted().indexOf(me); }

        void moveBots() {
            long t = now();
            double dt = Math.min((t - lastBotT) / 1000.0, 0.1);
            lastBotT = t;
            for (Player r : players) {
                if (!r.bot || r.fin || t < r.stallUntil) continue;
                if (R.nextDouble() < 0.25 * dt) r.stallUntil = t + 700;      // bots make mistakes too
                r.p += r.cps * (0.85 + 0.3 * Math.sin(t / 1250.0 + r.seed)) * dt / text.length();
                r.wpm = Math.round(r.cps * 12);
                if (r.p >= 1) { r.p = 1; markFinish(r); }
            }
        }

        @Override public void actionPerformed(ActionEvent e) {   // game loop (about 60 fps)
            if (running && startT != 0 && !done && elapsed() >= durMs) timeUp();
            if (noteBad && now() >= lockUntil) { note = ""; noteBad = false; }

            me.p = text.isEmpty() ? 0 : (double) pos / text.length();
            me.wpm = wpm();
            me.err = errors;
            if (done && !me.fin) markFinish(me);
            if (botsOn && !done) moveBots();

            if (done) {
                if (me.full) title = me.place == 1 ? "You won the race" : "You finished " + ordinal(me.place) + " of " + players.size();
                else title = rank() == 0 ? "Time's up. You won the race" : "Time's up. You finished " + ordinal(rank() + 1) + " of " + players.size();
            }
            repaint();
        }

        /* ---------- keyboard ---------- */
        @Override public void keyTyped(KeyEvent e) {
            char c = e.getKeyChar();
            if (c >= 32 && c != 127) typeChar(c);
        }
        @Override public void keyPressed(KeyEvent e) {
            if (e.getKeyCode() == KeyEvent.VK_ESCAPE) leave();
            else if (e.getKeyCode() == KeyEvent.VK_ENTER && done) start(me.name, sec, diff);
        }
        @Override public void keyReleased(KeyEvent e) { }

        /* ---------- drawing ---------- */
        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), mw = w - 2 * MX;

            g.setColor(BG);
            g.fillRect(0, 0, w, getHeight());

            // racing stripe + title
            g.setColor(ACCENT); g.fillRect(0, 0, w, 8);
            g.setColor(Color.WHITE); g.fillRect(0, 8, w, 3);
            g.setColor(INK); g.fillRect(0, 11, w, 8);
            g.setFont(new Font("SansSerif", Font.BOLD | Font.ITALIC, 30));
            g.drawString("Turbo Typer", MX, 54);

            drawHud(g, MX, 66, mw);
            drawTrack(g, MX, 128, mw);
            drawPassage(g, MX, 416, mw);
            drawNote(g, MX, 570, mw);
            drawStandings(g, MX, 612, mw);
            if (done) drawResult(g, MX, 416, mw);
            g.dispose();
        }

        void card(Graphics2D g, int x, int y, int w, int h, Color c) {
            g.setColor(c);
            g.fillRoundRect(x, y, w, h, 14, 14);
        }

        void drawHud(Graphics2D g, int x, int y, int w) {
            card(g, x, y, w, 52, CARD);
            g.setColor(INK);
            g.setStroke(new BasicStroke(2));
            g.drawRoundRect(x, y, w, 52, 10, 10);
            String[] labels = {"Speed (WPM)", "Accuracy", "Mistakes", "Time left", "Position"};
            String[] vals = {String.valueOf(wpm()), acc() + "%", String.valueOf(errors), fmt(durMs - elapsed()),
                (rank() + 1) + "/" + players.size()};
            int cw = w / 5;
            for (int i = 0; i < 5; i++) {
                int cx = x + i * cw + 12;
                g.setColor(MUTED);
                g.setFont(new Font("SansSerif", Font.PLAIN, 11));
                g.drawString(labels[i], cx, y + 17);
                g.setColor(INK);
                g.setFont(new Font("SansSerif", Font.BOLD, 22));
                g.drawString(vals[i], cx, y + 42);
                if (i > 0) { g.setColor(LINE); g.drawLine(x + i * cw, y + 6, x + i * cw, y + 46); }
            }
        }

        void drawTrack(Graphics2D g, int x, int y, int w) {
            int laneH = 52, n = players.size();
            card(g, x, y, w, n * laneH + 16, CARD);
            int roadX = x + 12 + 110, roadW = w - 24 - 110 - 50;
            for (int i = 0; i < n; i++) {
                Player r = players.get(i);
                int ly = y + 8 + i * laneH, roadY = ly + 4, roadH = laneH - 8;
                boolean mine = r == me;

                // name
                if (mine) { g.setColor(ACCENT); g.fillRect(x + 12, ly + laneH / 2 - 7, 4, 14); }
                g.setColor(INK);
                g.setFont(new Font("SansSerif", mine ? Font.BOLD : Font.PLAIN, 13));
                g.drawString(shorten(r.name, g.getFontMetrics(), 92), x + (mine ? 22 : 12), ly + laneH / 2 + 5);

                // road, centre dashes, chequered finish
                g.setColor(ROAD);
                g.fillRoundRect(roadX, roadY, roadW, roadH, 8, 8);
                g.setColor(new Color(255, 255, 255, 80));
                for (int dx = 0; dx < roadW - 14; dx += 30) g.fillRect(roadX + dx, roadY + roadH / 2 - 1, 14, 2);
                for (int cy = 0; cy < roadH; cy += 6)
                    for (int cx = 0; cx < 12; cx += 6) {
                        g.setColor(((cy / 6 + cx / 6) % 2 == 0) ? new Color(0x111111) : Color.WHITE);
                        g.fillRect(roadX + roadW - 12 + cx, roadY + cy, 6, Math.min(6, roadH - cy));
                    }

                // car
                double p = Math.min(1, Math.max(0, r.p));
                double ch = laneH - 16, cw = Math.min(ch * 3.08, roadW * 0.34);
                double carX = roadX + p * (roadW - cw), carY = roadY + 4;
                drawCar(g, carX, carY, cw, roadH - 8, COLORS[i % COLORS.length], NUMS[i % NUMS.length]);

                // percent
                g.setColor(MUTED);
                g.setFont(new Font("SansSerif", Font.BOLD, 12));
                String pc = Math.round(p * 100) + "%";
                g.drawString(pc, x + w - 12 - g.getFontMetrics().stringWidth(pc), ly + laneH / 2 + 4);
            }
        }

        static String shorten(String s, FontMetrics fm, int max) {
            while (s.length() > 1 && fm.stringWidth(s) > max) s = s.substring(0, s.length() - 1);
            return s;
        }

        /** Draws the race car, scaled from the original SVG (viewBox 160 x 52). */
        void drawCar(Graphics2D g0, double x, double y, double w, double h, Color c, String num) {
            Graphics2D g = (Graphics2D) g0.create();
            g.translate(x, y);
            g.scale(w / 160.0, h / 52.0);

            g.setColor(new Color(0, 0, 0, 75));
            g.fill(new Ellipse2D.Double(6, 46.9, 148, 5.2));                 // ground shadow
            g.setColor(new Color(0x23262d)); g.fillRect(13, 12, 3, 14);      // rear wing post
            g.setColor(c);                                                    // rear wing
            Path2D wing = new Path2D.Double();
            wing.moveTo(2, 6); wing.lineTo(27, 6); wing.lineTo(25, 12.5); wing.lineTo(4, 12.5); wing.closePath();
            g.fill(wing);
            g.setColor(new Color(0x1a1d24)); g.fillRoundRect(2, 4, 3, 13, 2, 2);

            Path2D body = new Path2D.Double();                                // body
            double[][] pts = {{8, 36}, {11, 26}, {38, 23}, {54, 14}, {64, 18}, {78, 21}, {96, 21}, {108, 23}, {142, 31}, {153, 35}, {151, 39}, {10, 39}};
            body.moveTo(pts[0][0], pts[0][1]);
            for (int i = 1; i < pts.length; i++) body.lineTo(pts[i][0], pts[i][1]);
            body.closePath();
            g.setColor(c); g.fill(body);
            g.setPaint(new GradientPaint(0, 14, new Color(255, 255, 255, 105), 0, 39, new Color(0, 0, 0, 105)));
            g.fill(body);

            g.setColor(new Color(255, 255, 255, 215));                        // stripe
            Path2D stripe = new Path2D.Double();
            stripe.moveTo(14, 27.5); stripe.lineTo(50, 23); stripe.lineTo(52, 25.2); stripe.lineTo(16, 29.6); stripe.closePath();
            g.fill(stripe);
            g.setColor(new Color(0x0b0d11)); g.fillRect(98, 26, 10, 5);       // side intake
            g.setColor(Color.WHITE); g.fill(new Ellipse2D.Double(62.2, 23.7, 11.6, 11.6));   // number disc
            g.setColor(new Color(0x111111));
            g.setFont(new Font("SansSerif", Font.BOLD, 8));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(num, (float) (68 - fm.stringWidth(num) / 2.0), 32.5f);

            g.setColor(new Color(0x0f1218));                                  // roll hoop and driver
            Path2D hoop = new Path2D.Double();
            hoop.moveTo(76, 22); hoop.quadTo(87, 15.5, 99, 22); hoop.closePath();
            g.fill(hoop);
            g.setColor(new Color(0xf4f1ea)); g.fill(new Ellipse2D.Double(82, 12.8, 10, 10)); // helmet
            g.setColor(new Color(0x18283a)); g.fillRoundRect(89, 15, 5, 4, 2, 2);            // visor

            g.setColor(new Color(0x13161c)); g.fillRect(48, 38, 62, 3);       // floor
            drawWheel(g, 36, 37.5, 1.0);
            drawWheel(g, 124, 38, 0.94);
            g.setColor(new Color(0x14171d));                                  // diffuser + exhaust
            Path2D dif = new Path2D.Double();
            dif.moveTo(128, 42.5); dif.lineTo(158, 42.5); dif.lineTo(157, 46.2); dif.lineTo(130, 46.2); dif.closePath();
            g.fill(dif);
            g.setColor(c); g.fillRoundRect(150, 37, 4, 9, 2, 2);
            g.dispose();
        }

        void drawWheel(Graphics2D g, double cx, double cy, double s) {
            Graphics2D w = (Graphics2D) g.create();
            w.translate(cx, cy);
            w.scale(s, s);
            w.setColor(new Color(0x14161b)); w.fill(new Ellipse2D.Double(-11, -11, 22, 22));
            w.setColor(new Color(0x2c303a)); w.setStroke(new BasicStroke(1.2f)); w.draw(new Ellipse2D.Double(-9.2, -9.2, 18.4, 18.4));
            w.setColor(new Color(0xc5ccd7)); w.fill(new Ellipse2D.Double(-6.3, -6.3, 12.6, 12.6));
            w.setColor(new Color(0x6a7280)); w.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < 5; i++) {
                double a = i * 2 * Math.PI / 5;
                w.draw(new Line2D.Double(0, 0, 5.3 * Math.cos(a), 5.3 * Math.sin(a)));
            }
            w.setColor(new Color(0x2a2e36)); w.fill(new Ellipse2D.Double(-1.8, -1.8, 3.6, 3.6));
            w.dispose();
        }

        void drawPassage(Graphics2D g, int x, int y, int w) {
            int h = 4 * 30 + 24;
            card(g, x, y, w, h, CARD);
            g.setColor(ACCENT); g.fillRoundRect(x, y, 6, h, 4, 4);
            if (lines.isEmpty()) return;

            Font f = new Font(Font.MONOSPACED, Font.PLAIN, 20);
            g.setFont(f);
            FontMetrics fm = g.getFontMetrics();
            int cw = fm.charWidth('m');

            int li = lines.size() - 1;
            while (li > 0 && starts.get(li) > pos) li--;
            int from = Math.max(0, li - 1), to = Math.min(lines.size() - 1, li + 2);

            int shake = 0;
            long t = now();
            if (t < flashUntil) shake = (int) (Math.sin((flashUntil - t) / 25.0) * 6);   // wrong-key shake
            int tx = x + 24 + shake;

            for (int n = from; n <= to; n++) {
                String ln = lines.get(n);
                int s = starts.get(n), e = s + ln.length(), base = y + 34 + (n - from) * 30;
                if (e <= pos) {
                    g.setColor(GOOD); g.drawString(ln, tx, base);
                } else if (s > pos) {
                    g.setColor(INK); g.drawString(ln, tx, base);
                } else {
                    int k = pos - s;
                    g.setColor(GOOD); g.drawString(ln.substring(0, k), tx, base);
                    g.setColor(ACCENT); g.fillRoundRect(tx + k * cw, base - fm.getAscent() + 2, cw, 28, 6, 6);
                    g.setColor(ON_ACCENT); g.drawString(String.valueOf(ln.charAt(k)), tx + k * cw, base);
                    g.setColor(INK); g.drawString(ln.substring(k + 1), tx + (k + 1) * cw, base);
                }
            }
        }

        void drawNote(Graphics2D g, int x, int y, int w) {
            if (noteBad) {
                g.setColor(BAD); g.fillRoundRect(x, y, w, 30, 10, 10);
                g.setColor(Color.WHITE);
            } else g.setColor(INK);
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.drawString(note, x + 12, y + 20);
        }

        void drawStandings(Graphics2D g, int x, int y, int w) {
            int rows = players.size();
            card(g, x, y, w, 36 + rows * 22, CARD);
            g.setColor(INK);
            g.setFont(new Font("SansSerif", Font.BOLD, 16));
            g.drawString("Standings", x + 18, y + 24);
            int i = 0;
            for (Player r : sorted()) {
                int ry = y + 36 + i * 22;
                g.setColor(LINE); g.drawLine(x + 18, ry - 3, x + w - 18, ry - 3);
                g.setColor(MUTED); g.setFont(new Font("SansSerif", Font.BOLD, 13));
                g.drawString(String.valueOf(i + 1), x + 18, ry + 14);
                g.setColor(INK); g.setFont(new Font("SansSerif", r == me ? Font.BOLD : Font.PLAIN, 13));
                g.drawString(r.name + (r == me ? " (you)" : ""), x + 44, ry + 14);
                String sc = (r.full ? "Reached the end" : Math.round(r.p * 100) + "%") + ", " + Math.round(r.wpm) + " WPM";
                g.setColor(MUTED); g.setFont(new Font("SansSerif", Font.PLAIN, 13));
                g.drawString(sc, x + w - 18 - g.getFontMetrics().stringWidth(sc), ry + 14);
                i++;
            }
        }

        void drawResult(Graphics2D g, int x, int y, int w) {
            card(g, x, y, w, 190, PANEL);
            g.setColor(PANEL_INK);
            g.setFont(new Font("SansSerif", Font.BOLD | Font.ITALIC, 30));
            g.drawString(title, x + 22, y + 46);
            String[] labels = {"Speed", "Accuracy", "Mistakes", "Characters", "Lost to stalls"};
            String[] vals = {wpm() + " WPM", acc() + "%", String.valueOf(errors), String.valueOf(pos), String.format("%.1fs", stallSec)};
            int cw = (w - 44) / 5;
            for (int i = 0; i < 5; i++) {
                g.setFont(new Font("SansSerif", Font.PLAIN, 12));
                g.setColor(new Color(238, 245, 250, 190));
                g.drawString(labels[i], x + 22 + i * cw, y + 78);
                g.setFont(new Font("SansSerif", Font.BOLD, 22));
                g.setColor(PANEL_INK);
                g.drawString(vals[i], x + 22 + i * cw, y + 106);
            }
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.setColor(new Color(238, 245, 250, 170));
            g.drawString("Enter = race again    Esc = back to menu", x + w - 270, y + 190 - 30);
        }
    }

    /* ====================== menu + window ====================== */
    static JPanel buildMenu(java.util.function.Consumer<String[]> onStart) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(BG);
        p.setPreferredSize(new Dimension(W, H));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.anchor = GridBagConstraints.WEST; c.insets = new Insets(6, 0, 6, 0); c.fill = GridBagConstraints.HORIZONTAL;

        JLabel h1 = new JLabel("Turbo Typer");
        h1.setFont(new Font("SansSerif", Font.BOLD | Font.ITALIC, 64));
        h1.setForeground(INK);
        p.add(h1, c);

        JLabel lead = new JLabel("<html><body style='width:480px'>Race the clock, from 30 seconds to 10 minutes, against four computer drivers. "
            + "A wrong key stalls your engine, and keep missing and it stalls for longer.</body></html>");
        lead.setFont(new Font("SansSerif", Font.PLAIN, 15));
        lead.setForeground(MUTED);
        p.add(lead, c);

        JTextField name = new JTextField("Racer", 12);
        JComboBox<String> dur = new JComboBox<>(DUR_LABELS);
        dur.setSelectedIndex(1);
        JComboBox<String> diff = new JComboBox<>(DIFF_LABELS);
        diff.setSelectedIndex(1);
        for (JComponent cmp : new JComponent[]{name, dur, diff}) cmp.setFont(new Font("SansSerif", Font.BOLD, 15));

        p.add(labelled("Driver name", name), c);
        p.add(labelled("Race length", dur), c);
        p.add(labelled("Difficulty", diff), c);

        JButton go = new JButton("Start race");
        go.setBackground(ACCENT);
        go.setForeground(ON_ACCENT);
        go.setFont(new Font("SansSerif", Font.BOLD, 18));
        go.setFocusPainted(false);
        c.insets = new Insets(16, 0, 6, 0);
        c.fill = GridBagConstraints.NONE;
        p.add(go, c);

        go.addActionListener(e -> {
            String n = name.getText().trim();
            if (n.isEmpty()) n = "Racer";
            if (n.length() > 12) n = n.substring(0, 12);
            onStart.accept(new String[]{n, String.valueOf(DURATIONS[dur.getSelectedIndex()]), DIFFS[diff.getSelectedIndex()]});
        });
        return p;
    }

    static JPanel labelled(String text, JComponent field) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        JLabel l = new JLabel(text);
        l.setPreferredSize(new Dimension(120, 28));
        l.setFont(new Font("SansSerif", Font.BOLD, 14));
        l.setForeground(INK);
        row.add(l);
        row.add(field);
        return row;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Turbo Typer");
            CardLayout cl = new CardLayout();
            JPanel root = new JPanel(cl);

            Race race = new Race(() -> cl.show(root, "menu"));
            JPanel menu = buildMenu(a -> {
                race.start(a[0], Integer.parseInt(a[1]), a[2]);
                cl.show(root, "race");
                SwingUtilities.invokeLater(race::requestFocusInWindow);
            });
            root.add(menu, "menu");
            root.add(race, "race");

            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setContentPane(root);
            f.pack();
            f.setResizable(false);
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }
}
