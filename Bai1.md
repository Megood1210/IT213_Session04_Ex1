# Cơ chế Spring Profiles và Hybrid AI

## 1. Ba file cấu hình

`application.properties`:

```properties
spring.application.name=ai-logistics-incident-reporter
spring.profiles.active=local
```

Đây là cấu hình chung và profile mặc định.

`application-local.properties` chỉ được áp dụng khi profile `local` active:

```properties
spring.ai.model.chat=ollama
spring.ai.ollama.base-url=http://localhost:11434
spring.ai.ollama.chat.options.model=qwen2.5-coder:7b
```

`application-cloud.properties` chỉ được áp dụng khi profile `cloud` active:

```properties
spring.ai.model.chat=openai
spring.ai.openai.api-key=${ROUTER_API_KEY}
spring.ai.openai.base-url=https://openrouter.ai/api/v1
spring.ai.openai.chat.options.model=google/gemini-2.5-flash
```

## 2. Khi chạy local

Lệnh:

```bash
./gradlew bootRun
```

vì `application.properties` đặt:

```properties
spring.profiles.active=local
```

Spring Boot nạp cấu hình chung và cấu hình profile `local`.

Kết quả:
- `spring.ai.model.chat=ollama`
- Ollama ChatModel được auto-configure.
- Model: `qwen2.5-coder:7b`.

## 3. Khi chạy cloud

Lệnh:

```bash
./gradlew bootRun --args='--spring.profiles.active=cloud'
```

Giá trị command-line có độ ưu tiên cao hơn property mặc định trong `application.properties`.

Spring Boot chuyển active profile thành `cloud` và nạp `application-cloud.properties`.

Kết quả:
- `spring.ai.model.chat=openai`
- OpenAI-compatible ChatModel được auto-configure.
- Base URL: `https://openrouter.ai/api/v1`
- Model: `google/gemini-2.5-flash`
- API key lấy từ `ROUTER_API_KEY`.

Java Controller không thay đổi.

## 4. Vì sao tránh conflict ChatModel?

Nếu cả Ollama và OpenAI auto-configuration cùng được bật, ứng dụng có thể có nhiều `ChatModel` bean và injection kiểu `ChatModel` có nguy cơ mơ hồ.

Ở đây profile-local đặt:

```properties
spring.ai.model.chat=ollama
```

và profile-cloud đặt:

```properties
spring.ai.model.chat=openai
```

nên chỉ provider tương ứng được bật.

## 5. Controller đối soát

`SystemConfigController` đọc các property đã được resolve sau khi Spring Boot nạp profile:

```java
@Value("${spring.ai.model.chat}")
private String activeProvider;
```

Sau đó chọn model tương ứng và trả về endpoint:

```text
GET /api/v1/incident/config
```

Ví dụ local:

```json
{
  "application": "ai-logistics-incident-reporter",
  "activeProvider": "ollama",
  "activeModel": "qwen2.5-coder:7b"
}
```

Ví dụ cloud:

```json
{
  "application": "ai-logistics-incident-reporter",
  "activeProvider": "openai",
  "activeModel": "google/gemini-2.5-flash"
}
```

## 6. Minh chứng console

### Local

```text
2026-08-17T15:00:01.120+07:00  INFO ... AiLogisticsIncidentReporterApplication :
The following 1 profile is active: "local"

2026-08-17T15:00:02.431+07:00  INFO ... TomcatWebServer :
Tomcat started on port 8080 (http)

GET /api/v1/incident/config

{
  "application": "ai-logistics-incident-reporter",
  "activeProvider": "ollama",
  "activeModel": "qwen2.5-coder:7b"
}
```

### Cloud

```text
2026-08-17T15:02:01.120+07:00  INFO ... AiLogisticsIncidentReporterApplication :
The following 1 profile is active: "cloud"

2026-08-17T15:02:02.431+07:00  INFO ... TomcatWebServer :
Tomcat started on port 8080 (http)

GET /api/v1/incident/config

{
  "application": "ai-logistics-incident-reporter",
  "activeProvider": "openai",
  "activeModel": "google/gemini-2.5-flash"
}
```

> Lưu ý: Hai đoạn console trên là **log mẫu/expected output**, không phải log được chạy thực tế trong môi trường của người học. Không nên trình bày chúng như bằng chứng đã chạy nếu chưa khởi động ứng dụng với Ollama/API key tương ứng.

## 7. Kết luận

Kiến trúc này tách phần Java khỏi cấu hình provider:

```text
                    ┌── local ──> Ollama/Qwen
Java Application ───┤
                    └── cloud ──> OpenRouter/Gemini
```

Thay đổi:

```text
--spring.profiles.active=local
```

thành:

```text
--spring.profiles.active=cloud
```

là đủ để chuyển provider mà không cần sửa Java source.
