![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)

# Sphere

Sphere is an open-source, private chat application for real-time conversations with friends. It is built with a React frontend and a Spring Boot backend, with PostgreSQL for persistent data.

## Features

- **Real-time private messaging** using SockJS and STOMP over WebSockets
- **JWT authentication** with login and protected application routes
- **Account signup and email OTP verification**
- **End-to-end text encryption** with RSA-OAEP message encryption and an AES-GCM-protected private key
- **Message status** indicators for sent and read messages
- **Message search** within individual conversations
- **Emoji picker** and responsive message composer
- **Photo and video sharing** with a shared-media view in conversation details
- **Friend discovery and requests** by email
- **Block and unblock controls** with blocked-user management
- **Conversation and account management**, including chat deletion and profile editing
- **Profile photos, names, and bios**
- **Sphere Chatbot** powered by Google Gemini
- **Modern responsive UI** for desktop and mobile browsers
- **Docker Compose setup** for PostgreSQL, the backend, and the frontend

## Tech Stack

- **Frontend:** React 19, Vite, Tailwind CSS, STOMP/SockJS, node-forge
- **Backend:** Java 21, Spring Boot 3.4, Spring Security, Spring WebSocket
- **Database:** PostgreSQL
- **Messaging:** SockJS/STOMP WebSockets
- **AI:** Google Gemini API
- **Deployment:** Docker and Docker Compose

## Local Development

### Prerequisites

- JDK 21
- Node.js and npm
- PostgreSQL 16 or 18
- Docker and Docker Compose (optional)

### Clone

```bash
git clone https://github.com/Aaditya1611/sphere.git
cd sphere
```

### Backend

Create `sphere-backend/.env` using `sphere-backend/.env.example` as a reference:

```env
DB_USERNAME=your_db_user
DB_PASSWORD=your_db_password
MAIL_USERNAME=your_gmail_address
MAIL_PASSWORD=your_gmail_app_password
GEMINI_API_KEY=your_gemini_api_key
GEMINI_MODEL=gemini-3.5-flash-lite
```

The Gemini variables are optional. The rest of the application continues to start without a Gemini key, and chatbot setup remains pending until an administrator adds it.

Start PostgreSQL, then run the backend:

```bash
cd sphere-backend
./mvnw clean package
./mvnw spring-boot:run
```

The backend runs on `http://localhost:8080` by default.

For a local run on Windows, macOS, or Linux, uploads go into `.sphere/media` under the home directory of the account running the backend. The first upload of each kind creates its directory automatically. To pick another location or keep using existing uploads, set `SPHERE_MEDIA_ROOT` in `sphere-backend/.env` to the directory that contains `chatMediaUploads` and `usersProfilePic`.

### Backend tests and coverage

From `sphere-backend`, run `./mvnw clean verify` on macOS or Linux, or `.\mvnw.cmd clean verify` on Windows, with JDK 21. The tests run with an in-memory database and test doubles for email and Gemini.

JaCoCo writes `target/site/jacoco/index.html` and fails `verify` if overall backend line coverage falls below 80%.

### Frontend

Create `sphere-frontend/.env.local`:

```env
VITE_API_URL=http://localhost:8080
```

Then start the frontend:

```bash
cd sphere-frontend
npm install
npm run dev
```

Open `http://localhost:5173`.

## Docker Compose

The repository includes Docker Compose configuration for PostgreSQL, the backend, and the frontend.

Docker Compose stores chat attachments and profile pictures in the `chat_media` and `profile_media` named volumes.

```bash
docker compose up --build
```

Services are available at:

- Frontend: `http://localhost:5173`
- Backend: `http://localhost:8080`
- PostgreSQL: `localhost:5432`

Stop the services with:

```bash
docker compose down
```

## Sphere Chatbot

Sphere can optionally provide a per-account AI chat powered by Gemini.

1. Create a Gemini API key in Google AI Studio.
2. Set `GEMINI_API_KEY` in the backend environment.
3. Optionally set `GEMINI_MODEL` to select a model; the default is `gemini-3.5-flash-lite`.
4. Restart the backend and sign in again.

Chatbot history is stored per account, and the most recent 20 messages are sent to Gemini as conversation context. Chatbot messages are not end-to-end encrypted because Gemini must receive the content to generate replies. The UI displays this privacy information before use.

For setup, behavior, API, and testing details, see [sphere-backend/CHATBOT.md](sphere-backend/CHATBOT.md).

## Privacy Notes

- Text messages use client-side RSA-OAEP encryption. The recipient public key is used to encrypt each message.
- A private key is protected locally with an AES-GCM encrypted envelope derived from the account password.
- Uploaded photos and videos use the application media storage and do not use the text-message encryption scheme.
- The optional Gemini chatbot sends chatbot content to Google for replies and is subject to the configured Google account and provider terms.
- Automated password recovery is not currently implemented.

## Demo

<p align="center">
  <img src="screenshots/Screenshot 2026-12-03 175417.png" width="600">
  <img src="screenshots/Screenshot 2026-12-03 175407.png" width="600">
  <img src="screenshots/Screenshot 2026-12-03 175352.png" width="600">
  <img src="screenshots/Screenshot 2026-12-03 175342.png" width="600">
  <img src="screenshots/Screenshot 2026-12-03 175315.png" width="600">
  <img src="screenshots/Screenshot 2026-12-03 175302.png" width="600">
</p>
