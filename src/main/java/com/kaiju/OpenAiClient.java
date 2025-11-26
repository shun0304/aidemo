package com.kaiju;

import com.alibaba.fastjson2.JSON;
import okhttp3.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class OpenAiClient {
    private static final String API_KEY = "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";
    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");
    private static final String API_URL = "https://api.openai.com/v1/chat/completions";

    private final OkHttpClient client = new OkHttpClient();

    // 构建带模型参数的请求体
    private String buildRequestBody(String prompt, String model) {
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model);  // 必须参数
        requestBody.put("messages", new Object[]{
                new HashMap<String, String>() {{
                    put("role", "user");
                    put("content", prompt);
                }}
        });
        requestBody.put("temperature", 1);
        requestBody.put("max_completion_tokens", 1000);

        return JSON.toJSONString(requestBody);
    }

    // 发送请求并处理响应
    public String generateText(String prompt, String model) throws IOException {
        String requestBodyJson = buildRequestBody(prompt, model);

        Request request = new Request.Builder()
                .url(API_URL)
                .post(RequestBody.create(requestBodyJson, JSON_MEDIA_TYPE))
                .addHeader("Authorization", "Bearer " + API_KEY)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("API Error: " + response.code() + " " + response.body().string());
            }
            return parseResponse(response.body().string());
        }
    }

    // 解析响应数据
    private String parseResponse(String responseBody) {
        Map<String, Object> responseMap = JSON.parseObject(responseBody, Map.class);
        return ((Map<String, Object>) ((java.util.List<?>) responseMap.get("choices")).getFirst())
                .get("message")
                .toString();
    }

    public String generateTextWithRetry(String prompt, String model, int maxRetries) {
        int retryCount = 0;
        IOException lastException = null;

        while (retryCount < maxRetries) {
            try {
                return generateText(prompt, model);
            } catch (IOException e) {
                lastException = e;
                retryCount++;
                System.err.println("重试第 " + retryCount + " 次...");
                try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            }
        }
        throw new RuntimeException("请求失败，已达到最大重试次数", lastException);
    }

    static void main() {
        OpenAiClient client = new OpenAiClient();
        String result = client.generateTextWithRetry(
                "说你好",
                "gpt-5-nano",  // 指定模型参数
                3
        );
        System.out.println("生成结果：" + result);

    }
}