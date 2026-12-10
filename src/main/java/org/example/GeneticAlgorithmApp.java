package org.example;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.*;
import java.util.List;


public class GeneticAlgorithmApp extends JFrame {
    private final JComboBox<String> functionBox = new JComboBox<>(new String[]{
            "Минимум: f(x) = x² + 4",
            "Максимум: f(x) = 1 / x",
            "Точка перегиба: f(x) = (x - 1.5)³ + 3"
    });
    private final JComboBox<String> encodingBox = new JComboBox<>(new String[]{
            "Целочисленное (двоичный код)", "Вещественное"
    });

    private final JTextField populationField = new JTextField("40", 7);
    private final JTextField generationsField = new JTextField("50", 7);
    private final JTextField crossoverPointField = new JTextField("8", 7);
    private final JTextField mutationPointField = new JTextField("4", 7);
    private final JTextField crossoverProbabilityField = new JTextField("0.8", 7);
    private final JTextField mutationProbabilityField = new JTextField("0.03", 7);
    private final JTextField minXField = new JTextField("-10", 7);
    private final JTextField maxXField = new JTextField("10", 7);

    private final JTextArea logArea = new JTextArea(14, 36);
    private final JTextArea resultArea = new JTextArea(5, 36);
    private final PlotPanel plotPanel = new PlotPanel();
    private final JButton runButton = new JButton("Запустить расчёт");

    private static final int BITS = 16;
    private static final double EPS = 1e-6;
    private final Random random = new Random(13);

    private enum Task {MIN, MAX, INFLECTION}

