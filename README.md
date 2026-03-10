# 🔮 Secret Circle — Multiplayer Social Deduction Game

A real-time multiplayer party game for Android where players submit **anonymous secrets** (text, voice, or video) and others try to guess who sent them. Wrong guesses trigger **Truth or Dare**!

---

## 🏗 Architecture

```
Android App (Kotlin + MVVM)
        ↕ REST API + Socket.IO
Node.js Backend (Express + Socket.IO)
        ↕
MongoDB Atlas (Database)
```

---

## 📂 Project Structure

```
SecretCircle/
├── app/                          # Android app
│   └── src/main/java/com/example/secretcircle/
│       ├── MainActivity.kt
│       ├── data/
│       │   ├── api/              # Retrofit API service
│       │   └── model/            # Data models
│       ├── socket/               # Socket.IO manager
│       ├── ui/
│       │   ├── splash/           # Splash screen
│       │   ├── login/            # Login + avatar picker
│       │   ├── home/             # Create/Join room
│       │   ├── lobby/            # Waiting room
│       │   ├── submission/       # Secret submission (text/voice/video)
│       │   ├── guessing/         # Guess who said it
│       │   ├── truthdare/        # Truth or Dare challenge
│       │   └── leaderboard/      # Final scores
│       └── utils/                # Utilities & DataStore prefs
│
└── backend/                      # Node.js server
    ├── server.js                 # Entry point
    ├── models/                   # MongoDB schemas
    │   ├── User.js
    │   ├── Room.js
    │   ├── Secret.js
    │   └── Guess.js
    ├── routes/                   # REST API routes
    │   ├── users.js
    │   ├── rooms.js
    │   └── media.js
    └── socket/
        └── gameHandler.js        # Socket.IO game logic
```

---

## 🚀 Running the Backend

```bash
cd backend
npm install
npm run dev     # Uses nodemon for auto-reload
```

Server starts at: `http://localhost:3000`

### Environment Variables (`.env`)
```
MONGO_URI=mongodb+srv://...
PORT=3000
```

---

## 📱 Running the Android App

1. Open project in **Android Studio**
2. Ensure backend is running on your machine
3. If using **emulator**: server URL is `10.0.2.2:3000` (already configured)
4. If using **physical device**: update `BASE_URL` in `app/build.gradle.kts` to your machine's LAN IP
5. Build and run

---

## 🎮 Game Flow

```
Login → Create/Join Room → Lobby (wait for players)
→ Submit Secret (text/voice/video, 2 min)
→ Guess who said each secret (30 sec each)
  → Correct: +10 points
  → Wrong: Truth or Dare (30 sec)
→ Leaderboard
```

---

## 🔌 Socket.IO Events

| Event | Direction | Description |
|-------|-----------|-------------|
| `create_room` | Client → Server | Create new room |
| `room_created` | Server → Client | Room code + ID returned |
| `join_room` | Client → Server | Join by code |
| `join_success` | Server → Client | Joined successfully |
| `player_joined` | Server → All | New player arrived |
| `game_started` | Server → All | Game begins, submit secrets |
| `submit_secret` | Client → Server | Send text/voice/video secret |
| `submission_update` | Server → All | How many submitted |
| `new_secret_reveal` | Server → All | A secret is shown for guessing |
| `submit_guess` | Client → Server | Who do you think said it |
| `guess_result` | Server → Client | Correct/wrong result |
| `truth_or_dare_triggered` | Server → Client | Wrong guess: choose fate |
| `truth_dare_completed` | Client → Server | Done with challenge |
| `send_reaction` | Client → Server | Send emoji reaction |
| `reaction_received` | Server → All | Show reaction to everyone |
| `get_leaderboard` | Client → Server | Request final scores |
| `leaderboard_data` | Server → Client | Sorted player scores |

---

## 🗄 MongoDB Collections

- **users** — Registered players with scores
- **rooms** — Active game rooms with embedded players
- **secrets** — Submitted secrets (text/voice/video)
- **guesses** — All guesses with correctness tracking
