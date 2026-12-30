# Trade Mismatch Checker

[![Tests](https://github.com/Yurieb/trade-mismatch-checker/actions/workflows/tests.yml/badge.svg)](https://github.com/Yurieb/trade-mismatch-checker/actions/workflows/tests.yml)

A web app that compares a bank's trade records with a broker's and lists the trades that don't match. It also suggests what probably went wrong and sorts the list by urgency.

Java 21, Spring Boot, PostgreSQL, React.

## The problem

When a bank trades through a broker, both of them record the trade. If the two records don't agree on something like the price or the date, the trade can fail to settle on time. Someone has to find the difference and sort it out before the settlement date.

A lot of these differences are typing mistakes, like 425.95 entered as 425.59. I wanted to see how many could be found and explained automatically.

## How it works

You upload two CSV files and pick an "as of" date. The app then:

1. Checks every row. Rows it can't read are listed with their line number and the reason.
2. Matches trades by `trade_ref` and compares each field. It also finds duplicates and trades missing from one file.
3. Checks each difference against five causes: two neighbouring digits swapped, an extra or missing zero, a date one day out, day and month swapped, or buy/sell flipped. If none fit, it says "Unknown, check by hand".
4. Works out the money affected, sorts by settlement date and largest amount, and highlights the characters that differ. Clicking a trade shows both full records side by side.

The page shows totals for the run: mismatches, urgent ones, money affected and how many are fixed. Each mismatch can be marked as investigating or fixed, and reopened if needed. You can also add a note.

## Running it

You need Java 21, Node.js 22.12+ and Docker.

Copy `.env.example` to `.env`, set a password, then start the database:

```
docker compose up -d --wait
```

Start the backend:

```
cd backend
sh mvnw spring-boot:run
```

On Windows, use `.\mvnw.cmd spring-boot:run`.

Start the frontend in a second terminal:

```
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 and click **Try it with sample data**. To test the upload, use `bank.csv` and `broker.csv` from `sample-data` with 2026-11-05 as the date.

To run the tests, use `sh mvnw test` (or `.\mvnw.cmd test`) in `backend` with the database running, and `npm test` in `frontend`. GitHub Actions runs both on every push. If they pass on `main`, it also builds the Docker image and uploads it to the GitHub Container Registry.

### Demo mode

The `Dockerfile` packs the backend and the page into one image for hosting. With `DEMO_MODE=true`:

- uploads are turned off, and only the sample data can be used
- visitors only see their own runs, which are linked to their session
- runs older than a day are deleted when someone starts a new one

The image needs `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` for its database.

## API

| Request | Description |
|---|---|
| `POST /api/runs` | Upload `bankFile`, `brokerFile` and `asOf` |
| `POST /api/runs/sample` | Compare the built-in sample files |
| `GET /api/runs` | List past runs |
| `GET /api/runs/{id}/mismatches?status=` | List a run's mismatches, status is optional |
| `GET /api/runs/{id}/summary` | Totals for a run |
| `GET /api/mismatches/{id}/trades` | The full bank and broker records behind a mismatch |
| `PATCH /api/mismatches/{id}` | Update the status or note |

## Design decisions

- The matching and cause rules are plain Java classes with no Spring or database code. This keeps them easy to test.
- Prices and amounts use `BigDecimal` in Java and `NUMERIC` in PostgreSQL. A `double` can't store most decimals exactly.
- A cause is only suggested if a rule matches exactly. I'd rather show "Unknown" than send someone looking in the wrong place.
- The as-of date is entered by the user instead of using today's date, so the same files always give the same result.
- If the two files disagree, the bank's values are used for sorting and for the money affected.
- Flyway manages the database tables, and Hibernate only checks that they match the code.

## Results

I generated 1,000 trades, put 50 mistakes in the broker file and saved the correct answers in `answer-key.csv`. `AccuracyTest` compares the app's output with those answers:

```
Mistakes found:  50 of 50
Causes correct:  50 of 50
False alarms:    0
```

28 of the 50 have one of the five causes. For the other 22 the right answer is "Unknown": 12 random changes, 7 missing trades and 3 duplicates.

## Limitations

- The data is fake, because real trade records are confidential. I also made both the mistakes and the rules that find them, so I wouldn't expect a perfect score on real files.
- Each sample trade has at most one mistake.
- If the `trade_ref` itself is wrong, it shows up as two missing trades, one in each file.
- Only EUR trades are supported.
- There is no login. Outside demo mode it's only meant to run locally.
- Past runs can be listed with the API, but you can't open them on the page yet.
- In the frontend, only the code that highlights differences has automated tests.
