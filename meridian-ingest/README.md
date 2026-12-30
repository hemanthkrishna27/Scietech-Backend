# Meridian ingest

Polls the science and technology RSS feeds every 30 minutes, asks Gemini to rewrite the headline and keep the brief at 60 words or fewer, then writes an `articles` document Firestore can serve to the Flutter desk.

Each document uses the fields the app already reads:

| Field | Value |
|---|---|
| `title` | Rewritten headline |
| `summary` | 20 to 60 words |
| `body` | Same brief |
| `category` | `science` or `technology` |
| `subcategory` | Astronomy, Earth, Life sciences, Physics, Flight, Exploration, Artificial intelligence, Computing, Engineering |
| `source` | Publisher name |
| `url` | Original story link |
| `imageUrl` | When the feed has one |
| `author` | When the feed has one |
| `publishedAt` | Feed date |
| `featured` | `false` |

A story is written once. The document id is a hash of the URL, so the next poll skips it.

## Run

The app reads these environment variables. It does not take the keys as Maven arguments.

| Variable | Used for |
|---|---|
| `GEMINI_API_KEY` | Gemini rewrite calls |
| `GOOGLE_APPLICATION_CREDENTIALS` | Path to the Firebase service-account JSON |
| `FIREBASE_PROJECT_ID` | Firestore project |

Copy `.env.example` to `.env` in this folder and fill the three values. On startup the app loads that file. If the same names are already set in the process environment, those win.

```bash
mvn spring-boot:run
```

The Admin SDK bypasses the client rules, which only allow public reads. The job starts about 15 seconds after launch, then every 30 minutes. `POST /ingest/run` runs one pass immediately. `GET /health` reports whether both keys are set.

In the Flutter app, set `configured` to `true` in `lib/firebase/firebase_options.dart` after `flutterfire configure`. While Firebase is on, the desk reads `articles` and does not call the public news APIs.

Firestore needs a composite index on `articles`: `category` ascending, `publishedAt` descending. The first query from the app prints a link that creates it.
