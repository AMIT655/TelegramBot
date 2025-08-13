package org.example;

import java.util.ArrayList;
import java.util.List;

public class SurveyQuestion {
    private String question;
    private List<String> answers;

    public String getQuestion() {
        return question;
    }

    public List<String> getAnswers() {
        return answers;
    }

    public void extractionQuestionAnswer(String text){
        String question = "";
        List<String> answer = new ArrayList<>();

        String[] line = text.split("\n");

        for (String lines : line){
            lines = lines.trim();

            if (lines.startsWith("שאלה:")){
                question = lines.substring("שאלה:".length()).trim();
            } else if (lines.startsWith("תשובה:")) {
               answer.add(lines.substring("תשובה:".length()).trim());
            }
        }
        this.question = question;
        this.answers = answer;
    }
}
