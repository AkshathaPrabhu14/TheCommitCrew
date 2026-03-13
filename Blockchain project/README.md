# WelfareGuard (Spring Boot Full-Stack Demo)

An **AI-powered governance platform** demo for government welfare schemes:

- **Early eligibility verification** before fund release
- **AI-style fraud/risk scoring** + predicted leakage risk
- **Real-time alerts** (Server-Sent Events)
- **Transparent tracking** via **hash-chained ledger** of all pipeline events

## Run locally (Windows / PowerShell)

From this folder:

```powershell
.\mvnw.cmd spring-boot:run
```

Then open:

- App UI: `http://localhost:8080/`
- Live alerts stream (SSE): `http://localhost:8080/api/alerts/stream`
- H2 console: `http://localhost:8080/h2` (JDBC URL: `jdbc:h2:mem:welfare_guard`)

## Demo flow

1. Go to **Dashboard** → see seeded data + ledger
2. Go to **Apply** → submit an application
3. Watch **Monitoring** + **Ledger** update
4. If an application is high-risk, you’ll see **live alerts** on the page

