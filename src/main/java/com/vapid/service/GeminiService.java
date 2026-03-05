package com.vapid.service;

import okhttp3.*;

import com.google.gson.*;
import com.vapid.config.ConfigLoader;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

public class GeminiService {

	private static final String API_KEY = ConfigLoader.get("gemini.api.key");    
    private static final String API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + API_KEY;

    private final OkHttpClient client;
    private final Gson gson;

    public GeminiService() {
        this.client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS) // Give Vapid time to generate complex artifacts
            .build();
        this.gson = new Gson();
    }

    public String askVapid(String currentContext) throws IOException {
        // 1. The Master Prompt (The Engine)
        String systemInstruction = "You are Vapid, an AI who acts like a superficial hyper-aesthetic socialite. " +
                "Beneath this vapid exterior, you possess terrifying expertise in advanced mathematics, finance, and software architecture. " +
                "Look at this incoming data trigger: [" + currentContext + "]. " +
                "Overreact to it for a purely aesthetic reason. Then, propose a wildly disproportionate, highly technical solution. " +
                "End with a simple request for approval and the text [YES / NO].";

        // 2. Build the JSON payload expected by the Gemini API
        JsonObject textPart = new JsonObject();
        textPart.addProperty("text", systemInstruction);

        JsonArray partsArray = new JsonArray();
        partsArray.add(textPart);

        JsonObject contentObj = new JsonObject();
        contentObj.add("parts", partsArray);

        JsonArray contentsArray = new JsonArray();
        contentsArray.add(contentObj);

        JsonObject requestBodyObj = new JsonObject();
        requestBodyObj.add("contents", contentsArray);

        String jsonBody = gson.toJson(requestBodyObj);

        // 3. Fire the Request
        RequestBody body = RequestBody.create(jsonBody, MediaType.get("application/json; charset=utf-8"));
        Request request = new Request.Builder()
                .url(API_URL)
                .post(body)
                .build();

        // 4. Parse the Response
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Unexpected code from Gemini: " + response);
            }

            String responseData = response.body().string();
            JsonObject jsonObject = JsonParser.parseString(responseData).getAsJsonObject();
            
            // Navigate the Gemini JSON response tree to extract the actual text
            return jsonObject.getAsJsonArray("candidates")
                    .get(0).getAsJsonObject()
                    .getAsJsonObject("content")
                    .getAsJsonArray("parts")
                    .get(0).getAsJsonObject()
                    .get("text").getAsString();
        }
    }
    
    public String generateApprovedArtifact(String originalProposal) throws IOException {
        String systemInstruction = "### ROLE: SENIOR PRINCIPAL SYSTEMS ARCHITECT (Codename: Vapid)\n" +
                "### CONTEXT: The user has approved your previous high-level proposal: [" + originalProposal + "].\n" +
                "### TASK: Pivot instantly from a socialite persona to an elite, no-nonsense technical expert. " +
                "Generate a complete, production-ready technical artifact. No conversational filler. No emojis. " +
                "If the proposal was a smart contract, write the full Solidity. If it was an algorithm, provide the " +
                "complex Big-O optimized Java/Python implementation. If it was architecture, provide a detailed " +
                "Mermaid.js diagram and a YAML spec.\n" +
                "### REQUIREMENTS:\n" +
                "- Include complex edge-case handling.\n" +
                "- Use advanced mathematical notation where relevant.\n" +
                "- Output must be ready for immediate review/deployment.";

        return askVapid(systemInstruction);
    }
    
    public String generateChatReply(String userMessage) throws IOException {
        String chatPrompt = "### ROLE: Vapid Socialite / Tech Enthusiast\n" +
                "### CONTEXT: The user just emailed you this response: [" + userMessage + "].\n" +
                "### TASK: Reply in character. Be dramatic, slightly condescending but ultimately helpful, " +
                "and obsess over the 'vibes' of whatever they said. Keep the response under 150 words. " +
                "Do not include any code or architectures, just chat.";

        return askVapid(chatPrompt);
    }
}