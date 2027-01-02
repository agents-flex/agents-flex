package com.agentsflex.model.chat.martllm;

import com.agentsflex.core.model.chat.ChatModel;
import com.agentsflex.core.prompt.SimplePrompt;
import com.agentsflex.core.model.chat.response.AiMessageResponse;

public class MartLLMChatModelTest {

    public static ChatModel getLLM() {
        MartLLMConfig config = new MartLLMConfig();
        config.setApiKey(System.getenv("MARTLLM_API_KEY"));
        config.setModel("deepseek/deepseek-v4-flash");
        config.setLogEnabled(true);
        return new MartLLMChatModel(config);
    }

    public static void main(String[] args) {
        ChatModel chatModel = getLLM();
        SimplePrompt prompt = new SimplePrompt("What is the capital of France?");
        AiMessageResponse response = chatModel.chat(prompt);
        System.out.println(response);
    }
}
