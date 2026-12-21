# Gemini backend settings

Example for a local backend process

```dotenv
GEMINI_API_KEY=
GEMINI_MODEL=
```

Set the key through the backend process environment or deployment secret manager. Choose a supported model ID via GEMINI_MODEL. Never include a key in React, source control, logs or error responses. If either setting is blank, skip external requests and report AI_UNAVAILABLE. Local duplicate checks remain available.