    public GeneticAlgorithmApp() {
        super("ЛР4 Генетические алгоритмы");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 760));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));
        setContentPane(root);

        JPanel left = new JPanel(new BorderLayout(8, 8));
        left.setPreferredSize(new Dimension(390, 650));
        left.add(buildParameters(), BorderLayout.NORTH);

        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("Ход работы по эпохам"));
        left.add(logScroll, BorderLayout.CENTER);

        resultArea.setEditable(false);
        resultArea.setLineWrap(true);
        resultArea.setWrapStyleWord(true);
        resultArea.setBorder(BorderFactory.createTitledBorder("Итоговый результат"));
        left.add(new JScrollPane(resultArea), BorderLayout.SOUTH);

        plotPanel.setBorder(BorderFactory.createTitledBorder("График: особи всех эпох"));
        root.add(left, BorderLayout.WEST);
        root.add(plotPanel, BorderLayout.CENTER);

        functionBox.addActionListener(e -> setDefaultInterval());
        runButton.addActionListener(e -> runCalculation());
        setDefaultInterval();
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel buildParameters() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Параметры генетического алгоритма"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 5, 4, 5);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        int row = 0;
        addRow(panel, c, row++, "Целевая функция:", functionBox);
        addRow(panel, c, row++, "Тип кодирования:", encodingBox);
        addRow(panel, c, row++, "Особей в популяции:", populationField);
        addRow(panel, c, row++, "Количество эпох:", generationsField);
        addRow(panel, c, row++, "Точка скрещивания (бит 1–15):", crossoverPointField);
        addRow(panel, c, row++, "Позиция мутации (бит 0–15):", mutationPointField);
        addRow(panel, c, row++, "Вероятность кроссовера (0–1):", crossoverProbabilityField);
        addRow(panel, c, row++, "Вероятность мутации (0–1):", mutationProbabilityField);
        addRow(panel, c, row++, "Левая граница x:", minXField);
        addRow(panel, c, row++, "Правая граница x:", maxXField);

        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 2;
        c.insets = new Insets(10, 5, 5, 5);
        runButton.setFont(runButton.getFont().deriveFont(Font.BOLD, 14f));
        panel.add(runButton, c);
        JLabel note = new JLabel("<html><small>Для функции 1/x правая граница должна быть меньше 0.<br>" +
                "В вещественном режиме скрещивание арифметическое,<br>мутация гауссова; битовые позиции не используются.</small></html>");
        c.gridy = row + 1;
        c.insets = new Insets(5, 5, 5, 5);
        panel.add(note, c);
        return panel;
    }

    private void addRow(JPanel p, GridBagConstraints c, int row, String label, JComponent field) {
        c.gridy = row;
        c.gridx = 0;
        c.gridwidth = 1;
        c.weightx = 0;
        p.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        p.add(field, c);
    }

    private void setDefaultInterval() {
        int f = functionBox.getSelectedIndex();
        if (f == 0) {
            minXField.setText("-10");
            maxXField.setText("10");
        } else if (f == 1) {
            minXField.setText("-4");
            maxXField.setText("-0.01");
        } else {
            minXField.setText("-5");
            maxXField.setText("5");
        }
    }

    private void runCalculation() {
        try {
            int n = Integer.parseInt(populationField.getText().trim());
            int generations = Integer.parseInt(generationsField.getText().trim());
            int crossPoint = Integer.parseInt(crossoverPointField.getText().trim());
            int mutationPoint = Integer.parseInt(mutationPointField.getText().trim());
            double pc = Double.parseDouble(crossoverProbabilityField.getText().trim().replace(',', '.'));
            double pm = Double.parseDouble(mutationProbabilityField.getText().trim().replace(',', '.'));
            double min = Double.parseDouble(minXField.getText().trim().replace(',', '.'));
            double max = Double.parseDouble(maxXField.getText().trim().replace(',', '.'));
            if (n < 4 || n > 1000) throw new IllegalArgumentException("Размер популяции должен быть от 4 до 1000.");
            if (generations < 1 || generations > 5000)
                throw new IllegalArgumentException("Число эпох должно быть от 1 до 5000.");
            if (!(min < max)) throw new IllegalArgumentException("Левая граница должна быть меньше правой.");
            if (pc < 0 || pc > 1 || pm < 0 || pm > 1)
                throw new IllegalArgumentException("Вероятности должны находиться в диапазоне [0; 1].");
            if (crossPoint < 1 || crossPoint > 15 || mutationPoint < 0 || mutationPoint > 15)
                throw new IllegalArgumentException("Точка скрещивания: 1–15, позиция мутации: 0–15.");
            Task task = taskFor(functionBox.getSelectedIndex());
            if (task == Task.MAX && max >= 0)
                throw new IllegalArgumentException("Для функции 1/x интервал должен целиком лежать левее нуля (правая граница < 0).");


            logArea.setText("");
            RunResult r = execute(n, generations, crossPoint, mutationPoint, pc, pm, min, max, task, encodingBox.getSelectedIndex() == 0);
            logArea.setText(r.log);
            resultArea.setText(r.summary);
            plotPanel.setData(r.epochs, min, max, task);

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Проверьте числовые параметры.", "Ошибка ввода", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка параметров", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Task taskFor(int i) {
        return i == 0 ? Task.MIN : i == 1 ? Task.MAX : Task.INFLECTION;
    }

    private RunResult execute(int size, int generations, int crossPoint, int mutationPoint, double pc, double pm, double min, double max, Task task, boolean integer) {
        List<Individual> population = new ArrayList<>();
        for (int i = 0; i < size; i++) population.add(randomIndividual(min, max, integer));
        List<List<Individual>> epochs = new ArrayList<>();
        StringBuilder log = new StringBuilder();
        Individual globalBest = null;

        for (int gen = 0; gen <= generations; gen++) {
            evaluate(population, task);
            List<Individual> snapshot = copyPopulation(population);
            epochs.add(snapshot);
            Individual best = bestOf(population);
            if (globalBest == null || better(best, globalBest, task)) globalBest = clone(best);
            double avg = population.stream().mapToDouble(a -> a.fitness).average().orElse(0);
            log.append(String.format(Locale.US, "Эпоха %3d | лучший x = % .8f | f(x) = % .8f | средняя приспособленность = % .8f%n", gen, best.x, functionValue(best.x, task), avg));
            if (gen == generations) break;

            List<Individual> next = new ArrayList<>();
            next.add(clone(best)); // элитизм: лучший генотип переносится без изменений
            while (next.size() < size) {
                Individual p1 = tournament(population, task), p2 = tournament(population, task);
                Individual[] children = crossover(p1, p2, pc, crossPoint, min, max, integer);
                mutate(children[0], pm, mutationPoint, min, max, integer);
                mutate(children[1], pm, mutationPoint, min, max, integer);
                next.add(children[0]);
                if (next.size() < size) next.add(children[1]);
            }
            population = next;
        }
        double exact = task == Task.MIN ? 0.0 : task == Task.MAX ? min : 1.5;
        double error = Math.abs(globalBest.x - exact);
        String objective = task == Task.MIN ? "минимум f(x)" : task == Task.MAX ? "максимум f(x)" : "точка перегиба (минимум |f''(x)|)";
        String summary = String.format(Locale.US, "Задача: %s%nКодирование: %s%nНайденное x: %.10f%nЗначение f(x): %.10f%n", objective, integer ? "целочисленное (двоичный код)" : "вещественное", globalBest.x, functionValue(globalBest.x, task));
        if (task == Task.INFLECTION) summary += String.format(Locale.US, "Проверка: f''(x) = 6(x - 1.5) = %.10f%n", 6 * (globalBest.x - 1.5));
        summary += String.format(Locale.US, "Абсолютная погрешность по x: %.10g%nТеоретическое x*: %.10f", error, exact);
        return new RunResult(log.toString(), summary, epochs);
    }

    private Individual randomIndividual(double min, double max, boolean integer) {
        if (integer) {
            int code = random.nextInt(1 << BITS);
            return new Individual(decode(code, min, max), code);
        }
        return new Individual(min + random.nextDouble() * (max - min), 0);
    }

    private double decode(int code, double min, double max) {
        return min + (code / (double) ((1 << BITS) - 1)) * (max - min);
    }

    private int encode(double x, double min, double max) {
        double q = (x - min) / (max - min);
        return (int) Math.round(Math.max(0, Math.min(1, q)) * ((1 << BITS) - 1));
    }

    private void evaluate(List<Individual> p, Task task) {
        for (Individual i : p) {
            double f = functionValue(i.x, task);

            if (task == Task.MIN) i.fitness = -f;
            else if (task == Task.MAX) i.fitness = f;
            else if (task == Task.INFLECTION) i.fitness = -Math.abs(6 * (i.x - 1.5));
        }
    }

    private double functionValue(double x, Task task) {
        if (task == Task.MIN) return x * x + 4;
        if (task == Task.MAX) return 1.0 / x;
        return Math.pow(x - 1.5, 3) + 3;
    }

    private boolean better(Individual a, Individual b, Task t) {
        return a.fitness > b.fitness;
    }

    private Individual bestOf(List<Individual> p) {
        Individual b = p.get(0);
        for (Individual i : p) if (i.fitness > b.fitness) b = i;
        return b;
    }

    private Individual tournament(List<Individual> p, Task task) {
        Individual a = p.get(random.nextInt(p.size()));
        Individual b = p.get(random.nextInt(p.size()));
        return clone(a.fitness > b.fitness ? a : b);
    }

    private Individual[] crossover(Individual a, Individual b, double pc, int point,
                                   double min, double max, boolean integer) {
        Individual c1 = clone(a), c2 = clone(b);
        if (random.nextDouble() < pc) {
            if (integer) {
                int leftMask = (1 << point) - 1;
                int rightMask = ((1 << BITS) - 1) ^ leftMask;
                int v1 = (a.code & leftMask) | (b.code & rightMask);
                int v2 = (b.code & leftMask) | (a.code & rightMask);
                c1.code = v1;
                c2.code = v2;
                c1.x = decode(v1, min, max);
                c2.x = decode(v2, min, max);
            } else {
                double alpha = random.nextDouble();
                c1.x = clamp(alpha * a.x + (1 - alpha) * b.x, min, max);
                c2.x = clamp(alpha * b.x + (1 - alpha) * a.x, min, max);
            }
        }
        return new Individual[]{c1, c2};
    }

    private void mutate(Individual i, double pm, int point, double min, double max, boolean integer) {
        if (random.nextDouble() < pm) {
            if (integer) {
                i.code ^= (1 << point);
                i.x = decode(i.code, min, max);
            } else {
                double sigma = (max - min) * 0.1;
                i.x = clamp(i.x + random.nextGaussian() * sigma, min, max);
            }
        }
    }

    private double clamp(double x, double min, double max) {
        return Math.max(min, Math.min(max, x));
    }

    private Individual clone(Individual i) {
        Individual c = new Individual(i.x, i.code);
        c.fitness = i.fitness;
        return c;
    }

    private List<Individual> copyPopulation(List<Individual> p) {
        List<Individual> out = new ArrayList<>();
        for (Individual i : p) out.add(clone(i));
        return out;
    }

    private static class PlotPanel extends JPanel {
        private List<List<Individual>> epochs = new ArrayList<>();
        private double min, max;
        private Task task = Task.MIN;

        PlotPanel() {
            setBackground(Color.WHITE);
        }

        void setData(List<List<Individual>> e, double a, double b, Task t) {
            epochs = e;
            min = a;
            max = b;
            task = t;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            int left = 62, right = 22, top = 30, bottom = 52;
            int w = getWidth() - left - right, h = getHeight() - top - bottom;
            if (w <= 0 || h <= 0) {
                g2.dispose();
                return;
            }
            double yMin = Double.POSITIVE_INFINITY, yMax = Double.NEGATIVE_INFINITY;
            for (List<Individual> ep : epochs)
                for (Individual p : ep) {
                    double y = value(p.x);
                    if (Double.isFinite(y)) {
                        yMin = Math.min(yMin, y);
                        yMax = Math.max(yMax, y);
                    }
                }
            if (!Double.isFinite(yMin) || !Double.isFinite(yMax)) {
                g2.dispose();
                return;
            }
            if (Math.abs(yMax - yMin) < 1e-12) {
                yMin -= 1;
                yMax += 1;
            }
            double pad = (yMax - yMin) * 0.08;
            yMin -= pad;
            yMax += pad;
            g2.setColor(new Color(225, 225, 225));
            for (int k = 0; k <= 5; k++) {
                int yy = top + h - k * h / 5;
                g2.drawLine(left, yy, left + w, yy);
                double val = yMin + (yMax - yMin) * k / 5.0;
                g2.setColor(Color.DARK_GRAY);
                g2.drawString(String.format(Locale.US, "%.3g", val), 5, yy + 4);
                g2.setColor(new Color(225, 225, 225));
            }
            g2.setColor(Color.DARK_GRAY);
            g2.drawLine(left, top, left, top + h);
            g2.drawLine(left, top + h, left + w, top + h);
            g2.drawString("x", left + w / 2, top + h + 38);
            g2.drawString("f(x)", 8, top - 8);
            g2.drawString(String.format(Locale.US, "%.3g", min), left - 8, top + h + 18);
            g2.drawString(String.format(Locale.US, "%.3g", max), left + w - 25, top + h + 18);
            int count = epochs.size();
            for (int e = 0; e < count; e++) {
                Color color = Color.getHSBColor((e / (float) Math.max(1, count)) * 0.88f, 0.88f, 0.78f);
                g2.setColor(color);
                for (Individual p : epochs.get(e)) {
                    double y = value(p.x);
                    if (!Double.isFinite(y)) continue;
                    int px = left + (int) Math.round((p.x - min) / (max - min) * w);
                    int py = top + h - (int) Math.round((y - yMin) / (yMax - yMin) * h);
                    // Один пиксель на особь.
                    g2.fillRect(px, py, 5, 5);
                }
            }
            g2.dispose();
        }

        private double value(double x) {
            if (task == Task.MIN) return x * x + 4;
            if (task == Task.MAX) return 1.0 / x;
            return Math.pow(x - 1.5, 3) + 3;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GeneticAlgorithmApp().setVisible(true));
    }
}
