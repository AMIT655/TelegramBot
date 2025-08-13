package org.example;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class BotGui {
    private final TelegramBot telegramBot;
    public final int WINDOW_WIDTH = 800;
    public final int WINDOW_HEIGHT = 600;

    JFrame window = new JFrame("Telegram bot GUI");

    public BotGui(TelegramBot telegramBot) {
        this.telegramBot = telegramBot;

        window.setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        window.setLocationRelativeTo(null);
        window.setResizable(false);
        window.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        initializeComponents();
        window.setVisible(true);
    }

    public void initializeComponents() {
        ImageIcon imageIcon = new ImageIcon(getClass().getResource("/telegram imag.png"));
        Image reducedImage = imageIcon.getImage().getScaledInstance(WINDOW_WIDTH, WINDOW_HEIGHT - 50, Image.SCALE_SMOOTH);
        ImageIcon background = new ImageIcon(reducedImage);

        JLabel backgroundLabel = new JLabel(background);
        backgroundLabel.setBounds(0, 0, WINDOW_WIDTH, WINDOW_HEIGHT);
        backgroundLabel.setLayout(null);

        JButton button1 = new JButton("שלח סקר");
        button1.setBounds(50, 100, 200, 50);
        button1.addActionListener(e -> telegramBot.sendPollToAllChatId());

        JButton button2 = new JButton("תוצאות הסקר");
        button2.setBounds(50, 175, 200, 50);
        button2.addActionListener(e -> {
            Map<String, Integer> actualResults = TelegramBot.getLatestVoteResults();
            showGraphicalResults(actualResults);
        });

        JButton button3 = new JButton("שליחת סקר עתידי");
        button3.setBounds(50, 250, 200, 50);
        button3.addActionListener(e -> showTimerDialog());
        backgroundLabel.add(button3);


        backgroundLabel.add(button1);
        backgroundLabel.add(button2);
        window.setContentPane(backgroundLabel);
    }

    public void showGraphicalResults(Map<String, Integer> resultsMap) {
        window.getContentPane().removeAll();
        window.repaint();

        JPanel resultsPanel = new JPanel(new BorderLayout());

        String questionText = telegramBot.getSurveyQuestion().getQuestion();
        JLabel questionLabel = new JLabel("שאלה: " + questionText, SwingConstants.CENTER);
        questionLabel.setFont(new Font("Arial", Font.PLAIN, 20));
        questionLabel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("תוצאות הסקר", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 26));

        JPanel headerPanel = new JPanel(new GridLayout(2, 1));
        headerPanel.add(questionLabel);
        headerPanel.add(title);
        resultsPanel.add(headerPanel, BorderLayout.NORTH);

        JPanel chartPanel = new JPanel();
        chartPanel.setLayout(new BoxLayout(chartPanel, BoxLayout.Y_AXIS));

        int total = resultsMap.values().stream().mapToInt(Integer::intValue).sum();

        for (Map.Entry<String, Integer> entry : resultsMap.entrySet()) {
            String label = entry.getKey();
            int count = entry.getValue();
            double percentage = total > 0 ? (count * 100.0 / total) : 0;

            JPanel barPanel = new JPanel(new BorderLayout());
            barPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

            JLabel optionLabel = new JLabel(String.format("%s - %.1f%%", label, percentage));
            optionLabel.setPreferredSize(new Dimension(200, 30));

            JPanel fill = new JPanel();
            fill.setBackground(Color.BLUE);
            fill.setPreferredSize(new Dimension((int) (percentage * 5), 30));

            JPanel bar = new JPanel(new BorderLayout());
            bar.setBackground(Color.LIGHT_GRAY);
            bar.add(fill, BorderLayout.WEST);

            barPanel.add(optionLabel, BorderLayout.WEST);
            barPanel.add(bar, BorderLayout.CENTER);

            chartPanel.add(barPanel);
        }

        JButton backButton = new JButton("חזור");
        backButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        backButton.setPreferredSize(new Dimension(100, 40));
        backButton.addActionListener(e -> {
            window.getContentPane().removeAll();
            initializeComponents();
            window.revalidate();
            window.repaint();
        });

        JPanel bottomPanel = new JPanel();
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        bottomPanel.add(backButton);

        resultsPanel.add(new JScrollPane(chartPanel), BorderLayout.CENTER);
        resultsPanel.add(bottomPanel, BorderLayout.SOUTH);
        window.setContentPane(resultsPanel);
        window.revalidate();
    }

    public void showTimerDialog() {
        if (telegramBot.isPollActive()) {
            System.out.println("סקר פעיל – לא ניתן להפעיל טיימר חדש.");
            return;
        }

        JDialog inputDialog = new JDialog(window, "קבע טיימר לשליחת סקר", true);
        inputDialog.setSize(300, 150);
        inputDialog.setLocationRelativeTo(window);
        inputDialog.setLayout(new GridLayout(3, 1));

        JLabel label = new JLabel("הכנס מספר דקות לשליחה:", SwingConstants.CENTER);
        JTextField minutesField = new JTextField();
        JButton startButton = new JButton("התחל טיימר");

        startButton.addActionListener(ev -> {
            try {
                int minutes = Integer.parseInt(minutesField.getText().trim());
                inputDialog.dispose();

                final int[] secondsTotal = { minutes * 60 };

                JDialog countdownDialog = new JDialog(window, "הסקר יישלח בעוד:", true);
                countdownDialog.setSize(300, 150);
                countdownDialog.setLocationRelativeTo(window);
                countdownDialog.setLayout(new BorderLayout());

                JLabel countdownLabel = new JLabel("", SwingConstants.CENTER);
                countdownLabel.setFont(new Font("Arial", Font.BOLD, 36));
                countdownDialog.add(countdownLabel, BorderLayout.CENTER);

                Timer timer = new Timer(1000, null);
                timer.addActionListener(e -> {
                    int minutesLeft = secondsTotal[0] / 60;
                    int secondsLeft = secondsTotal[0] % 60;
                    countdownLabel.setText(String.format("%02d:%02d", minutesLeft, secondsLeft));
                    secondsTotal[0]--;

                    if (secondsTotal[0] < 0) {
                        timer.stop();
                        countdownDialog.dispose();
                        telegramBot.sendPollToAllChatId();
                        System.out.println("הסקר נשלח אוטומטית לאחר ההמתנה.");
                    }
                });
                timer.setInitialDelay(0);
                timer.start();

                countdownDialog.setVisible(true);

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(inputDialog, "אנא הזן מספר תקין.", "שגיאה", JOptionPane.ERROR_MESSAGE);
            }
        });

        inputDialog.add(label);
        inputDialog.add(minutesField);
        inputDialog.add(startButton);
        inputDialog.setVisible(true);
    }





}



