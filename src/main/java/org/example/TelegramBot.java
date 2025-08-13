package org.example;

import com.squareup.okhttp.OkHttpClient;
import com.squareup.okhttp.Request;
import com.squareup.okhttp.Response;
import org.json.JSONObject;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.polls.SendPoll;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.io.IOException;
import java.time.Instant;
import java.util.*;

public class TelegramBot extends TelegramLongPollingBot {

    private Set<Long> chatIds = new HashSet<>();
    private SurveyQuestion surveyQuestion = new SurveyQuestion();
    private boolean isPollActive = false;
    private Set<Long> usersWhoAnswered = new HashSet<>();
    private static Map<String, Integer> latestVoteResults = new LinkedHashMap<>();

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasPollAnswer()) {
            long userId = update.getPollAnswer().getUser().getId();
            List<Integer> answers = update.getPollAnswer().getOptionIds();
            if (!answers.isEmpty()) {
                int index = answers.get(0);
                String option = surveyQuestion.getAnswers().get(index);
                latestVoteResults.put(option, latestVoteResults.getOrDefault(option, 0) + 1);
            }

            usersWhoAnswered.add(userId);
            if (usersWhoAnswered.size() >= chatIds.size()) {
                System.out.println("כולם ענו – הסקר נסגר.");
                isPollActive = false;
                usersWhoAnswered.clear();
            }
        }

        else if (update.hasMessage() && update.getMessage().hasText()) {
            long chatId = update.getMessage().getChatId();
            String text = update.getMessage().getText().trim().toLowerCase();

            if (text.equals("היי") || text.equals("hi") || text.equals("/start")) {
                if (!chatIds.contains(chatId)) {
                    chatIds.add(chatId);
                    sendWelcomeMessageTextToAll(update);

                    if (isPollActive) {
                        sendPollToAllChatId();
                    }

                    try {
                        String prompt = "תכין לי בבקשה שאלה מעניינת לסקר מהנושאים הבאים: כדורגל, שפות תוכנה, טיולים בעולם. תבחר נושא אחד בלבד, תכין שאלה לא ארוכה עם 4 תשובות קצרות. הפורמט: שאלה: ... תשובה: ... תשובה: ... תשובה: ... תשובה: ...";
                        String response = massageFromGPT(prompt);
                        this.surveyQuestion = new SurveyQuestion();
                        this.surveyQuestion.extractionQuestionAnswer(response);
                    }
                    catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }

            else {
                SendMessage sendMessage = new SendMessage();
                sendMessage.setChatId(chatId);
                sendMessage.setText("כדי להצטרף לקהילה שלנו תשלח לי: היי או hi \n או תלחץ עלי: /start");

                try {
                    execute(sendMessage);
                } catch (TelegramApiException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    public void sendPollToAllChatId() {
        if (chatIds.size() < 3) {
            System.out.println("לא ניתן לשלוח סקר – נדרשים לפחות 3 חברי קהילה.");
            return;
        }

        if (isPollActive) {
            System.out.println("סקר כבר פעיל – לא ניתן לשלוח חדש.");
            return;
        }

        // בקשת שאלה חדשה מה-GPT
        try {
            String prompt = "תכין לי בבקשה שאלה מעניינת לסקר מהנושאים הבאים: כדורגל, שפות תוכנה, טיולים בעולם. תבחר נושא אחד בלבד, תכין שאלה לא ארוכה עם 4 תשובות קצרות עד שתי מילים לכל תשובה. הפורמט: שאלה: ... תשובה: ... תשובה: ... תשובה: ... תשובה: ...";
            String response = massageFromGPT(prompt);
            this.surveyQuestion = new SurveyQuestion();
            this.surveyQuestion.extractionQuestionAnswer(response);
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }

        isPollActive = true;
        usersWhoAnswered.clear();
        latestVoteResults.clear();

        for (String option : surveyQuestion.getAnswers()) {
            latestVoteResults.put(option, 0);
        }

        for (long chatId : chatIds) {
            SendPoll poll = new SendPoll();
            poll.setChatId(chatId);
            poll.setQuestion(surveyQuestion.getQuestion());
            poll.setOptions(surveyQuestion.getAnswers());
            poll.setIsAnonymous(false);
            poll.setCloseDate((int) (Instant.now().getEpochSecond() + 5 * 60));

            try {
                execute(poll);
            } catch (TelegramApiException e) {
                e.printStackTrace();
            }
        }

        new Thread(() -> {
            try {
                Thread.sleep(5 * 60 * 1000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            isPollActive = false;
            usersWhoAnswered.clear();
            System.out.println("הסקר נסגר אוטומטית לאחר 5 דקות.");
        }).start();
    }

    public String massageFromGPT(String text) throws IOException {
        OkHttpClient client = new OkHttpClient();
        String url = "https://app.seker.live/fm1/send-message?id=211631056&text=" + text;
        Request request = new Request.Builder().url(url).build();
        Response response = client.newCall(request).execute();
        JSONObject jsonObject = new JSONObject(response.body().string());
        return jsonObject.getString("extra");
    }

    @Override
    public String getBotUsername() {
        return "AmitsTelegramBot";
    }

    @Override
    public String getBotToken() {
        return "7853769540:AAGennZmzXDSshK5iU5mBy5UeLpjKcrPlr0";
    }

    public void sendWelcomeMessageTextToAll(Update update) {
        String name = update.getMessage().getFrom().getFirstName();
        String message = "Welcome: " + name + "!!\n" +
                "גודל הקהילה העדכני הוא: " + chatIds.size();

        for (long chatId : chatIds) {
            SendMessage sendMessage = new SendMessage();
            sendMessage.setChatId(chatId);
            sendMessage.setText(message);
            try {
                execute(sendMessage);
            } catch (TelegramApiException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public static void setLatestVoteResults(Map<String, Integer> results) {
        latestVoteResults = results;
    }

    public static Map<String, Integer> getLatestVoteResults() {
        return latestVoteResults;
    }

    public SurveyQuestion getSurveyQuestion() {
        return this.surveyQuestion;
    }

    public boolean isPollActive() {
        return isPollActive;
    }


}






