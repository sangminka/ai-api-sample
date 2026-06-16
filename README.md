# DeepSeek Spring Sample

Small Spring Boot sample for validating a DeepSeek HTTP connection before moving the same `external.llm` shape into `qtai-server`.

## Stack

- Java 21
- Spring Boot 3.3.13
- Gradle Kotlin DSL
- `spring-boot-starter-web`
- `spring-boot-starter-validation`

## Configuration

The API key must come from an environment variable.

```powershell
$env:DEEPSEEK_API_KEY = "your-api-key"
$env:DEEPSEEK_MODEL = "deepseek-v4-flash"
```

Defaults are defined in `src/main/resources/application.yml`.

## Run

```powershell
.\gradlew.bat bootRun
```

Manual completion request:

```powershell
Invoke-RestMethod `
  -Method Post `
  -Uri "http://localhost:8080/sample/ai/complete" `
  -ContentType "application/json" `
  -Body '{"prompt":"Say hello in one sentence.","maxTokens":128,"temperature":0.2}'
```

## Test

```powershell
.\gradlew.bat test
```

Automated tests use Spring's `MockRestServiceServer`; they do not call the real DeepSeek API.
